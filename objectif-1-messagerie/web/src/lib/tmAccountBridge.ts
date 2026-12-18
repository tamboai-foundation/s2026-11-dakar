import type { AccountBridge, User } from './types'
import { AccountBridgeMock } from './mock'
import { getCore } from './tm'
import { clearCurrentUserId, setCurrentUserId } from './session'

export class TModelerAccountBridge implements AccountBridge {
    private static readonly SESSION_KEY = 'ngoma_session_user_id'
    private listeners = new Set<() => void>()
    private fallback = new AccountBridgeMock()
    private me: User | null = null
    private userCache: User[] = []

    private emit(): void {
        this.listeners.forEach((listener) => listener())
    }

    private requestCore<T>(
        start: (complete: (result: T, error: string) => void) => void,
        fallbackError: string,
    ): Promise<T> {
        return new Promise((resolve, reject) => {
            let settled = false
            try {
                start((result, error) => {
                    if (settled) return
                    settled = true
                    if (error) {
                        console.error('TModeler request failed', error)
                        reject(new Error(error))
                    }
                    else resolve(result)
                })
            } catch (error) {
                if (settled) return
                settled = true
                reject(error instanceof Error ? error : new Error(fallbackError))
            }
        })
    }

    private async refreshUsers(core: NonNullable<ReturnType<typeof getCore>>): Promise<void> {
        try {
            const raw = await this.requestCore<string>(
                (complete) => core.ngomaGetAllUsersAsync(complete),
                "Impossible de charger l'annuaire",
            )
            const parsed: unknown = JSON.parse(raw)
            if (!Array.isArray(parsed)) throw new Error("Réponse invalide de l'annuaire")
            this.userCache = parsed
                .map((value) => this.parseUser(JSON.stringify(value)))
                .filter((user): user is User => user !== null)
        } catch (error) {
            console.error("Échec du chargement des utilisateurs TModeler", error)
            this.userCache = this.me ? [this.me] : []
        }
    }

    private parseUser(raw: unknown): User | null {
        if (typeof raw !== 'string' || !raw.trim()) return null
        try {
            const value = JSON.parse(raw) as {
                id?: number | string
                name?: unknown
                bio?: unknown
                joinedAt?: number | string
            }
            const id = Number(value.id)
            if (!Number.isInteger(id) || id <= 0 || typeof value.name !== 'string') return null
            const joinedAt = Number(value.joinedAt)
            return {
                id,
                name: value.name,
                bio: typeof value.bio === 'string' && value.bio ? value.bio : undefined,
                joinedAt: Number.isFinite(joinedAt) && joinedAt > 0 ? joinedAt : undefined,
            }
        } catch {
            return null
        }
    }

    private getStoredSessionId(): number | null {
        try {
            const raw = localStorage.getItem(TModelerAccountBridge.SESSION_KEY)
            if (!raw) return null
            const id = Number(raw)
            return Number.isInteger(id) && id > 0 ? id : null
        } catch {
            return null
        }
    }

    private setStoredSessionId(id: number): void {
        try {
            localStorage.setItem(TModelerAccountBridge.SESSION_KEY, String(id))
        } catch {
            throw new Error("Impossible d'enregistrer la session sur cet appareil")
        }
    }

    private clearStoredSession(): boolean {
        try {
            localStorage.removeItem(TModelerAccountBridge.SESSION_KEY)
            return true
        } catch (error) {
            console.error("Impossible de supprimer la session enregistrée", error)
            return false
        }
    }

    async restoreSession(): Promise<User | null> {
        const core = getCore()
        if (!core) {
            this.me = await this.fallback.restoreSession()
            this.userCache = this.fallback.users()
            if (this.me) setCurrentUserId(this.me.id)
            else clearCurrentUserId()
            this.emit()
            return this.me
        }

        const storedId = this.getStoredSessionId()
        if (!storedId) {
            this.me = null
            this.userCache = []
            clearCurrentUserId()
            this.clearStoredSession()
            return null
        }

        const raw = await this.requestCore<string>(
            (complete) => core.ngomaGetUserById(storedId, complete),
            "Impossible de restaurer la session",
        )
        const user = this.parseUser(raw)
        if (!user) {
            this.clearStoredSession()
            this.me = null
            this.userCache = []
            clearCurrentUserId()
            this.emit()
            return null
        }

        this.me = user
        setCurrentUserId(user.id)
        await this.refreshUsers(core)
        this.emit()
        return user
    }

    async login(identifier: string, password: string): Promise<User> {
        const core = getCore()
        if (!core) {
            this.me = await this.fallback.login(identifier, password)
            this.userCache = this.fallback.users()
            setCurrentUserId(this.me.id)
            this.emit()
            return this.me
        }

        const normalizedIdentifier = identifier.trim()
        if (!normalizedIdentifier || !password) {
            throw new Error("Identifiant et mot de passe requis")
        }

        const raw = await this.requestCore<string>(
            (complete) => core.ngomaLoginUser(normalizedIdentifier, password, complete),
            "Impossible de se connecter à TModeler",
        )
        const user = this.parseUser(raw)
        if (!user) throw new Error("Identifiant ou mot de passe incorrect")

        this.setStoredSessionId(user.id)
        this.me = user
        setCurrentUserId(user.id)
        await this.refreshUsers(core)
        this.emit()
        return user
    }

    async register(name: string, identifier: string, password: string): Promise<User> {
        const core = getCore()
        if (!core) {
            this.me = await this.fallback.register(name, identifier, password)
            this.userCache = this.fallback.users()
            setCurrentUserId(this.me.id)
            this.emit()
            return this.me
        }

        const normalizedName = name.trim()
        const normalizedIdentifier = identifier.trim()
        if (!normalizedName || !normalizedIdentifier || !password) {
            throw new Error("Nom, identifiant et mot de passe requis")
        }

        const exists = await this.requestCore<boolean>(
            (complete) => core.ngomaUserIdentifierExists(normalizedIdentifier, complete),
            "Impossible de vérifier l'identifiant auprès de TModeler",
        )
        if (exists) {
            throw new Error("Cet identifiant est déjà utilisé")
        }

        const registrationResult = await this.requestCore<string>(
            (complete) => core.ngomaRegisterUser(
                normalizedName,
                normalizedIdentifier,
                password,
                String(Date.now()),
                complete,
            ),
            "Échec de l'inscription dans TModeler",
        )
        const user = this.parseUser(registrationResult)
        if (!user) throw new Error("Échec de l'inscription dans TModeler")

        try {
            this.setStoredSessionId(user.id)
        } catch {
            throw new Error("Compte créé, mais impossible d'enregistrer la session sur cet appareil")
        }
        this.me = user
        setCurrentUserId(user.id)
        await this.refreshUsers(core)
        this.emit()
        return user
    }

    async logout(): Promise<void> {
        if (!getCore()) {
            try {
                await this.fallback.logout()
            } finally {
                this.me = null
                this.userCache = []
                clearCurrentUserId()
                this.emit()
            }
            return
        }

        const cleared = this.clearStoredSession()
        this.me = null
        this.userCache = []
        clearCurrentUserId()
        this.emit()
        if (!cleared) throw new Error("Impossible de supprimer la session enregistrée sur cet appareil")
    }

    subscribe(listener: () => void): () => void {
        this.listeners.add(listener)
        return () => {
            this.listeners.delete(listener)
        }
    }

    users(query = ''): User[] {
        const core = getCore()
        if (!core) return this.fallback.users(query)

        const normalizedQuery = query.trim().toLowerCase()
        return this.userCache.filter((user) => !normalizedQuery ||
            user.name.toLowerCase().includes(normalizedQuery) ||
            (user.bio ?? '').toLowerCase().includes(normalizedQuery))
    }

    user(id: number): User | undefined {
        if (!getCore()) return this.fallback.user(id)
        if (this.me?.id === id) return this.me
        return this.users().find((user) => user.id === id)
    }

    updateProfile(patch: { name?: string; bio?: string }): void {
        if (!getCore()) {
            this.fallback.updateProfile(patch)
            this.me = this.fallback.user(this.me?.id ?? -1) ?? null
            this.emit()
            return
        }
        if (!this.me) return
        const core = getCore()
        if (!core) return

        const currentUser = this.me
        const name = patch.name?.trim() || currentUser.name
        const bio = patch.bio ?? currentUser.bio ?? ''
        const updatedUser = { ...currentUser, name, bio: bio || undefined }
        this.me = updatedUser
        this.userCache = this.userCache.map((user) => user.id === updatedUser.id ? updatedUser : user)
        this.emit()
        void this.requestCore<boolean>(
            (complete) => core.ngomaUpdateUserProfile(updatedUser.id, name, bio, complete),
            "Impossible de modifier le profil",
        ).then((updated) => {
            if (!updated) console.error("TModeler n'a pas mis à jour le profil")
        }).catch((error: unknown) => {
            console.error("Échec de la mise à jour du profil TModeler", error)
        })
    }

    async deleteAccount(): Promise<void> {
        if (!getCore()) {
            await this.fallback.deleteAccount()
            this.me = null
            clearCurrentUserId()
            this.emit()
            return
        }
        const user = this.me
        if (!user) return
        const core = getCore()
        if (!core) {
            throw new Error("Suppression du compte impossible")
        }
        const deleted = await this.requestCore<boolean>(
            (complete) => core.ngomaDeleteUser(user.id, complete),
            "Suppression du compte impossible",
        )
        if (!deleted) throw new Error("Suppression du compte impossible")
        await this.logout()
    }
}
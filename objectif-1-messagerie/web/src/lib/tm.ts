// Chargement du core Kotlin/Wasm (TModeler) : initialisation seulement + modèle d'exemple Note.
// Le core est construit par `npm run core:build` puis copié par `npm run sync:core` dans src/core.
// Sans lui, l'interface fonctionne quand même avec les mocks.
import { DB_NAME } from './config'

type NGomaCore = {
  ngomaInit(dbName: string): boolean
  ngomaCreateNote(title: string, content: string): number
  ngomaNoteCount(): number
  ngomaRegisterUser(name: string, identifier: string, password: string, joinedAt: string): string
  ngomaRegisterUserAsync(
    name: string,
    identifier: string,
    password: string,
    joinedAt: string,
    complete: (result: string, error: string) => void,
  ): void
  ngomaLoginUser(identifier: string, password: string): string
  ngomaLoginUserAsync(
    identifier: string,
    password: string,
    complete: (result: string, error: string) => void,
  ): void
  ngomaRestoreSession(userId: number): string
  ngomaRestoreSessionAsync(userId: number, complete: (result: string, error: string) => void): void
  ngomaLogout(): boolean
  ngomaLogout(): boolean
  ngomaGetUserById(userId: number): string
  ngomaGetAllUsers(): string
  ngomaGetAllUsersAsync(complete: (result: string, error: string) => void): void
  ngomaUserIdentifierExists(identifier: string): boolean
  ngomaUserIdentifierExistsAsync(
    identifier: string,
    complete: (exists: boolean, error: string) => void,
  ): void
  ngomaSearchUsers(query: string): string
  ngomaUpdateUserProfile(
    userId: number,
    name: string,
    bio: string,
    complete: (updated: boolean, error: string) => void,
  ): void
  ngomaDeleteUser(userId: number, complete: (deleted: boolean, error: string) => void): void
}

let core: NGomaCore | null = null

export async function startTModeler(): Promise<boolean> {
  try {
    // Présent seulement après npm run sync:core : sans lui, aucune erreur, l'interface reste sur les mocks
    const load = Object.values(import.meta.glob<{ default?: unknown }>('../core/ngoma-core-web-wasm-js.mjs'))[0]
    if (!load) return false
    const mod = await load()
    const c = (mod.default ?? mod) as NGomaCore
    if (!c.ngomaInit(DB_NAME)) return false
    core = c
    return true
  } catch {
    return false
  }
}

export function noteCount(): number | null {
  return core ? core.ngomaNoteCount() : null
}

export function createNote(title: string, content: string): boolean {
  if (!core) return false
  core.ngomaCreateNote(title, content)
  return true
}

export function getCore(): any | null { return core }

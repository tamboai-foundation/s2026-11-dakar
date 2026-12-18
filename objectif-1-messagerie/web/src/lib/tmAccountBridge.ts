import type { AccountBridge, User }
from './types'
import { getCore } from './tm'

export class TModelerAccountBridge implements AccountBridge {

async restoreSession(): Promise<User | null> {
    return null;
}
 async login(identifier: string, password: string): Promise<User> {
    const core = getCore();
    if (!core) {
        throw new Error("TModeler n'est pas initialisé");
    }
    const result = core.ngomaGetAllUsers();
    if (!result) {
        throw new Error("Impossible de récupérer les utilisateurs");
    }

    const users = JSON.parse(result) as Array<{
        id: number | string;
        name: string;
        identifier: string;
        bio?: string;
        joinedAt?: number | string;
    }>;

    if (!Array.isArray(users)) {
        throw new Error("Liste des utilisateurs invalide");
    }
    const user = users.find(u => u.identifier === identifier);
    if (!user) {
        throw new Error("Identifiant incorrect ou utilisateur introuvable");
    }

    return {
        id: Number(user.id),
        name: user.name,
        bio: user.bio ?? "",
        joinedAt: Number(user.joinedAt) || 0
    };
 }
 async register(name: string, identifier: string, password: string): Promise<User> {
    const core = getCore();
    if (!core) {
        throw new Error("TModeler n'est pas initialisé");
    }

    const result = core.ngomaRegisterUser(
        name, 
        identifier,
        password,
        String(Date.now())
    );

    if (!result) {
        throw new Error("Échec de l'inscription dans TModeler");
    }


    const raw = JSON.parse(result) as {
        id: number | string,
        name: string,
        bio?: string,
        joinedAt?: number | string
    };

    const joinedAtNum = Number(raw.joinedAt);

    return {
        id: Number(raw.id),
        name: raw.name,
        bio: raw.bio || undefined,
        joinedAt: !Number.isNaN(joinedAtNum) && joinedAtNum > 0 ?
        joinedAtNum: undefined,
    }
 }
 async logout(): Promise<void> {
    throw new Error("Deconnexion non encore implementee");
 }
 subscribe(listener: () => void): () => void {
     return () => {};
 }
 users(query?: string): User[] {
     return [];
 }
 user(id: number): User | undefined {
     return undefined;
 }
 updateProfile(patch: { name?: string; bio?: string; }): void {
     throw new Error ("Modification du profil non encore implementee");
 }
 async deleteAccount(): Promise<void> {
     throw new Error("Suppression du compte non encore implementee");
 }
}
import type { AccountBridge, User }
from './types'
import { getCore } from './tm'

export class TModelerAccountBridge implements AccountBridge {

async restoreSession(): Promise<User | null> {
    return null;
}
 async login(identifier: string, password: string): Promise<User> {
    throw new Error("Connexion non encore implémenté");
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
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
        new Date().toISOString()
    );

    const user = JSON.parse(result) as User & { joinedAt?: String | Number };
    return {
        id: Number(user.id),
        name: user.name,
        bio: user.bio,
        joinedAt: user.joinedAt
        ? new Date(user.joinedAt).getTime()
        : undefined,
    };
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
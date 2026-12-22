import { getCore } from './tm'
import { ME } from './mock'
import type { Conversation, Message, MessagingBridge } from './types'

/**
 * Pont Messagerie (Groupe 2) relié au core Kotlin/Wasm (TModeler).
 * Tâche 2.1 : Squelette de la classe et gestion des abonnements UI.
 */
export class TModelerMessagingBridge implements MessagingBridge {
  private listeners = new Set<() => void>()

  /** Accès au module Wasm compilé (ou null s'il n'est pas encore chargé). */
  protected core() {
    return getCore()
  }

  /** Prévient les composants React abonnés qu'une donnée a changé. */
  protected emit() {
    this.listeners.forEach((listener) => listener())
  }

  /** Abonnement utilisé par React (Home.tsx / ConversationView.tsx) via useBridge. */
  subscribe(listener: () => void): () => void {
    this.listeners.add(listener)
    return () => {
      this.listeners.delete(listener)
    }
  }

  private parseJsonArray<T>(raw: unknown): T[] {
    if (typeof raw !== 'string' || !raw.trim()) return []
    try {
      const parsed = JSON.parse(raw)
      return Array.isArray(parsed) ? (parsed as T[]) : []
    } catch {
      return []
    }
  }

  private resolveAuthorId(c: Record<string, unknown>): number {
    const preferredId = Number(ME) || 1
    if (typeof c.ngomaGetAllUsers === 'function') {
      const users = this.parseJsonArray<{ id?: number | string }>(
        (c.ngomaGetAllUsers as () => string)(),
      )
      if (users.length > 0) {
        const matched = users.find((u) => Number(u.id) === preferredId)
        if (matched && Number(matched.id) > 0) return Number(matched.id)
        const firstId = Number(users[0]?.id ?? 0)
        if (firstId > 0) return firstId
      }
    }

    if (typeof c.ngomaRegisterUser === 'function') {
      try {
        const res = (
          c.ngomaRegisterUser as (
            name: string,
            identifier: string,
            password: string,
            joinedAt: string,
          ) => string
        )(
          `Utilisateur ${preferredId}`,
          `user_${preferredId}@ngoma.local`,
          'ngoma-default-pass',
          String(Date.now()),
        )
        const parsed = JSON.parse(res) as { id?: number | string; user?: { id?: number | string } }
        const createdId = Number(parsed?.id ?? parsed?.user?.id ?? 0)
        if (createdId > 0) return createdId
      } catch {
        // Ignore si l'enregistrement automatique n'est pas nécessaire ou échoue
      }
    }

    return preferredId > 0 ? preferredId : 1
  }

  // Tâche 2.2 : Liste & Aperçu
  conversations(): Conversation[] {
    const c = this.core()
    if (!c || typeof c.ngomaGetAllConversations !== 'function') return []

    const rawList = this.parseJsonArray<Record<string, unknown>>(c.ngomaGetAllConversations())

    return rawList
      .map((item): Conversation | null => {
        const id = Number(item.id ?? 0)
        if (!id) return null
        return {
          id,
          title: String(item.title ?? ''),
          unread: Number(item.unread ?? 0) || 0,
          pinned: Boolean(item.pinned ?? false),
          muted: Boolean(item.muted ?? false),
          archived: Boolean(item.archived ?? false),
        }
      })
      .filter((conv): conv is Conversation => conv !== null)
  }

  lastMessage(conversationId: number): Message | undefined {
    return [...this.messages(conversationId)]
      .filter((m) => !m.deleted)
      .sort((a, b) => a.time - b.time || a.id - b.id)
      .pop()
  }

   // Tâche 2.3 : Créer une discussion
  createConversation(title: string): number {
    const cleanTitle = title.trim()
    if (!cleanTitle) return 0

    const c = this.core()
    if (!c || typeof c.ngomaCreateConversation !== 'function') return 0

    try {
      const id = Number(c.ngomaCreateConversation(cleanTitle) ?? 0)
      if (id <= 0) return 0

      if (typeof c.ngomaAddConversationMember === 'function') {
        const now = String(Date.now())
        const authorId = this.resolveAuthorId(c as Record<string, unknown>)
        c.ngomaAddConversationMember(id, authorId, 'admin', now)

        if (typeof c.ngomaGetAllUsers === 'function') {
          const users = this.parseJsonArray<{ id?: number | string; name?: string }>(
            c.ngomaGetAllUsers(),
          )
          const target = users.find(
            (u) => (u.name ?? '').trim().toLowerCase() === cleanTitle.toLowerCase(),
          )
          const targetId = Number(target?.id ?? 0)
          if (targetId > 0 && targetId !== authorId) {
            c.ngomaAddConversationMember(id, targetId, 'member', now)
          }
        }
      }

      this.emit()
      return id
    } catch {
      return 0
    }
  }


  // Tâche 2.4 : Lu / Non-lu
  markRead(conversationId: number): void {
    this.updateFlags(conversationId, { unread: 0 })
  }

  // Tâche 2.5 : Options de discussion
  /**
   * ngomaUpdateConversationFlags réécrit les 4 drapeaux à la fois :
   * on relit l'état actuel de la discussion et on ne change que le drapeau demandé.
   */
  private updateFlags(
    conversationId: number,
    patch: Partial<Pick<Conversation, 'unread' | 'pinned' | 'muted' | 'archived'>>,
  ): void {
    const c = this.core()
    if (!c || typeof c.ngomaUpdateConversationFlags !== 'function') return

    const current = this.conversations().find((conv) => conv.id === conversationId)
    if (!current) return

    const next = { ...current, ...patch }
    if (
      next.unread === current.unread &&
      next.pinned === current.pinned &&
      next.muted === current.muted &&
      next.archived === current.archived
    ) return

    try {
      const ok = c.ngomaUpdateConversationFlags(
        Number(conversationId),
        Number(next.unread),
        next.pinned ? 1 : 0,
        next.muted ? 1 : 0,
        next.archived ? 1 : 0,
      )
      if (ok) this.emit()
    } catch {
      // Évite de faire planter l'UI si le core n'est pas encore initialisé
    }
  }

  setPinned(conversationId: number, value: boolean): void {
    this.updateFlags(conversationId, { pinned: value })
  }

  setMuted(conversationId: number, value: boolean): void {
    this.updateFlags(conversationId, { muted: value })
  }

  setArchived(conversationId: number, value: boolean): void {
    this.updateFlags(conversationId, { archived: value })
  }

  // Tâche 2.6 : Lire les messages
  messages(conversationId: number): Message[] {
    const c = this.core()
    if (!c || typeof c.ngomaGetAllMessages !== 'function') return []

    const rawList = this.parseJsonArray<Record<string, unknown>>(c.ngomaGetAllMessages())

    return rawList
      .map((item): Message | null => {
        const id = Number(item.id ?? 0)
        const convId = Number(item.conversationId ?? 0)
        if (!id || convId !== conversationId) return null

        const rawReactions =
          item.reactions && typeof item.reactions === 'object' && !Array.isArray(item.reactions)
            ? (item.reactions as Record<string, unknown>)
            : {}

        const reactions: Record<string, number> = {}
        for (const [emoji, users] of Object.entries(rawReactions)) {
          if (!emoji) continue
          const count = Array.isArray(users) ? users.length : Number(users ?? 0)
          if (!Number.isNaN(count) && count > 0) {
            reactions[emoji] = count
          }
        }

        const timeNum = Number(item.time)
        const replyToNum = Number(item.replyToId ?? 0)
        const attachmentStr = typeof item.attachment === 'string' ? item.attachment : ''

        return {
          id,
          conversationId: convId,
          authorId: Number(item.authorId ?? 0),
          text: String(item.text ?? ''),
          time: Number.isNaN(timeNum) ? Date.now() : timeNum,
          replyToId: replyToNum > 0 ? replyToNum : undefined,
          edited: Boolean(item.edited ?? false),
          deleted: Boolean(item.deleted ?? false),
          attachment: attachmentStr.length > 0 ? attachmentStr : undefined,
          reactions,
        }
      })
      .filter((msg): msg is Message => msg !== null)
  }

  // Tâche 2.7 : Envoyer un message
  send(conversationId: number, text: string, opts?: { replyToId?: number; attachment?: string }): void {
    const trimmed = text.trim()
    const attachment = opts?.attachment?.trim() ?? ''
    if (!trimmed && !attachment) return

    const c = this.core()
    if (!c || typeof c.ngomaSendMessage !== 'function') return

    const authorId = this.resolveAuthorId(c as Record<string, unknown>)
    const time = String(Date.now())
    const replyToId = opts?.replyToId ?? 0

    try {
      const id = Number(
        c.ngomaSendMessage(
          Number(conversationId),
          Number(authorId),
          trimmed,
          time,
          Number(replyToId),
          attachment,
        ),
      )
      // ngomaSendMessage renvoie 0 si rien n'a été enregistré (discussion ou auteur introuvable)
      if (id > 0) this.emit()
    } catch {
      // Évite de faire planter l'UI si le core n'est pas encore initialisé
    }
  }

  // Tâche 2.8 : Modifier & Supprimer
  edit(messageId: number, text: string): void {
    const trimmed = text.trim()
    if (!messageId || !trimmed) return

    const c = this.core()
    if (!c || typeof c.ngomaEditMessage !== 'function') return

    try {
      const ok = Boolean(c.ngomaEditMessage(Number(messageId), trimmed))
      if (ok) this.emit()
    } catch {
      // Évite de faire planter l'UI si le core n'est pas encore initialisé
    }
  }

  remove(messageId: number): void {
    if (!messageId) return

    const c = this.core()
    if (!c || typeof c.ngomaDeleteMessage !== 'function') return

    try {
      const ok = Boolean(c.ngomaDeleteMessage(Number(messageId)))
      if (ok) this.emit()
    } catch {
      // Évite de faire planter l'UI si le core n'est pas encore initialisé
    }
  }

  // Tâche 2.9 : Réactions
  /**
   * Ajoute la réaction de l'utilisateur courant, ou la retire si elle existe déjà (bascule).
   * Le core expose ngomaToggleMessageReaction (remplace l'ancien ngomaUpdateMessageReactions depuis F1-15).
   */
  react(messageId: number, emoji: string): void {
    const value = emoji.trim()
    if (!messageId || !value) return

    const c = this.core()
    if (!c || typeof c.ngomaToggleMessageReaction !== 'function') return

    try {
      const authorId = this.resolveAuthorId(c as Record<string, unknown>)
      const ok = c.ngomaToggleMessageReaction(Number(messageId), Number(authorId), value)
      if (ok) this.emit()
    } catch {
      // Évite de faire planter l'UI si le core n'est pas encore initialisé
    }
  }
}
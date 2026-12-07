import { getCore } from './tm'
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

  // Tâche 2.2 : Liste & Aperçu
  conversations(): Conversation[] {
    return []
  }

  lastMessage(_conversationId: number): Message | undefined {
    return undefined
  }

  // Tâche 2.3 : Créer une discussion
  createConversation(_title: string): number {
    return 0
  }

  // Tâche 2.4 : Lu / Non-lu
  markRead(_conversationId: number): void {}

  // Tâche 2.5 : Options de discussion
  setPinned(_conversationId: number, _value: boolean): void {}

  setMuted(_conversationId: number, _value: boolean): void {}

  setArchived(_conversationId: number, _value: boolean): void {}

  // Tâche 2.6 : Lire les messages
  messages(_conversationId: number): Message[] {
    return []
  }

  // Tâche 2.7 : Envoyer un message
  send(_conversationId: number, _text: string, _opts?: { replyToId?: number; attachment?: string }): void {}

  // Tâche 2.8 : Modifier & Supprimer
  edit(_messageId: number, _text: string): void {}

  remove(_messageId: number): void {}

  // Tâche 2.9 : Réactions
  react(_messageId: number, _emoji: string): void {}
}
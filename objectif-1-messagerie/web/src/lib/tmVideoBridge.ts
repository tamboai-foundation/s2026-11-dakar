import { getCore } from './tm'
import type { Post, PostComment, VideoBridge } from './types'

/**
 * Pont UI <-> TModeler pour les publications (Module 1 SI, module 3).
 *
 * Toutes les opérations passent par les fonctions globales du core Kotlin/Wasm
 * (`ngomaCreatePost`, `ngomaGetAllPosts`, `ngomaTogglePostLike`, ...). Le core
 * renvoie du JSON : il est converti ici vers les types de l'interface UI.
 *
 * Les écrans s'abonnent via `subscribe(listener)` et sont prévenus (`notify`)
 * après chaque écriture réussie, pour relire l'état réel de la base.
 */

/** Signature des fonctions Wasm du groupe 3 (publications, likes, commentaires). */
type NGomaVideoApi = {
  ngomaCreatePost(authorId: number, caption: string, mediaUrl: string, mediaType: string, time: string): number
  ngomaGetAllPosts(): string
  ngomaEditPost(postId: number, caption: string): boolean
  ngomaTogglePostLike(postId: number, userId: number): boolean
  ngomaDeletePost(postId: number): boolean

  ngomaAddComment(postId: number, authorId: number, text: string, time: string, parentId: number): number
  ngomaGetAllComments(): string
  ngomaEditComment(commentId: number, text: string): boolean
  ngomaDeleteComment(commentId: number): boolean
  ngomaToggleCommentLike(commentId: number, userId: number): boolean
}

/** Forme JSON réellement émise par `NGomaCore.getAllPostsJson()`. */
type RawPost = {
  id: number
  authorId: number
  caption: string
  mediaUrl: string
  /** Chaîne vide quand la publication n'a pas de média. */
  mediaType: string
  time: number
  edited: boolean
  likes: number[]
}

/** Forme JSON réellement émise par `NGomaCore.getAllCommentsJson()`. */
type RawComment = {
  id: number
  postId: number
  authorId: number
  text: string
  time: number
  /** `0` quand le commentaire n'est pas une réponse. */
  parentId: number
  edited: boolean
  deleted: boolean
  likes: number[]
}

/** Core initialisé par `startTModeler()` ; lève une erreur explicite sinon (aucune donnée factice). */
function api(): NGomaVideoApi {
  const core = getCore()
  if (!core) {
    throw new Error('TModeler non initialisé : appeler startTModeler() avant d’utiliser le pont des publications.')
  }
  return core as NGomaVideoApi
}

/** Désérialise un tableau JSON du core (frontière de données non typée). */
function readJson<T>(json: string, source: string): T[] {
  const value: unknown = JSON.parse(json)
  if (!Array.isArray(value)) throw new Error(`Réponse TModeler invalide pour ${source} : un tableau JSON était attendu.`)
  return value as T[]
}

/** Le core stocke `mediaType = ""` sans média ; l'UI attend un type absent. */
function toPost(raw: RawPost): Post {
  const mediaType =
    raw.mediaUrl && (raw.mediaType === 'image' || raw.mediaType === 'video') ? raw.mediaType : undefined
  return {
    id: raw.id,
    authorId: raw.authorId,
    caption: raw.caption,
    mediaUrl: raw.mediaUrl,
    mediaType,
    time: raw.time,
    edited: raw.edited,
    likes: raw.likes,
  }
}

/** Le core stocke `parentId = 0` pour un commentaire racine ; l'UI attend un parent absent. */
function toComment(raw: RawComment): PostComment {
  return {
    id: raw.id,
    postId: raw.postId,
    authorId: raw.authorId,
    text: raw.text,
    time: raw.time,
    parentId: raw.parentId > 0 ? raw.parentId : undefined,
    edited: raw.edited,
    deleted: raw.deleted,
    likes: raw.likes,
  }
}

/** Ordre du fil : plus récent d'abord, identifiant décroissant pour départager. */
function byTimeDesc(a: { time: number; id: number }, b: { time: number; id: number }): number {
  return b.time - a.time || b.id - a.id
}

/** Ordre des commentaires : plus ancien d'abord (fil de discussion). */
function byTimeAsc(a: { time: number; id: number }, b: { time: number; id: number }): number {
  return a.time - b.time || a.id - b.id
}

export class VideoBridgeTModeler implements VideoBridge {
  private readonly listeners = new Set<() => void>()
  private readonly currentUserId: () => number

  /**
   * `currentUserId` fournit l'identifiant de l'utilisateur connecté.
   * Valeur par défaut temporaire : 1, l'identifiant attribué par `AccountBridgeMock`.
   * Au branchement du pont de compte TModeler, passer `() => compte.userId` évite
   * tout import circulaire avec `bridge.ts`.
   */
  constructor(currentUserId: () => number = () => 1) {
    this.currentUserId = currentUserId
  }

  subscribe(listener: () => void): () => void {
    this.listeners.add(listener)
    return () => {
      this.listeners.delete(listener)
    }
  }

  /** Copie des écouteurs : un abonné peut se désabonner pendant la notification. */
  private notify(): void {
    for (const listener of [...this.listeners]) listener()
  }

  posts(): Post[] {
    return readJson<RawPost>(api().ngomaGetAllPosts(), 'les publications').map(toPost).sort(byTimeDesc)
  }

  userPosts(userId: number): Post[] {
    return this.posts().filter((post) => post.authorId === userId)
  }

  publish(input: { caption: string; file?: File }): Post {
    const mediaUrl = input.file ? URL.createObjectURL(input.file) : ''
    const mediaType = input.file ? (input.file.type.startsWith('image/') ? 'image' : 'video') : ''
    const id = api().ngomaCreatePost(
      this.currentUserId(),
      input.caption.trim(),
      mediaUrl,
      mediaType,
      String(Date.now()),
    )
    const created = id > 0 ? this.posts().find((post) => post.id === id) : undefined
    if (!created) {
      if (mediaUrl) URL.revokeObjectURL(mediaUrl)
      throw new Error("La publication n'a pas pu être créée dans TModeler.")
    }
    this.notify()
    return created
  }

  editPost(postId: number, caption: string): void {
    const trimmed = caption.trim();
    const existing = this.posts().find((p) => p.id === postId);
    if (!existing) {
      throw new Error(`Publication introuvable (id ${postId}) : elle n'existe pas ou elle est deja supprimee.`);
    }
    if (existing.authorId !== this.currentUserId()) {
      throw new Error("Seul l'auteur peut modifier cette publication.");
    }
    if (!trimmed && !existing.mediaUrl) {
      throw new Error('La description ne peut pas etre vide pour une publication sans media.');
    }
    if (trimmed === existing.caption) {
      return;
    }
    if (api().ngomaEditPost(postId, trimmed)) {
      this.notify();
    } else {
      throw new Error('Impossible de modifier la publication dans TModeler.');
    }
  }

  removePost(postId: number): void {
    const existing = this.posts().find((p) => p.id === postId);
    if (!existing) {
      throw new Error(`Publication introuvable (id ${postId}) : elle n'existe pas ou elle est deja supprimee.`);
    }
    if (existing.authorId !== this.currentUserId()) {
      throw new Error("Seul l'auteur peut supprimer cette publication.");
    }
    if (!api().ngomaDeletePost(postId)) {
      throw new Error('Impossible de supprimer la publication dans TModeler.');
    }
    for (const comment of this.comments(postId)) {
      if (!comment.deleted) {
        api().ngomaDeleteComment(comment.id);
      }
    }
    this.notify();
  }

  toggleLike(postId: number): void {
    if (api().ngomaTogglePostLike(postId, this.currentUserId())) this.notify()
  }

  comments(postId: number): PostComment[] {
    return readJson<RawComment>(api().ngomaGetAllComments(), 'les commentaires')
      .filter((comment) => comment.postId === postId)
      .map(toComment)
      .sort(byTimeAsc)
  }

  addComment(postId: number, text: string, parentId?: number): void {
    const id = api().ngomaAddComment(
      postId,
      this.currentUserId(),
      text.trim(),
      String(Date.now()),
      parentId ?? 0,
    )
    if (id > 0) this.notify()
  }

  editComment(commentId: number, text: string): void {
    if (api().ngomaEditComment(commentId, text.trim())) this.notify()
  }

  removeComment(commentId: number): void {
    if (api().ngomaDeleteComment(commentId)) this.notify()
  }

  toggleCommentLike(commentId: number): void {
    if (api().ngomaToggleCommentLike(commentId, this.currentUserId())) this.notify()
  }
}

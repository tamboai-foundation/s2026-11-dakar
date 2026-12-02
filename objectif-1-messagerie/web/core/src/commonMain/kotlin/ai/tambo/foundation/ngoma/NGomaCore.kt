@file:OptIn(ExperimentalJsExport::class)

package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.generated.registerAllTModels
import ai.tambo.foundation.ngoma.models.*
import ai.tambo.tmodeler.ms.ext.all
import ai.tambo.tmodeler.ms.ext.save
import ai.tambo.tmodeler.scheduler.TGate
import ai.tambo.tmodeler.tmodelerInit
import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import kotlin.js.JsName

object NGomaCore {
    const val DB_VERSION = 2
    private var ready = false

    fun init(dbName: String): Boolean {
        if (ready) return true
        registerAllTModels()
        if (!tmodelerInit("$dbName-$DB_VERSION")) return false
        ready = true
        return true
    }

    private fun esc(s: String): String =
        s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "")

    // --- GROUPE 1 : UTILISATEURS ---
    fun registerUser(name: String, identifier: String, password: String, joinedAt: String): String =
        TGate.data {
            val u = User()
            u.name_ = name
            u.identifier_ = identifier
            u.password_ = password
            u.joinedAt_ = joinedAt
            User.tms.save(u)
            """{"id":${u.id_},"name":"${esc(u.name_)}","bio":"${esc(u.bio_)}","joinedAt":${u.joinedAt_}}"""
        }

    fun getAllUsersJson(): String =
        TGate.data {
            val list = User.tms.all().filter { it.deleted_ == 0L }
            list.joinToString(prefix = "[", postfix = "]") { u ->
                """{"id":${u.id_},"name":"${esc(u.name_)}","identifier":"${esc(u.identifier_)}","password":"${esc(u.password_)}","bio":"${esc(u.bio_)}","joinedAt":${u.joinedAt_}}"""
            }
        }

    fun updateUserProfile(userId: Double, name: String, bio: String): Boolean =
        TGate.data {
            val targetId = userId.toLong()
            val user = User.tms.all().find { it.id_ == targetId && it.deleted_ == 0L } ?: return@data false
            if (name.isNotEmpty()) user.name_ = name
            user.bio_ = bio
            User.tms.save(user)
            true
        }

    fun deleteUser(userId: Double): Boolean =
        TGate.data {
            val targetId = userId.toLong()
            val user = User.tms.all().find { it.id_ == targetId } ?: return@data false
            user.deleted_ = 1L
            User.tms.save(user)
            true
        }

    // --- GROUPE 2 : MESSAGERIE ---
    fun createConversation(title: String): Double =
        TGate.data {
            val c = Conversation()
            c.title_ = title
            Conversation.tms.save(c)
            c.id_.toDouble()
        }

    fun getAllConversationsJson(): String =
        TGate.data {
            val list = Conversation.tms.all()
            list.joinToString(prefix = "[", postfix = "]") { c ->
                """{"id":${c.id_},"title":"${esc(c.title_)}","unread":${c.unread_},"pinned":${c.pinned_ == 1L},"muted":${c.muted_ == 1L},"archived":${c.archived_ == 1L}}"""
            }
        }

    fun updateConversationFlags(convId: Double, unread: Double, pinned: Double, muted: Double, archived: Double): Boolean =
        TGate.data {
            val targetId = convId.toLong()
            val c = Conversation.tms.all().find { it.id_ == targetId } ?: return@data false
            c.unread_ = unread.toLong()
            c.pinned_ = pinned.toLong()
            c.muted_ = muted.toLong()
            c.archived_ = archived.toLong()
            Conversation.tms.save(c)
            true
        }

    fun sendMessage(convId: Double, authorId: Double, text: String, time: String, replyToId: Double, attachment: String): Double =
        TGate.data {
            val m = Message()
            m.conversationId_ = convId.toLong()
            m.authorId_ = authorId.toLong()
            m.text_ = text
            m.time_ = time
            m.replyToId_ = replyToId.toLong()
            m.attachment_ = attachment
            Message.tms.save(m)
            m.id_.toDouble()
        }

    fun getAllMessagesJson(): String =
        TGate.data {
            val list = Message.tms.all()
            list.joinToString(prefix = "[", postfix = "]") { m ->
                """{"id":${m.id_},"conversationId":${m.conversationId_},"authorId":${m.authorId_},"text":"${esc(m.text_)}","time":${m.time_},"replyToId":${m.replyToId_},"edited":${m.edited_ == 1L},"deleted":${m.deleted_ == 1L},"attachment":"${esc(m.attachment_)}","reactions":${m.reactionsJson_}}"""
            }
        }

    fun editMessage(messageId: Double, newText: String): Boolean =
        TGate.data {
            val targetId = messageId.toLong()
            val m = Message.tms.all().find { it.id_ == targetId } ?: return@data false
            m.text_ = newText
            m.edited_ = 1L
            Message.tms.save(m)
            true
        }

    fun deleteMessage(messageId: Double): Boolean =
        TGate.data {
            val targetId = messageId.toLong()
            val m = Message.tms.all().find { it.id_ == targetId } ?: return@data false
            m.deleted_ = 1L
            m.text_ = ""
            Message.tms.save(m)
            true
        }

    fun updateMessageReactions(messageId: Double, reactionsJson: String): Boolean =
        TGate.data {
            val targetId = messageId.toLong()
            val m = Message.tms.all().find { it.id_ == targetId } ?: return@data false
            m.reactionsJson_ = reactionsJson
            Message.tms.save(m)
            true
        }

    // --- GROUPE 3 : PUBLICATIONS & COMMENTAIRES ---
    fun createPost(authorId: Double, caption: String, mediaUrl: String, mediaType: String, time: String): Double =
        TGate.data {
            val p = Post()
            p.authorId_ = authorId.toLong()
            p.caption_ = caption
            p.mediaUrl_ = mediaUrl
            p.mediaType_ = mediaType
            p.time_ = time
            Post.tms.save(p)
            p.id_.toDouble()
        }

    fun getAllPostsJson(): String =
        TGate.data {
            val list = Post.tms.all().filter { it.deleted_ == 0L }
            list.joinToString(prefix = "[", postfix = "]") { p ->
                """{"id":${p.id_},"authorId":${p.authorId_},"caption":"${esc(p.caption_)}","mediaUrl":"${esc(p.mediaUrl_)}","mediaType":"${esc(p.mediaType_)}","time":${p.time_},"edited":${p.edited_ == 1L},"likes":${p.likesJson_}}"""
            }
        }

    fun editPost(postId: Double, caption: String): Boolean =
        TGate.data {
            val targetId = postId.toLong()
            val p = Post.tms.all().find { it.id_ == targetId && it.deleted_ == 0L } ?: return@data false
            p.caption_ = caption
            p.edited_ = 1L
            Post.tms.save(p)
            true
        }

    fun updatePostLikes(postId: Double, likesJson: String): Boolean =
        TGate.data {
            val targetId = postId.toLong()
            val p = Post.tms.all().find { it.id_ == targetId && it.deleted_ == 0L } ?: return@data false
            p.likesJson_ = likesJson
            Post.tms.save(p)
            true
        }

    fun deletePost(postId: Double): Boolean =
        TGate.data {
            val targetId = postId.toLong()
            val p = Post.tms.all().find { it.id_ == targetId } ?: return@data false
            p.deleted_ = 1L
            Post.tms.save(p)
            true
        }

    fun addComment(postId: Double, authorId: Double, text: String, time: String, parentId: Double): Double =
        TGate.data {
            val c = PostComment()
            c.postId_ = postId.toLong()
            c.authorId_ = authorId.toLong()
            c.text_ = text
            c.time_ = time
            c.parentId_ = parentId.toLong()
            PostComment.tms.save(c)
            c.id_.toDouble()
        }

    fun getAllCommentsJson(): String =
        TGate.data {
            val list = PostComment.tms.all()
            list.joinToString(prefix = "[", postfix = "]") { c ->
                """{"id":${c.id_},"postId":${c.postId_},"authorId":${c.authorId_},"text":"${esc(c.text_)}","time":${c.time_},"parentId":${c.parentId_},"edited":${c.edited_ == 1L},"deleted":${c.deleted_ == 1L},"likes":${c.likesJson_}}"""
            }
        }

    fun editComment(commentId: Double, text: String): Boolean =
        TGate.data {
            val targetId = commentId.toLong()
            val c = PostComment.tms.all().find { it.id_ == targetId } ?: return@data false
            c.text_ = text
            c.edited_ = 1L
            PostComment.tms.save(c)
            true
        }

    fun deleteComment(commentId: Double): Boolean =
        TGate.data {
            val targetId = commentId.toLong()
            val c = PostComment.tms.all().find { it.id_ == targetId } ?: return@data false
            c.deleted_ = 1L
            c.text_ = ""
            PostComment.tms.save(c)
            true
        }

    fun updateCommentLikes(commentId: Double, likesJson: String): Boolean =
        TGate.data {
            val targetId = commentId.toLong()
            val c = PostComment.tms.all().find { it.id_ == targetId } ?: return@data false
            c.likesJson_ = likesJson
            PostComment.tms.save(c)
            true
        }
}

@JsExport @JsName("ngomaInit")
fun ngomaInit(dbName: String): Boolean = try { NGomaCore.init(dbName) } catch (_: Throwable) { false }

@JsExport @JsName("ngomaRegisterUser")
fun ngomaRegisterUser(name: String, identifier: String, password: String, joinedAt: String): String =
    NGomaCore.registerUser(name, identifier, password, joinedAt)

@JsExport @JsName("ngomaGetAllUsers")
fun ngomaGetAllUsers(): String = NGomaCore.getAllUsersJson()

@JsExport @JsName("ngomaUpdateUserProfile")
fun ngomaUpdateUserProfile(userId: Double, name: String, bio: String): Boolean =
    NGomaCore.updateUserProfile(userId, name, bio)

@JsExport @JsName("ngomaDeleteUser")
fun ngomaDeleteUser(userId: Double): Boolean = NGomaCore.deleteUser(userId)

@JsExport @JsName("ngomaCreateConversation")
fun ngomaCreateConversation(title: String): Double = NGomaCore.createConversation(title)

@JsExport @JsName("ngomaGetAllConversations")
fun ngomaGetAllConversations(): String = NGomaCore.getAllConversationsJson()

@JsExport @JsName("ngomaUpdateConversationFlags")
fun ngomaUpdateConversationFlags(convId: Double, unread: Double, pinned: Double, muted: Double, archived: Double): Boolean =
    NGomaCore.updateConversationFlags(convId, unread, pinned, muted, archived)

@JsExport @JsName("ngomaSendMessage")
fun ngomaSendMessage(convId: Double, authorId: Double, text: String, time: String, replyToId: Double, attachment: String): Double =
    NGomaCore.sendMessage(convId, authorId, text, time, replyToId, attachment)

@JsExport @JsName("ngomaGetAllMessages")
fun ngomaGetAllMessages(): String = NGomaCore.getAllMessagesJson()

@JsExport @JsName("ngomaEditMessage")
fun ngomaEditMessage(messageId: Double, newText: String): Boolean = NGomaCore.editMessage(messageId, newText)

@JsExport @JsName("ngomaDeleteMessage")
fun ngomaDeleteMessage(messageId: Double): Boolean = NGomaCore.deleteMessage(messageId)

@JsExport @JsName("ngomaUpdateMessageReactions")
fun ngomaUpdateMessageReactions(messageId: Double, reactionsJson: String): Boolean =
    NGomaCore.updateMessageReactions(messageId, reactionsJson)

@JsExport @JsName("ngomaCreatePost")
fun ngomaCreatePost(authorId: Double, caption: String, mediaUrl: String, mediaType: String, time: String): Double =
    NGomaCore.createPost(authorId, caption, mediaUrl, mediaType, time)

@JsExport @JsName("ngomaGetAllPosts")
fun ngomaGetAllPosts(): String = NGomaCore.getAllPostsJson()

@JsExport @JsName("ngomaEditPost")
fun ngomaEditPost(postId: Double, caption: String): Boolean = NGomaCore.editPost(postId, caption)

@JsExport @JsName("ngomaUpdatePostLikes")
fun ngomaUpdatePostLikes(postId: Double, likesJson: String): Boolean = NGomaCore.updatePostLikes(postId, likesJson)

@JsExport @JsName("ngomaDeletePost")
fun ngomaDeletePost(postId: Double): Boolean = NGomaCore.deletePost(postId)

@JsExport @JsName("ngomaAddComment")
fun ngomaAddComment(postId: Double, authorId: Double, text: String, time: String, parentId: Double): Double =
    NGomaCore.addComment(postId, authorId, text, time, parentId)

@JsExport @JsName("ngomaGetAllComments")
fun ngomaGetAllComments(): String = NGomaCore.getAllCommentsJson()

@JsExport @JsName("ngomaEditComment")
fun ngomaEditComment(commentId: Double, text: String): Boolean = NGomaCore.editComment(commentId, text)

@JsExport @JsName("ngomaDeleteComment")
fun ngomaDeleteComment(commentId: Double): Boolean = NGomaCore.deleteComment(commentId)

@JsExport @JsName("ngomaUpdateCommentLikes")
fun ngomaUpdateCommentLikes(commentId: Double, likesJson: String): Boolean =
    NGomaCore.updateCommentLikes(commentId, likesJson)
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
    fun registerUser(name: String, identifier: String, password: String, joinedAt: String): String {
        var json = ""
        TGate.data {
            val u = User()
            u.name_ = name
            u.identifier_ = identifier
            u.password_ = password
            u.joinedAt_ = joinedAt
            User.tms.save(u)
            json = """{"id":${u.id_},"name":"${esc(u.name_)}","bio":"${esc(u.bio_)}","joinedAt":${u.joinedAt_}}"""
        }
        return json
    }

    fun getAllUsersJson(): String {
        var json = "[]"
        TGate.data {
            val list = User.tms.all().filter { it.deleted_ == 0L }
            json = list.joinToString(prefix = "[", postfix = "]") { u ->
                """{"id":${u.id_},"name":"${esc(u.name_)}","identifier":"${esc(u.identifier_)}","password":"${esc(u.password_)}","bio":"${esc(u.bio_)}","joinedAt":${u.joinedAt_}}"""
            }
        }
        return json
    }

    fun updateUserProfile(userId: Double, name: String, bio: String): Boolean {
        var ok = false
        TGate.data {
            val targetId = userId.toLong()
            val user = User.tms.all().find { it.id_ == targetId && it.deleted_ == 0L }
            if (user != null) {
                if (name.isNotEmpty()) user.name_ = name
                user.bio_ = bio
                User.tms.save(user)
                ok = true
            }
        }
        return ok
    }

    fun deleteUser(userId: Double): Boolean {
        var ok = false
        TGate.data {
            val targetId = userId.toLong()
            val user = User.tms.all().find { it.id_ == targetId }
            if (user != null) {
                user.deleted_ = 1L
                User.tms.save(user)
                ok = true
            }
        }
        return ok
    }

    // --- GROUPE 2 : MESSAGERIE ---
    fun createConversation(title: String): Double {
        var id = 0.0
        TGate.data {
            val c = Conversation()
            c.title_ = title
            Conversation.tms.save(c)
            id = c.id_.toDouble()
        }
        return id
    }

    fun getAllConversationsJson(): String {
        var json = "[]"
        TGate.data {
            val list = Conversation.tms.all()
            json = list.joinToString(prefix = "[", postfix = "]") { c ->
                """{"id":${c.id_},"title":"${esc(c.title_)}","unread":${c.unread_},"pinned":${c.pinned_ == 1L},"muted":${c.muted_ == 1L},"archived":${c.archived_ == 1L}}"""
            }
        }
        return json
    }

    fun updateConversationFlags(convId: Double, unread: Double, pinned: Double, muted: Double, archived: Double): Boolean {
        var ok = false
        TGate.data {
            val targetId = convId.toLong()
            val c = Conversation.tms.all().find { it.id_ == targetId }
            if (c != null) {
                c.unread_ = unread.toLong()
                c.pinned_ = pinned.toLong()
                c.muted_ = muted.toLong()
                c.archived_ = archived.toLong()
                Conversation.tms.save(c)
                ok = true
            }
        }
        return ok
    }

    fun sendMessage(convId: Double, authorId: Double, text: String, time: String, replyToId: Double, attachment: String): Double {
        var id = 0.0
        TGate.data {
            val m = Message()
            m.conversationId_ = convId.toLong()
            m.authorId_ = authorId.toLong()
            m.text_ = text
            m.time_ = time
            m.replyToId_ = replyToId.toLong()
            m.attachment_ = attachment
            Message.tms.save(m)
            id = m.id_.toDouble()
        }
        return id
    }

    fun getAllMessagesJson(): String {
        var json = "[]"
        TGate.data {
            val list = Message.tms.all()
            json = list.joinToString(prefix = "[", postfix = "]") { m ->
                """{"id":${m.id_},"conversationId":${m.conversationId_},"authorId":${m.authorId_},"text":"${esc(m.text_)}","time":${m.time_},"replyToId":${m.replyToId_},"edited":${m.edited_ == 1L},"deleted":${m.deleted_ == 1L},"attachment":"${esc(m.attachment_)}","reactions":${m.reactionsJson_}}"""
            }
        }
        return json
    }

    fun editMessage(messageId: Double, newText: String): Boolean {
        var ok = false
        TGate.data {
            val targetId = messageId.toLong()
            val m = Message.tms.all().find { it.id_ == targetId }
            if (m != null) {
                m.text_ = newText
                m.edited_ = 1L
                Message.tms.save(m)
                ok = true
            }
        }
        return ok
    }

    fun deleteMessage(messageId: Double): Boolean {
        var ok = false
        TGate.data {
            val targetId = messageId.toLong()
            val m = Message.tms.all().find { it.id_ == targetId }
            if (m != null) {
                m.deleted_ = 1L
                m.text_ = ""
                Message.tms.save(m)
                ok = true
            }
        }
        return ok
    }

    fun updateMessageReactions(messageId: Double, reactionsJson: String): Boolean {
        var ok = false
        TGate.data {
            val targetId = messageId.toLong()
            val m = Message.tms.all().find { it.id_ == targetId }
            if (m != null) {
                m.reactionsJson_ = reactionsJson
                Message.tms.save(m)
                ok = true
            }
        }
        return ok
    }

    // --- GROUPE 3 : PUBLICATIONS & COMMENTAIRES ---
    fun createPost(authorId: Double, caption: String, mediaUrl: String, mediaType: String, time: String): Double {
        var id = 0.0
        TGate.data {
            val p = Post()
            p.authorId_ = authorId.toLong()
            p.caption_ = caption
            p.mediaUrl_ = mediaUrl
            p.mediaType_ = mediaType
            p.time_ = time
            Post.tms.save(p)
            id = p.id_.toDouble()
        }
        return id
    }

    fun getAllPostsJson(): String {
        var json = "[]"
        TGate.data {
            val list = Post.tms.all().filter { it.deleted_ == 0L }
            json = list.joinToString(prefix = "[", postfix = "]") { p ->
                """{"id":${p.id_},"authorId":${p.authorId_},"caption":"${esc(p.caption_)}","mediaUrl":"${esc(p.mediaUrl_)}","mediaType":"${esc(p.mediaType_)}","time":${p.time_},"edited":${p.edited_ == 1L},"likes":${p.likesJson_}}"""
            }
        }
        return json
    }

    fun editPost(postId: Double, caption: String): Boolean {
        var ok = false
        TGate.data {
            val targetId = postId.toLong()
            val p = Post.tms.all().find { it.id_ == targetId && it.deleted_ == 0L }
            if (p != null) {
                p.caption_ = caption
                p.edited_ = 1L
                Post.tms.save(p)
                ok = true
            }
        }
        return ok
    }

    fun updatePostLikes(postId: Double, likesJson: String): Boolean {
        var ok = false
        TGate.data {
            val targetId = postId.toLong()
            val p = Post.tms.all().find { it.id_ == targetId && it.deleted_ == 0L }
            if (p != null) {
                p.likesJson_ = likesJson
                Post.tms.save(p)
                ok = true
            }
        }
        return ok
    }

    fun deletePost(postId: Double): Boolean {
        var ok = false
        TGate.data {
            val targetId = postId.toLong()
            val p = Post.tms.all().find { it.id_ == targetId }
            if (p != null) {
                p.deleted_ = 1L
                Post.tms.save(p)
                ok = true
            }
        }
        return ok
    }

    fun addComment(postId: Double, authorId: Double, text: String, time: String, parentId: Double): Double {
        var id = 0.0
        TGate.data {
            val c = PostComment()
            c.postId_ = postId.toLong()
            c.authorId_ = authorId.toLong()
            c.text_ = text
            c.time_ = time
            c.parentId_ = parentId.toLong()
            PostComment.tms.save(c)
            id = c.id_.toDouble()
        }
        return id
    }

    fun getAllCommentsJson(): String {
        var json = "[]"
        TGate.data {
            val list = PostComment.tms.all()
            json = list.joinToString(prefix = "[", postfix = "]") { c ->
                """{"id":${c.id_},"postId":${c.postId_},"authorId":${c.authorId_},"text":"${esc(c.text_)}","time":${c.time_},"parentId":${c.parentId_},"edited":${c.edited_ == 1L},"deleted":${c.deleted_ == 1L},"likes":${c.likesJson_}}"""
            }
        }
        return json
    }

    fun editComment(commentId: Double, text: String): Boolean {
        var ok = false
        TGate.data {
            val targetId = commentId.toLong()
            val c = PostComment.tms.all().find { it.id_ == targetId }
            if (c != null) {
                c.text_ = text
                c.edited_ = 1L
                PostComment.tms.save(c)
                ok = true
            }
        }
        return ok
    }

    fun deleteComment(commentId: Double): Boolean {
        var ok = false
        TGate.data {
            val targetId = commentId.toLong()
            val c = PostComment.tms.all().find { it.id_ == targetId }
            if (c != null) {
                c.deleted_ = 1L
                c.text_ = ""
                PostComment.tms.save(c)
                ok = true
            }
        }
        return ok
    }

    fun updateCommentLikes(commentId: Double, likesJson: String): Boolean {
        var ok = false
        TGate.data {
            val targetId = commentId.toLong()
            val c = PostComment.tms.all().find { it.id_ == targetId }
            if (c != null) {
                c.likesJson_ = likesJson
                PostComment.tms.save(c)
                ok = true
            }
        }
        return ok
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
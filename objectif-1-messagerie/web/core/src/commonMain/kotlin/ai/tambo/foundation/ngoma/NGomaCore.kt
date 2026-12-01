@file:OptIn(ExperimentalJsExport::class)

package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.generated.registerAllTModels
import ai.tambo.foundation.ngoma.models.*
import ai.tambo.tmodeler.ms.ext.filter
import ai.tambo.tmodeler.ms.ext.lazy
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
        val u = User()
        u.name_ = name
        u.identifier_ = identifier
        u.password_ = password
        u.joinedAt_ = joinedAt
        u.isave()
        return """{"id":${u.id_},"name":"${esc(u.name_)}","bio":"${esc(u.bio_)}","joinedAt":${u.joinedAt_}}"""
    }

    fun getAllUsersJson(): String {
        val list = User.tms.with(User()).lazy().filter().coreBuild().filter { it.deleted_ == 0L }
        return list.joinToString(prefix = "[", postfix = "]") { u ->
            """{"id":${u.id_},"name":"${esc(u.name_)}","identifier":"${esc(u.identifier_)}","password":"${esc(u.password_)}","bio":"${esc(u.bio_)}","joinedAt":${u.joinedAt_}}"""
        }
    }

    fun updateUserProfile(userId: Double, name: String, bio: String): Boolean {
        val targetId = userId.toLong()
        val user = User.tms.with(User()).lazy().filter().coreBuild().find { it.id_ == targetId && it.deleted_ == 0L } ?: return false
        if (name.isNotEmpty()) user.name_ = name
        user.bio_ = bio
        user.isave()
        return true
    }

    fun deleteUser(userId: Double): Boolean {
        val targetId = userId.toLong()
        val user = User.tms.with(User()).lazy().filter().coreBuild().find { it.id_ == targetId } ?: return false
        user.deleted_ = 1L
        user.isave()
        return true
    }

    // --- GROUPE 2 : MESSAGERIE ---
    fun createConversation(title: String): Double {
        val c = Conversation()
        c.title_ = title
        c.isave()
        return c.id_.toDouble()
    }

    fun getAllConversationsJson(): String {
        val list = Conversation.tms.with(Conversation()).lazy().filter().coreBuild()
        return list.joinToString(prefix = "[", postfix = "]") { c ->
            """{"id":${c.id_},"title":"${esc(c.title_)}","unread":${c.unread_},"pinned":${c.pinned_ == 1L},"muted":${c.muted_ == 1L},"archived":${c.archived_ == 1L}}"""
        }
    }

    fun updateConversationFlags(convId: Double, unread: Double, pinned: Double, muted: Double, archived: Double): Boolean {
        val targetId = convId.toLong()
        val c = Conversation.tms.with(Conversation()).lazy().filter().coreBuild().find { it.id_ == targetId } ?: return false
        c.unread_ = unread.toLong()
        c.pinned_ = pinned.toLong()
        c.muted_ = muted.toLong()
        c.archived_ = archived.toLong()
        c.isave()
        return true
    }

    fun sendMessage(convId: Double, authorId: Double, text: String, time: String, replyToId: Double, attachment: String): Double {
        val m = Message()
        m.conversationId_ = convId.toLong()
        m.authorId_ = authorId.toLong()
        m.text_ = text
        m.time_ = time
        m.replyToId_ = replyToId.toLong()
        m.attachment_ = attachment
        m.isave()
        return m.id_.toDouble()
    }

    fun getAllMessagesJson(): String {
        val list = Message.tms.with(Message()).lazy().filter().coreBuild()
        return list.joinToString(prefix = "[", postfix = "]") { m ->
            """{"id":${m.id_},"conversationId":${m.conversationId_},"authorId":${m.authorId_},"text":"${esc(m.text_)}","time":${m.time_},"replyToId":${m.replyToId_},"edited":${m.edited_ == 1L},"deleted":${m.deleted_ == 1L},"attachment":"${esc(m.attachment_)}","reactions":${m.reactionsJson_}}"""
        }
    }

    fun editMessage(messageId: Double, newText: String): Boolean {
        val targetId = messageId.toLong()
        val m = Message.tms.with(Message()).lazy().filter().coreBuild().find { it.id_ == targetId } ?: return false
        m.text_ = newText
        m.edited_ = 1L
        m.isave()
        return true
    }

    fun deleteMessage(messageId: Double): Boolean {
        val targetId = messageId.toLong()
        val m = Message.tms.with(Message()).lazy().filter().coreBuild().find { it.id_ == targetId } ?: return false
        m.deleted_ = 1L
        m.text_ = ""
        m.isave()
        return true
    }

    fun updateMessageReactions(messageId: Double, reactionsJson: String): Boolean {
        val targetId = messageId.toLong()
        val m = Message.tms.with(Message()).lazy().filter().coreBuild().find { it.id_ == targetId } ?: return false
        m.reactionsJson_ = reactionsJson
        m.isave()
        return true
    }

    // --- GROUPE 3 : PUBLICATIONS & COMMENTAIRES ---
    fun createPost(authorId: Double, caption: String, mediaUrl: String, mediaType: String, time: String): Double {
        val p = Post()
        p.authorId_ = authorId.toLong()
        p.caption_ = caption
        p.mediaUrl_ = mediaUrl
        p.mediaType_ = mediaType
        p.time_ = time
        p.isave()
        return p.id_.toDouble()
    }

    fun getAllPostsJson(): String {
        val list = Post.tms.with(Post()).lazy().filter().coreBuild().filter { it.deleted_ == 0L }
        return list.joinToString(prefix = "[", postfix = "]") { p ->
            """{"id":${p.id_},"authorId":${p.authorId_},"caption":"${esc(p.caption_)}","mediaUrl":"${esc(p.mediaUrl_)}","mediaType":"${esc(p.mediaType_)}","time":${p.time_},"edited":${p.edited_ == 1L},"likes":${p.likesJson_}}"""
        }
    }

    fun editPost(postId: Double, caption: String): Boolean {
        val targetId = postId.toLong()
        val p = Post.tms.with(Post()).lazy().filter().coreBuild().find { it.id_ == targetId && it.deleted_ == 0L } ?: return false
        p.caption_ = caption
        p.edited_ = 1L
        p.isave()
        return true
    }

    fun updatePostLikes(postId: Double, likesJson: String): Boolean {
        val targetId = postId.toLong()
        val p = Post.tms.with(Post()).lazy().filter().coreBuild().find { it.id_ == targetId && it.deleted_ == 0L } ?: return false
        p.likesJson_ = likesJson
        p.isave()
        return true
    }

    fun deletePost(postId: Double): Boolean {
        val targetId = postId.toLong()
        val p = Post.tms.with(Post()).lazy().filter().coreBuild().find { it.id_ == targetId } ?: return false
        p.deleted_ = 1L
        p.isave()
        return true
    }

    fun addComment(postId: Double, authorId: Double, text: String, time: String, parentId: Double): Double {
        val c = PostComment()
        c.postId_ = postId.toLong()
        c.authorId_ = authorId.toLong()
        c.text_ = text
        c.time_ = time
        c.parentId_ = parentId.toLong()
        c.isave()
        return c.id_.toDouble()
    }

    fun getAllCommentsJson(): String {
        val list = PostComment.tms.with(PostComment()).lazy().filter().coreBuild()
        return list.joinToString(prefix = "[", postfix = "]") { c ->
            """{"id":${c.id_},"postId":${c.postId_},"authorId":${c.authorId_},"text":"${esc(c.text_)}","time":${c.time_},"parentId":${c.parentId_},"edited":${c.edited_ == 1L},"deleted":${c.deleted_ == 1L},"likes":${c.likesJson_}}"""
        }
    }

    fun editComment(commentId: Double, text: String): Boolean {
        val targetId = commentId.toLong()
        val c = PostComment.tms.with(PostComment()).lazy().filter().coreBuild().find { it.id_ == targetId } ?: return false
        c.text_ = text
        c.edited_ = 1L
        c.isave()
        return true
    }

    fun deleteComment(commentId: Double): Boolean {
        val targetId = commentId.toLong()
        val c = PostComment.tms.with(PostComment()).lazy().filter().coreBuild().find { it.id_ == targetId } ?: return false
        c.deleted_ = 1L
        c.text_ = ""
        c.isave()
        return true
    }

    fun updateCommentLikes(commentId: Double, likesJson: String): Boolean {
        val targetId = commentId.toLong()
        val c = PostComment.tms.with(PostComment()).lazy().filter().coreBuild().find { it.id_ == targetId } ?: return false
        c.likesJson_ = likesJson
        c.isave()
        return true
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

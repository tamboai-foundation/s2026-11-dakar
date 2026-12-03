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
        s.replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "")

    private fun safeJson(raw: String, fallback: String): String {
        val trimmed = raw.trim()
        return if (trimmed.isEmpty()) fallback else trimmed
    }

    private fun activeUsers() =
        User.tms.with(User()).lazy().filter().coreBuild().filter { it.deleted_ == 0L }

    private fun allConversations() =
        Conversation.tms.with(Conversation()).lazy().filter().coreBuild()

    private fun allMessages() =
        Message.tms.with(Message()).lazy().filter().coreBuild()

    private fun activePosts() =
        Post.tms.with(Post()).lazy().filter().coreBuild().filter { it.deleted_ == 0L }

    private fun allComments() =
        PostComment.tms.with(PostComment()).lazy().filter().coreBuild()

    private fun formatPublicUserJson(u: User): String =
        """{"id":${u.id_},"name":"${esc(u.name_)}","identifier":"${esc(u.identifier_)}","bio":"${esc(u.bio_)}","joinedAt":"${esc(u.joinedAt_)}"}"""

    // --- GROUPE 1 : UTILISATEURS ---
    fun registerUser(name: String, identifier: String, password: String, joinedAt: String): String {
<<<<<<< HEAD
        val cleanId = identifier.trim()
        val cleanName = name.trim()
        if (cleanId.isEmpty() || password.isEmpty()) {
            return """{"error":"INVALID_CREDENTIALS"}"""
        }
        val exists = activeUsers().any { it.identifier_.equals(cleanId, ignoreCase = true) }
        if (exists) {
            return """{"error":"IDENTIFIER_ALREADY_EXISTS"}"""
        }

        val u = User()
        u.name_ = if (cleanName.isEmpty()) cleanId else cleanName
        u.identifier_ = cleanId
        u.password_ = password
        u.bio_ = ""
        u.joinedAt_ = if (joinedAt.isBlank()) "0" else joinedAt
        u.deleted_ = 0L
        u.isave()
        return formatPublicUserJson(u)
    }

    fun loginUser(identifier: String, password: String): String {
        val cleanId = identifier.trim()
        val user = activeUsers().find {
            it.identifier_.equals(cleanId, ignoreCase = true) && it.password_ == password
        } ?: return ""
        return formatPublicUserJson(user)
    }

    fun getUserByIdJson(userId: Double): String {
        val targetId = userId.toLong()
        val user = activeUsers().find { it.id_ == targetId } ?: return ""
        return formatPublicUserJson(user)
    }

    fun searchUsersJson(query: String): String {
        val q = query.trim().lowercase()
        val results = if (q.isEmpty()) {
            activeUsers()
        } else {
            activeUsers().filter {
                it.name_.lowercase().contains(q) || it.identifier_.lowercase().contains(q)
            }
        }
        return results.joinToString(prefix = "[", postfix = "]") { formatPublicUserJson(it) }
    }

    fun getAllUsersJson(): String {
        return activeUsers().joinToString(prefix = "[", postfix = "]") { formatPublicUserJson(it) }
    }

    fun updateUserProfile(userId: Double, name: String, bio: String): Boolean {
        val targetId = userId.toLong()
        val user = activeUsers().find { it.id_ == targetId } ?: return false
        if (name.isNotBlank()) user.name_ = name.trim()
        user.bio_ = bio
        user.isave()
        return true
=======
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
>>>>>>> origin/develop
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
<<<<<<< HEAD
        val c = Conversation()
        c.title_ = title.trim()
        c.isave()
        return c.id_.toDouble()
    }

    fun getAllConversationsJson(): String {
        return allConversations().joinToString(prefix = "[", postfix = "]") { c ->
            """{"id":${c.id_},"title":"${esc(c.title_)}","unread":${c.unread_},"pinned":${c.pinned_ == 1L},"muted":${c.muted_ == 1L},"archived":${c.archived_ == 1L}}"""
=======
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
>>>>>>> origin/develop
        }
        return json
    }

    fun updateConversationFlags(convId: Double, unread: Double, pinned: Double, muted: Double, archived: Double): Boolean {
<<<<<<< HEAD
        val targetId = convId.toLong()
        val c = allConversations().find { it.id_ == targetId } ?: return false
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
        m.time_ = if (time.isBlank()) "0" else time
        m.replyToId_ = replyToId.toLong()
        m.attachment_ = attachment
        m.isave()
        return m.id_.toDouble()
=======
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
>>>>>>> origin/develop
    }

    private fun formatMessageJson(m: Message): String {
        val reactions = safeJson(m.reactionsJson_, "{}")
        return """{"id":${m.id_},"conversationId":${m.conversationId_},"authorId":${m.authorId_},"text":"${esc(m.text_)}","time":"${esc(m.time_)}","replyToId":${m.replyToId_},"edited":${m.edited_ == 1L},"deleted":${m.deleted_ == 1L},"attachment":"${esc(m.attachment_)}","reactions":$reactions}"""
    }

    fun getAllMessagesJson(): String {
<<<<<<< HEAD
        return allMessages().joinToString(prefix = "[", postfix = "]") { formatMessageJson(it) }
    }

    fun getMessagesByConversationJson(convId: Double): String {
        val targetConvId = convId.toLong()
        return allMessages()
            .filter { it.conversationId_ == targetConvId }
            .joinToString(prefix = "[", postfix = "]") { formatMessageJson(it) }
    }

    fun editMessage(messageId: Double, newText: String): Boolean {
        val targetId = messageId.toLong()
        val m = allMessages().find { it.id_ == targetId } ?: return false
        m.text_ = newText
        m.edited_ = 1L
        m.isave()
        return true
    }

    fun deleteMessage(messageId: Double): Boolean {
        val targetId = messageId.toLong()
        val m = allMessages().find { it.id_ == targetId } ?: return false
        m.deleted_ = 1L
        m.text_ = ""
        m.isave()
        return true
    }

    fun updateMessageReactions(messageId: Double, reactionsJson: String): Boolean {
        val targetId = messageId.toLong()
        val m = allMessages().find { it.id_ == targetId } ?: return false
        m.reactionsJson_ = safeJson(reactionsJson, "{}")
        m.isave()
        return true
=======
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
>>>>>>> origin/develop
    }

    // --- GROUPE 3 : PUBLICATIONS & COMMENTAIRES ---
    fun createPost(authorId: Double, caption: String, mediaUrl: String, mediaType: String, time: String): Double {
<<<<<<< HEAD
        val p = Post()
        p.authorId_ = authorId.toLong()
        p.caption_ = caption
        p.mediaUrl_ = mediaUrl
        p.mediaType_ = if (mediaUrl.isBlank()) "" else mediaType
        p.time_ = if (time.isBlank()) "0" else time
        p.isave()
        return p.id_.toDouble()
=======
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
>>>>>>> origin/develop
    }

    private fun formatPostJson(p: Post): String {
        val likes = safeJson(p.likesJson_, "[]")
        return """{"id":${p.id_},"authorId":${p.authorId_},"caption":"${esc(p.caption_)}","mediaUrl":"${esc(p.mediaUrl_)}","mediaType":"${esc(p.mediaType_)}","time":"${esc(p.time_)}","edited":${p.edited_ == 1L},"likes":$likes}"""
    }

    fun getAllPostsJson(): String {
<<<<<<< HEAD
        return activePosts().joinToString(prefix = "[", postfix = "]") { formatPostJson(it) }
    }

    fun getPostsByAuthorJson(authorId: Double): String {
        val targetAuthorId = authorId.toLong()
        return activePosts()
            .filter { it.authorId_ == targetAuthorId }
            .joinToString(prefix = "[", postfix = "]") { formatPostJson(it) }
    }

    fun editPost(postId: Double, caption: String): Boolean {
        val targetId = postId.toLong()
        val p = activePosts().find { it.id_ == targetId } ?: return false
        p.caption_ = caption
        p.edited_ = 1L
        p.isave()
        return true
    }

    fun updatePostLikes(postId: Double, likesJson: String): Boolean {
        val targetId = postId.toLong()
        val p = activePosts().find { it.id_ == targetId } ?: return false
        p.likesJson_ = safeJson(likesJson, "[]")
        p.isave()
        return true
=======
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
>>>>>>> origin/develop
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
<<<<<<< HEAD
        val c = PostComment()
        c.postId_ = postId.toLong()
        c.authorId_ = authorId.toLong()
        c.text_ = text
        c.time_ = if (time.isBlank()) "0" else time
        c.parentId_ = parentId.toLong()
        c.isave()
        return c.id_.toDouble()
    }

    fun getAllCommentsJson(): String {
        return allComments().joinToString(prefix = "[", postfix = "]") { c ->
            val likes = safeJson(c.likesJson_, "[]")
            """{"id":${c.id_},"postId":${c.postId_},"authorId":${c.authorId_},"text":"${esc(c.text_)}","time":"${esc(c.time_)}","parentId":${c.parentId_},"edited":${c.edited_ == 1L},"deleted":${c.deleted_ == 1L},"likes":$likes}"""
=======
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
>>>>>>> origin/develop
        }
        return json
    }

    fun editComment(commentId: Double, text: String): Boolean {
<<<<<<< HEAD
        val targetId = commentId.toLong()
        val c = allComments().find { it.id_ == targetId } ?: return false
        c.text_ = text
        c.edited_ = 1L
        c.isave()
        return true
    }

    fun deleteComment(commentId: Double): Boolean {
        val targetId = commentId.toLong()
        val c = allComments().find { it.id_ == targetId } ?: return false
        c.deleted_ = 1L
        c.text_ = ""
        c.isave()
        return true
    }

    fun updateCommentLikes(commentId: Double, likesJson: String): Boolean {
        val targetId = commentId.toLong()
        val c = allComments().find { it.id_ == targetId } ?: return false
        c.likesJson_ = safeJson(likesJson, "[]")
        c.isave()
        return true
=======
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
>>>>>>> origin/develop
    }
}

@JsExport @JsName("ngomaInit")
fun ngomaInit(dbName: String): Boolean = try { NGomaCore.init(dbName) } catch (_: Throwable) { false }

@JsExport @JsName("ngomaRegisterUser")
fun ngomaRegisterUser(name: String, identifier: String, password: String, joinedAt: String): String =
    NGomaCore.registerUser(name, identifier, password, joinedAt)

@JsExport @JsName("ngomaLoginUser")
fun ngomaLoginUser(identifier: String, password: String): String =
    NGomaCore.loginUser(identifier, password)

@JsExport @JsName("ngomaGetUserById")
fun ngomaGetUserById(userId: Double): String =
    NGomaCore.getUserByIdJson(userId)

@JsExport @JsName("ngomaSearchUsers")
fun ngomaSearchUsers(query: String): String =
    NGomaCore.searchUsersJson(query)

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

@JsExport @JsName("ngomaGetMessagesByConversation")
fun ngomaGetMessagesByConversation(convId: Double): String =
    NGomaCore.getMessagesByConversationJson(convId)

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

@JsExport @JsName("ngomaGetPostsByAuthor")
fun ngomaGetPostsByAuthor(authorId: Double): String =
    NGomaCore.getPostsByAuthorJson(authorId)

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
@file:OptIn(ExperimentalJsExport::class)

package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.generated.registerAllTModels
import ai.tambo.foundation.ngoma.models.*
import ai.tambo.tmodeler.ms.ext.all
import ai.tambo.tmodeler.ms.ext.delete
import ai.tambo.tmodeler.ms.ext.save
import ai.tambo.tmodeler.scheduler.TGate
import ai.tambo.tmodeler.tmodelerInit
import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import kotlin.js.JsName

object NGomaCore {
    const val DB_VERSION = 3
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
            currentUserId = u._id_
            json = """{"id":${u._id_},"name":"${esc(u.name_)}","bio":"${esc(u.bio_)}","joinedAt":${u.joinedAt_}}"""
        }
        return json
    }

    fun registerUserAsync(
        name: String,
        identifier: String,
        password: String,
        joinedAt: String,
        complete: (result: String, error: String) -> Unit,
    ) {
        TGate.data {
            try {
                val user = User()
                user.name_ = name
                user.identifier_ = identifier
                user.password_ = password
                user.joinedAt_ = joinedAt
                User.tms.save(user)
                currentUserId = user._id_
                complete(
                    """{"id":${user._id_},"name":"${esc(user.name_)}","bio":"${esc(user.bio_)}","joinedAt":${user.joinedAt_}}""",
                    "",
                )
            } catch (error: Throwable) {
                complete("", error.message ?: "Échec de l'inscription dans TModeler")
            }
        }
    }

    fun loginUserAsync(
        identifier: String,
        password: String,
        complete: (result: String, error: String) -> Unit,
    ) {
        TGate.data {
            try {
                val normalizedIdentifier = identifier.trim()
                val user = User.tms.all().find {
                    it.deleted_ == 0L &&
                        it.identifier_.trim().equals(normalizedIdentifier, ignoreCase = true) &&
                        it.password_ == password
                }
                currentUserId = user?._id_ ?: 0L
                val json = if (user == null) "" else userJson(user)
                complete(json, "")
            } catch (error: Throwable) {
                complete("", error.message ?: "Échec de la connexion dans TModeler")
            }
        }
    }

    fun restoreSessionAsync(
        userId: Double,
        complete: (result: String, error: String) -> Unit,
    ) {
        TGate.data {
            try {
                val user = User.tms.all().find {
                    it._id_ == userId.toLong() && it.deleted_ == 0L
                }
                currentUserId = user?._id_ ?: 0L
                complete(if (user == null) "" else userJson(user), "")
            } catch (error: Throwable) {
                currentUserId = 0L
                complete("", error.message ?: "Impossible de restaurer la session")
            }
        }
    }

    fun getAllUsersJsonAsync(complete: (result: String, error: String) -> Unit) {
        TGate.data {
            try {
                val list = User.tms.all().filter { it.deleted_ == 0L }
                val json = list.joinToString(prefix = "[", postfix = "]") { u ->
                    """{"id":${u._id_},"name":"${esc(u.name_)}","bio":"${esc(u.bio_)}","joinedAt":${u.joinedAt_}}"""
                }
                complete(json, "")
            } catch (error: Throwable) {
                complete("", error.message ?: "Impossible de charger l'annuaire")
            }
        }
    }

    fun getAllUsersJson(): String {
        var json = "[]"
        TGate.data {
            val list = User.tms.all().filter { it.deleted_ == 0L }
            json = list.joinToString(prefix = "[", postfix = "]") { u ->
                """{"id":${u._id_},"name":"${esc(u.name_)}","bio":"${esc(u.bio_)}","joinedAt":${u.joinedAt_}}"""
            }
        }
        return json
    }

    fun userIdentifierExists(identifier: String): Boolean {
        var exists = false
        TGate.data {
            val normalizedIdentifier = identifier.trim()
            exists = User.tms.all().any {
                it.deleted_ == 0L && it.identifier_.trim() == normalizedIdentifier
            }
        }
        return exists
    }

    fun userIdentifierExistsAsync(
        identifier: String,
        complete: (exists: Boolean, error: String) -> Unit,
    ) {
        TGate.data {
            try {
                val normalizedIdentifier = identifier.trim()
                val exists = User.tms.all().any {
                    it.deleted_ == 0L && it.identifier_.trim().equals(normalizedIdentifier, ignoreCase = true)
                }
                complete(exists, "")
            } catch (error: Throwable) {
                complete(false, error.message ?: "Impossible de vérifier l'identifiant")
            }
        }
    }

    fun updateUserProfile(
        userId: Double,
        name: String,
        bio: String,
        complete: (updated: Boolean, error: String) -> Unit,
    ) {
        TGate.data {
            try {
                val targetId = userId.toLong()
                val user = User.tms.all().find { it._id_ == targetId && it.deleted_ == 0L }
                if (user != null) {
                    if (name.isNotEmpty()) user.name_ = name
                    user.bio_ = bio
                    User.tms.save(user)
                }
                complete(user != null, "")
            } catch (error: Throwable) {
                complete(false, error.message ?: "Impossible de modifier le profil")
            }
        }
    }

    fun deleteUser(userId: Double, complete: (deleted: Boolean, error: String) -> Unit) {
        TGate.data {
            try {
                val targetId = userId.toLong()
                val user = User.tms.all().find { it._id_ == targetId }
                if (user != null) {
                    user.deleted_ = 1L
                    User.tms.save(user)
                }
                complete(user != null, "")
            } catch (error: Throwable) {
                complete(false, error.message ?: "Impossible de supprimer le compte")
            }
        }
    }
        // --- TACHE 1.4 : SESSION & DECONNEXION ---
    private var currentUserId: Long = 0L

    private fun userJson(u: User): String =
        """{"id":${u._id_},"name":"${esc(u.name_)}","identifier":"${esc(u.identifier_)}","bio":"${esc(u.bio_)}","joinedAt":${u.joinedAt_}}"""

    fun loginUser(identifier: String, password: String): String {
        var json = ""
        TGate.data {
            val cleanId = identifier.trim()
            val user = User.tms.all().find {
                it.deleted_ == 0L &&
                    it.identifier_.equals(cleanId, ignoreCase = true) &&
                    it.password_ == password
            }
            if (user != null) {
                currentUserId = user._id_
                json = userJson(user)
            }
        }
        return json
    }

    fun restoreSession(userId: Double): String {
        var json = ""
        TGate.data {
            val targetId = userId.toLong()
            val user = User.tms.all().find { it._id_ == targetId && it.deleted_ == 0L }
            if (user != null) {
                currentUserId = user._id_
                json = userJson(user)
            } else {
                currentUserId = 0L
            }
        }
        return json
    }

    fun logout(): Boolean {
        currentUserId = 0L
        return true
    }

    // --- TACHE 1.5 : ANNUAIRE ---
    fun getUserByIdJson(userId: Double): String {
        var json = ""
        TGate.data {
            val targetId = userId.toLong()
            val user = User.tms.all().find { it._id_ == targetId && it.deleted_ == 0L }
            if (user != null) json = userJson(user)
        }
        return json
    }

    fun searchUsersJson(query: String): String {
        var json = "[]"
        TGate.data {
            val q = query.trim().lowercase()
            val list = User.tms.all().filter {
                it.deleted_ == 0L &&
                    (q.isEmpty() || it.name_.lowercase().contains(q) || it.identifier_.lowercase().contains(q))
            }
            json = list.joinToString(prefix = "[", postfix = "]") { userJson(it) }
        }
        return json
    }

    // --- GROUPE 2 : MESSAGERIE & PARTICIPANTS ---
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

    fun addConversationMember(convId: Double, userId: Double, role: String, joinedAt: String): Boolean {
        var ok = false
        TGate.data {
            val conv = Conversation.tms.all().find { it.id_ == convId.toLong() }
            val user = User.tms.all().find { it._id_ == userId.toLong() && it.deleted_ == 0L }
            if (conv != null && user != null) {
                val existing = ConversationMember.tms.all().find {
                    it.conversation.available() && it.user.available() &&
                        it.conversation_.id_ == conv.id_ && it.user_._id_ == user._id_
                }
                if (existing == null) {
                    val m = ConversationMember()
                    m.conversation_ = conv
                    m.user_ = user
                    m.role_ = role.ifEmpty { "member" }
                    m.joinedAt_ = joinedAt
                    ConversationMember.tms.save(m)
                }
                ok = true
            }
        }
        return ok
    }

    fun getConversationMembersJson(convId: Double): String {
        var json = "[]"
        TGate.data {
            val targetId = convId.toLong()
            val members = ConversationMember.tms.all().filter {
                it.conversation.available() && it.user.available() && it.conversation_.id_ == targetId
            }
            json = members.joinToString(prefix = "[", postfix = "]") { m ->
                """{"id":${m.id_},"conversationId":${m.conversation_.id_},"userId":${m.user_._id_},"role":"${esc(m.role_)}","joinedAt":${m.joinedAt_}}"""
            }
        }
        return json
    }

    fun getAllConversationsJson(): String {
        var json = "[]"
        TGate.data {
            val list = Conversation.tms.all()
            val allMembers = ConversationMember.tms.all()
            json = list.joinToString(prefix = "[", postfix = "]") { c ->
                val memberIds = allMembers
                    .filter { it.conversation.available() && it.user.available() && it.conversation_.id_ == c.id_ }
                    .joinToString(prefix = "[", postfix = "]") { it.user_._id_.toString() }
                """{"id":${c.id_},"title":"${esc(c.title_)}","unread":${c.unread_},"pinned":${c.pinned_ == 1L},"muted":${c.muted_ == 1L},"archived":${c.archived_ == 1L},"memberIds":$memberIds}"""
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
            val conv = Conversation.tms.all().find { it.id_ == convId.toLong() }
            val author = User.tms.all().find { it._id_ == authorId.toLong() }
            if (conv != null && author != null) {
                val m = Message()
                m.conversation_ = conv
                m.author_ = author
                if (replyToId > 0.0) {
                    val parentMsg = Message.tms.all().find { it.id_ == replyToId.toLong() }
                    if (parentMsg != null) {
                        m.replyTo_ = parentMsg
                    }
                }
                m.text_ = text
                m.time_ = time
                m.attachment_ = attachment
                Message.tms.save(m)
                id = m.id_.toDouble()
            }
        }
        return id
    }

    fun getAllMessagesJson(): String {
        var json = "[]"
        TGate.data {
            val list = Message.tms.all()
            val allReactions = MessageReaction.tms.all()
            json = list.joinToString(prefix = "[", postfix = "]") { m ->
                val cId = if (m.conversation.available()) m.conversation_.id_ else 0L
                val aId = if (m.author.available()) m.author_._id_ else 0L
                val rId = if (m.replyTo.available()) m.replyTo_.id_ else 0L
                val msgReactions = allReactions.filter {
                    it.message.available() && it.user.available() && it.message_.id_ == m.id_
                }
                val grouped = msgReactions.groupBy { it.emoji_ }
                val reactionsJson = grouped.entries.joinToString(prefix = "{", postfix = "}") { (emoji, items) ->
                    val userIds = items.joinToString(prefix = "[", postfix = "]") { it.user_._id_.toString() }
                    """"${esc(emoji)}":$userIds"""
                }
                """{"id":${m.id_},"conversationId":$cId,"authorId":$aId,"text":"${esc(m.text_)}","time":${m.time_},"replyToId":$rId,"edited":${m.edited_ == 1L},"deleted":${m.deleted_ == 1L},"attachment":"${esc(m.attachment_)}","reactions":$reactionsJson}"""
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

    fun toggleMessageReaction(messageId: Double, userId: Double, emoji: String): Boolean {
        var ok = false
        TGate.data {
            val msg = Message.tms.all().find { it.id_ == messageId.toLong() }
            val user = User.tms.all().find { it._id_ == userId.toLong() }
            if (msg != null && user != null && emoji.isNotEmpty()) {
                val existing = MessageReaction.tms.all().find {
                    it.message.available() && it.user.available() &&
                        it.message_.id_ == msg.id_ && it.user_._id_ == user._id_ && it.emoji_ == emoji
                }
                if (existing != null) {
                    MessageReaction.tms.delete(existing)
                } else {
                    val r = MessageReaction()
                    r.message_ = msg
                    r.user_ = user
                    r.emoji_ = emoji
                    MessageReaction.tms.save(r)
                }
                ok = true
            }
        }
        return ok
    }

    // --- GROUPE 3 : PUBLICATIONS, LIKES & COMMENTAIRES ---
    fun createPost(authorId: Double, caption: String, mediaUrl: String, mediaType: String, time: String): Double {
        var id = 0.0
        TGate.data {
            val author = User.tms.all().find { it._id_ == authorId.toLong() }
            if (author != null) {
                val p = Post()
                p.author_ = author
                p.caption_ = caption
                p.mediaUrl_ = mediaUrl
                p.mediaType_ = mediaType
                p.time_ = time
                Post.tms.save(p)
                id = p.id_.toDouble()
            }
        }
        return id
    }

    fun getAllPostsJson(): String {
        var json = "[]"
        TGate.data {
            val list = Post.tms.all().filter { it.deleted_ == 0L }
            val allLikes = PostLike.tms.all()
            json = list.joinToString(prefix = "[", postfix = "]") { p ->
                val aId = if (p.author.available()) p.author_._id_ else 0L
                val likesJson = allLikes
                    .filter { it.post.available() && it.user.available() && it.post_.id_ == p.id_ }
                    .joinToString(prefix = "[", postfix = "]") { it.user_._id_.toString() }
                """{"id":${p.id_},"authorId":$aId,"caption":"${esc(p.caption_)}","mediaUrl":"${esc(p.mediaUrl_)}","mediaType":"${esc(p.mediaType_)}","time":${p.time_},"edited":${p.edited_ == 1L},"likes":$likesJson}"""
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

    fun togglePostLike(postId: Double, userId: Double): Boolean {
        var ok = false
        TGate.data {
            val post = Post.tms.all().find { it.id_ == postId.toLong() && it.deleted_ == 0L }
            val user = User.tms.all().find { it._id_ == userId.toLong() }
            if (post != null && user != null) {
                val existing = PostLike.tms.all().find {
                    it.post.available() && it.user.available() &&
                        it.post_.id_ == post.id_ && it.user_._id_ == user._id_
                }
                if (existing != null) {
                    PostLike.tms.delete(existing)
                } else {
                    val like = PostLike()
                    like.post_ = post
                    like.user_ = user
                    PostLike.tms.save(like)
                }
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
            val post = Post.tms.all().find { it.id_ == postId.toLong() }
            val author = User.tms.all().find { it._id_ == authorId.toLong() }
            if (post != null && author != null) {
                val c = PostComment()
                c.post_ = post
                c.author_ = author
                if (parentId > 0.0) {
                    val parentComment = PostComment.tms.all().find { it.id_ == parentId.toLong() }
                    if (parentComment != null) {
                        c.parent_ = parentComment
                    }
                }
                c.text_ = text
                c.time_ = time
                PostComment.tms.save(c)
                id = c.id_.toDouble()
            }
        }
        return id
    }

    fun getAllCommentsJson(): String {
        var json = "[]"
        TGate.data {
            val list = PostComment.tms.all()
            val allLikes = CommentLike.tms.all()
            json = list.joinToString(prefix = "[", postfix = "]") { c ->
                val pId = if (c.post.available()) c.post_.id_ else 0L
                val aId = if (c.author.available()) c.author_._id_ else 0L
                val parId = if (c.parent.available()) c.parent_.id_ else 0L
                val likesJson = allLikes
                    .filter { it.comment.available() && it.user.available() && it.comment_.id_ == c.id_ }
                    .joinToString(prefix = "[", postfix = "]") { it.user_._id_.toString() }
                """{"id":${c.id_},"postId":$pId,"authorId":$aId,"text":"${esc(c.text_)}","time":${c.time_},"parentId":$parId,"edited":${c.edited_ == 1L},"deleted":${c.deleted_ == 1L},"likes":$likesJson}"""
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

    fun toggleCommentLike(commentId: Double, userId: Double): Boolean {
        var ok = false
        TGate.data {
            val comment = PostComment.tms.all().find { it.id_ == commentId.toLong() }
            val user = User.tms.all().find { it._id_ == userId.toLong() }
            if (comment != null && user != null) {
                val existing = CommentLike.tms.all().find {
                    it.comment.available() && it.user.available() &&
                        it.comment_.id_ == comment.id_ && it.user_._id_ == user._id_
                }
                if (existing != null) {
                    CommentLike.tms.delete(existing)
                } else {
                    val like = CommentLike()
                    like.comment_ = comment
                    like.user_ = user
                    CommentLike.tms.save(like)
                }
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

@JsExport @JsName("ngomaRegisterUserAsync")
fun ngomaRegisterUserAsync(
    name: String,
    identifier: String,
    password: String,
    joinedAt: String,
    complete: (result: String, error: String) -> Unit,
) = NGomaCore.registerUserAsync(name, identifier, password, joinedAt, complete)

@JsExport @JsName("ngomaLoginUserAsync")
fun ngomaLoginUserAsync(
    identifier: String,
    password: String,
    complete: (result: String, error: String) -> Unit,
) = NGomaCore.loginUserAsync(identifier, password, complete)

@JsExport @JsName("ngomaRestoreSessionAsync")
fun ngomaRestoreSessionAsync(
    userId: Double,
    complete: (result: String, error: String) -> Unit,
) = NGomaCore.restoreSessionAsync(userId, complete)

@JsExport @JsName("ngomaGetAllUsers")
fun ngomaGetAllUsers(): String = NGomaCore.getAllUsersJson()

@JsExport @JsName("ngomaGetAllUsersAsync")
fun ngomaGetAllUsersAsync(complete: (result: String, error: String) -> Unit) =
    NGomaCore.getAllUsersJsonAsync(complete)

@JsExport @JsName("ngomaUserIdentifierExists")
fun ngomaUserIdentifierExists(identifier: String): Boolean =
    NGomaCore.userIdentifierExists(identifier)

@JsExport @JsName("ngomaUserIdentifierExistsAsync")
fun ngomaUserIdentifierExistsAsync(
    identifier: String,
    complete: (exists: Boolean, error: String) -> Unit,
) = NGomaCore.userIdentifierExistsAsync(identifier, complete)

@JsExport @JsName("ngomaUpdateUserProfile")
fun ngomaUpdateUserProfile(
    userId: Double,
    name: String,
    bio: String,
    complete: (updated: Boolean, error: String) -> Unit,
) = NGomaCore.updateUserProfile(userId, name, bio, complete)

@JsExport @JsName("ngomaDeleteUser")
fun ngomaDeleteUser(userId: Double, complete: (deleted: Boolean, error: String) -> Unit) =
    NGomaCore.deleteUser(userId, complete)

@JsExport @JsName("ngomaCreateConversation")
fun ngomaCreateConversation(title: String): Double = NGomaCore.createConversation(title)

@JsExport @JsName("ngomaAddConversationMember")
fun ngomaAddConversationMember(convId: Double, userId: Double, role: String, joinedAt: String): Boolean =
    NGomaCore.addConversationMember(convId, userId, role, joinedAt)

@JsExport @JsName("ngomaGetConversationMembers")
fun ngomaGetConversationMembers(convId: Double): String =
    NGomaCore.getConversationMembersJson(convId)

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

@JsExport @JsName("ngomaToggleMessageReaction")
fun ngomaToggleMessageReaction(messageId: Double, userId: Double, emoji: String): Boolean =
    NGomaCore.toggleMessageReaction(messageId, userId, emoji)

@JsExport @JsName("ngomaCreatePost")
fun ngomaCreatePost(authorId: Double, caption: String, mediaUrl: String, mediaType: String, time: String): Double =
    NGomaCore.createPost(authorId, caption, mediaUrl, mediaType, time)

@JsExport @JsName("ngomaGetAllPosts")
fun ngomaGetAllPosts(): String = NGomaCore.getAllPostsJson()

@JsExport @JsName("ngomaEditPost")
fun ngomaEditPost(postId: Double, caption: String): Boolean = NGomaCore.editPost(postId, caption)

@JsExport @JsName("ngomaTogglePostLike")
fun ngomaTogglePostLike(postId: Double, userId: Double): Boolean = NGomaCore.togglePostLike(postId, userId)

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

@JsExport @JsName("ngomaToggleCommentLike")
fun ngomaToggleCommentLike(commentId: Double, userId: Double): Boolean = NGomaCore.toggleCommentLike(commentId, userId)

@JsExport @JsName("ngomaLoginUser")
fun ngomaLoginUser(identifier: String, password: String): String = NGomaCore.loginUser(identifier, password)

@JsExport @JsName("ngomaRestoreSession")
fun ngomaRestoreSession(userId: Double): String = NGomaCore.restoreSession(userId)

@JsExport @JsName("ngomaLogout")
fun ngomaLogout(): Boolean = NGomaCore.logout()

@JsExport @JsName("ngomaGetUserById")
fun ngomaGetUserById(userId: Double): String = NGomaCore.getUserByIdJson(userId)

@JsExport @JsName("ngomaSearchUsers")
fun ngomaSearchUsers(query: String): String = NGomaCore.searchUsersJson(query)
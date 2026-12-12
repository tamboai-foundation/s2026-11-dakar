@file:OptIn(ExperimentalJsExport::class)

package ai.tambo.foundation.ngoma

import ai.tambo.foundation.ngoma.generated.registerAllTModels
import ai.tambo.foundation.ngoma.models.*
import ai.tambo.tmodeler.ms.ext.*
import ai.tambo.tmodeler.tmodelerInit
import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import kotlin.js.JsName

object NGomaCore {
    const val DB_VERSION = 2
    private var ready = false
    private var currentUserId: Long = 0L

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

    private fun activeUsers() =
        User.tms.with(User()).lazy().filter().coreBuild().filter { it.deleted_ == 0L }

    private fun formatPublicUserJson(u: User): String =
        """{"id":${u.id_},"name":"${esc(u.name_)}","identifier":"${esc(u.identifier_)}","bio":"${esc(u.bio_)}","joinedAt":"${esc(u.joinedAt_)}"}"""

    private fun isOwner(targetId: Long): Boolean =
        currentUserId != 0L && currentUserId == targetId

    // ---- Tache 1.4 : Session & Deconnexion --------------------------

    fun loginUser(identifier: String, password: String): String {
        val cleanId = identifier.trim()
        val user = activeUsers().find {
            it.identifier_.equals(cleanId, ignoreCase = true) && it.password_ == password
        } ?: return ""
        currentUserId = user.id_
        return formatPublicUserJson(user)
    }

    fun restoreSession(userId: Double): String {
        val targetId = userId.toLong()
        val user = activeUsers().find { it.id_ == targetId }
        if (user == null) {
            currentUserId = 0L
            return ""
        }
        currentUserId = user.id_
        return formatPublicUserJson(user)
    }

    fun logout(): Boolean {
        currentUserId = 0L
        return true
    }

    // ---- Tache 1.5 : Annuaire (users, user) -------------------------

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

    // ---- Tache 1.6 : Profil (updateProfile) -------------------------

    fun updateUserProfile(userId: Double, name: String, bio: String): Boolean {
        val targetId = userId.toLong()
        if (!isOwner(targetId)) return false
        val user = activeUsers().find { it.id_ == targetId } ?: return false
        if (name.isNotBlank()) user.name_ = name.trim()
        user.bio_ = bio
        user.isave()
        return true
    }

    fun deleteUser(userId: Double): Boolean {
        val targetId = userId.toLong()
        if (!isOwner(targetId)) return false
        val user = activeUsers().find { it.id_ == targetId } ?: return false
        user.deleted_ = 1L
        user.isave()
        currentUserId = 0L
        return true
    }
}

@JsExport @JsName("ngomaInit")
fun ngomaInit(dbName: String): Boolean = try { NGomaCore.init(dbName) } catch (_: Throwable) { false }

// 1.4 Session & Deconnexion
@JsExport @JsName("ngomaLoginUser")
fun ngomaLoginUser(identifier: String, password: String): String = NGomaCore.loginUser(identifier, password)

@JsExport @JsName("ngomaRestoreSession")
fun ngomaRestoreSession(userId: Double): String = NGomaCore.restoreSession(userId)

@JsExport @JsName("ngomaLogout")
fun ngomaLogout(): Boolean = NGomaCore.logout()

// 1.5 Annuaire
@JsExport @JsName("ngomaGetAllUsers")
fun ngomaGetAllUsers(): String = NGomaCore.getAllUsersJson()

@JsExport @JsName("ngomaGetUserById")
fun ngomaGetUserById(userId: Double): String = NGomaCore.getUserByIdJson(userId)

@JsExport @JsName("ngomaSearchUsers")
fun ngomaSearchUsers(query: String): String = NGomaCore.searchUsersJson(query)

// 1.6 Profil
@JsExport @JsName("ngomaUpdateUserProfile")
fun ngomaUpdateUserProfile(userId: Double, name: String, bio: String): Boolean =
    NGomaCore.updateUserProfile(userId, name, bio)

@JsExport @JsName("ngomaDeleteUser")
fun ngomaDeleteUser(userId: Double): Boolean = NGomaCore.deleteUser(userId)
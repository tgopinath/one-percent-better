package com.onepercent.app.data.social

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.onepercent.app.data.core.FirebaseStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class PublicProfile(
    val uid: String,
    val name: String,
    val friendCode: String,
    val level: String?,
    val streak: Int?,
    val weeklyXp: Int?,
    val totalXp: Int?,
    val achievements: List<String>,
)

data class Friendship(val id: String, val otherUid: String, val incoming: Boolean, val status: String)

data class Group(val id: String, val name: String, val inviteCode: String, val members: List<String>, val createdBy: String)

data class LeaderboardRow(val uid: String, val name: String, val weeklyXp: Int, val isMe: Boolean)

/**
 * Optional social layer. Reads come straight from Firestore (protected by rules that only
 * expose what each person chose to share); every write goes through a Cloud Function that
 * validates it. Private journal entries are never part of any shared document.
 */
@Singleton
class SocialRepository @Inject constructor(private val firebase: FirebaseStatus) {

    val myUid: String? get() = if (firebase.isConfigured) FirebaseAuth.getInstance().currentUser?.uid else null
    val available: Boolean get() = myUid != null

    private val fs get() = FirebaseFirestore.getInstance()
    private val fn get() = FirebaseFunctions.getInstance()

    private suspend fun call(name: String, data: Map<String, Any?> = emptyMap()): Map<*, *>? =
        fn.getHttpsCallable(name).call(data).await().getData() as? Map<*, *>

    fun friendships(): Flow<List<Friendship>> {
        val uid = myUid ?: return flowOf(emptyList())
        return callbackFlow {
            val reg = fs.collection("friendships").whereArrayContains("participants", uid).addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                trySend(snap?.documents.orEmpty().mapNotNull { d ->
                    val sender = d.getString("senderId") ?: return@mapNotNull null
                    val receiver = d.getString("receiverId") ?: return@mapNotNull null
                    Friendship(d.id, if (sender == uid) receiver else sender, incoming = receiver == uid, status = d.getString("status") ?: "pending")
                })
            }
            awaitClose { reg.remove() }
        }
    }

    fun groups(): Flow<List<Group>> {
        val uid = myUid ?: return flowOf(emptyList())
        return callbackFlow {
            val reg = fs.collection("groups").whereArrayContains("members", uid).addSnapshotListener { snap, err ->
                if (err != null) { close(err); return@addSnapshotListener }
                trySend(snap?.documents.orEmpty().map { d ->
                    @Suppress("UNCHECKED_CAST")
                    Group(d.id, d.getString("name").orEmpty(), d.getString("inviteCode").orEmpty(), (d.get("members") as? List<String>).orEmpty(), d.getString("createdBy").orEmpty())
                })
            }
            awaitClose { reg.remove() }
        }
    }

    suspend fun profile(uid: String): PublicProfile? {
        val d = fs.collection("public_profiles").document(uid).get().await()
        if (!d.exists()) return null
        @Suppress("UNCHECKED_CAST")
        return PublicProfile(
            uid = uid,
            name = d.getString("name").orEmpty(),
            friendCode = d.getString("friendCode").orEmpty(),
            level = d.getString("level"),
            streak = d.getLong("streak")?.toInt(),
            weeklyXp = d.getLong("weeklyXp")?.toInt(),
            totalXp = d.getLong("totalXp")?.toInt(),
            achievements = (d.get("achievements") as? List<String>).orEmpty(),
        )
    }

    suspend fun myFriendCode(): String = call("ensureFriendCode")?.get("friendCode") as? String ?: ""

    suspend fun sendRequest(code: String) { call("sendFriendRequest", mapOf("friendCode" to code.trim().uppercase())) }
    suspend fun respond(friendshipId: String, accept: Boolean) { call("respondFriendRequest", mapOf("friendshipId" to friendshipId, "accept" to accept)) }
    suspend fun removeFriend(friendshipId: String) { call("removeFriend", mapOf("friendshipId" to friendshipId)) }
    suspend fun block(uid: String) { call("blockUser", mapOf("targetUid" to uid)) }
    suspend fun report(uid: String, reason: String) { call("reportUser", mapOf("targetUid" to uid, "reason" to reason)) }
    suspend fun createGroup(name: String): String = call("createGroup", mapOf("name" to name.trim()))?.get("groupId") as? String ?: ""
    suspend fun joinGroup(code: String) { call("joinGroup", mapOf("inviteCode" to code.trim().uppercase())) }
    suspend fun leaveGroup(groupId: String) { call("leaveGroup", mapOf("groupId" to groupId)) }

    /** Weekly XP among friends (or one group). Only people who share XP appear. */
    suspend fun leaderboard(groupId: String?): List<LeaderboardRow> {
        val me = myUid ?: return emptyList()
        val rows = call("getLeaderboard", mapOf("groupId" to groupId))?.get("rows") as? List<*> ?: return emptyList()
        return rows.mapNotNull { r ->
            val m = r as? Map<*, *> ?: return@mapNotNull null
            val uid = m["uid"] as? String ?: return@mapNotNull null
            LeaderboardRow(uid, m["name"] as? String ?: "", (m["weeklyXp"] as? Number)?.toInt() ?: 0, uid == me)
        }
    }
}

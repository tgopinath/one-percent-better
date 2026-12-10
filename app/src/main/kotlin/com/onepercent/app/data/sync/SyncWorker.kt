package com.onepercent.app.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.onepercent.app.data.core.FirebaseStatus
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.GrowthEngine
import com.onepercent.domain.logic.SyncMerge
import com.onepercent.domain.model.Entitlement
import com.onepercent.domain.model.Plan
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.tasks.await
import java.time.Instant

/**
 * Two-way sync between Room and Firestore.
 *  1. Push every dirty row. Document ids are deterministic, so a push interrupted by an app
 *     restart is simply repeated — never duplicated.
 *  2. Pull documents changed since the last pull and merge last-write-wins.
 *  3. Rebuild derived data (XP ledger, achievements) from the merged records.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val db: AppDatabase,
    private val firebase: FirebaseStatus,
    private val settings: SettingsStore,
    private val growth: GrowthEngine,
    private val time: TimeProvider,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!firebase.isConfigured) return Result.success()
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.success()
        val fs = FirebaseFirestore.getInstance()
        return try {
            push(fs, uid)
            val shieldsChanged = syncShields(fs, uid)
            val pulled = pull(fs, uid)
            pullEntitlement(fs, uid)
            if (pulled || shieldsChanged) growth.rebuildFromRecords()
            Result.success()
        } catch (t: Throwable) {
            if (runAttemptCount < 5) Result.retry() else Result.failure()
        }
    }

    private suspend fun push(fs: FirebaseFirestore, uid: String) {
        db.users().get()?.takeIf { it.dirty && it.uid == uid }?.let { u ->
            val p = settings.current().privacy
            fs.collection("users").document(uid).set(
                mapOf(
                    "userId" to uid, "name" to u.name, "email" to u.email, "createdAt" to u.createdAt,
                    "timezone" to time.zone().id, "updatedAt" to u.updatedAt,
                    "preferences" to mapOf("commitment" to settings.current().commitment),
                    // What the user chose to share. Cloud Functions build public_profiles from this.
                    "sharing" to mapOf("profileVisible" to p.profileVisible, "streak" to p.shareStreak, "xp" to p.shareXp, "achievements" to p.shareAchievements),
                ),
                SetOptions.merge(),
            ).await()
            db.users().upsert(u.copy(dirty = false))
        }
        db.habits().dirty().forEach { e ->
            fs.collection("habits").document(e.id).set(RemoteMapping.habit(e.copy(userId = uid))).await()
            db.habits().markClean(e.id, e.updatedAt)
        }
        db.completions().dirty().forEach { e ->
            fs.collection("habit_completions").document(RemoteMapping.completionDocId(uid, e)).set(RemoteMapping.completion(e.copy(userId = uid))).await()
            db.completions().markClean(e.id, e.updatedAt)
        }
        db.journal().dirty().forEach { e ->
            fs.collection("journal_entries").document(e.id).set(RemoteMapping.journal(e.copy(userId = uid))).await()
            db.journal().markClean(e.id, e.updatedAt)
        }
        db.challenges().dirty().forEach { e ->
            fs.collection("user_challenges").document("${uid}_${e.id}").set(RemoteMapping.userChallenge(uid, e)).await()
            db.challenges().markClean(e.id, e.updatedAt)
        }
    }

    /**
     * Merges streak shields with the copy in the user document (last write wins per shield),
     * then writes the merged list back if it differs. @return true when local shields changed.
     */
    private suspend fun syncShields(fs: FirebaseFirestore, uid: String): Boolean {
        val ref = fs.collection("users").document(uid)
        val snap = ref.get().await()
        if (!snap.exists()) return false
        val remote = RemoteMapping.shields(snap.get("preferences.shields"))
        val local = db.shields().getAllWithDeleted().associateBy { it.id }
        var changed = false
        for (r in remote) {
            val l = local[r.id]
            if (l == null || r.updatedAt > l.updatedAt) { db.shields().upsert(r); changed = true }
        }
        // Old tombstones (removed future shields) don't need to travel forever.
        val cutoff = time.now().toEpochMilli() - 90L * 24 * 60 * 60 * 1000
        val merged = db.shields().getAllWithDeleted().filter { !it.deleted || it.updatedAt > cutoff }.sortedBy { it.id }
        val remoteVersion = remote.associate { it.id to it.updatedAt }
        if (merged.associate { it.id to it.updatedAt } != remoteVersion) {
            ref.set(mapOf("preferences" to mapOf("shields" to merged.map(RemoteMapping::shield))), SetOptions.merge()).await()
        }
        db.shields().markAllClean()
        return changed
    }

    /** @return true when anything changed locally. */
    private suspend fun pull(fs: FirebaseFirestore, uid: String): Boolean {
        var changed = false
        suspend fun <T> pullCollection(
            name: String,
            parse: (Map<String, Any?>) -> T,
            id: (T) -> String,
            updatedAt: (T) -> Long,
            local: suspend (String) -> Pair<Long, Boolean>?,
            save: suspend (T) -> Unit,
        ) {
            val since = settings.lastPull(name)
            val snap = fs.collection(name).whereEqualTo("userId", uid).whereGreaterThan("updatedAt", since).get().await()
            var newest = since
            for (doc in snap.documents) {
                val remote = parse(doc.data ?: continue)
                val loc = local(id(remote))
                val action = SyncMerge.decide(
                    loc?.let { SyncMerge.Versioned(Unit, it.first) },
                    SyncMerge.Versioned(Unit, updatedAt(remote)),
                    localDirty = loc?.second ?: false,
                )
                if (action == SyncMerge.Action.TAKE_REMOTE) { save(remote); changed = true }
                newest = maxOf(newest, updatedAt(remote))
            }
            settings.setLastPull(name, newest)
        }

        pullCollection("habits", RemoteMapping::habit, { it.id }, { it.updatedAt },
            { db.habits().get(it)?.let { e -> e.updatedAt to e.dirty } }, { db.habits().upsert(it) })
        pullCollection("habit_completions", RemoteMapping::completion, { it.id }, { it.updatedAt },
            { db.completions().get(it)?.let { e -> e.updatedAt to e.dirty } }, { db.completions().upsert(it) })
        pullCollection("journal_entries", RemoteMapping::journal, { it.id }, { it.updatedAt },
            { id -> db.journal().getAll().firstOrNull { it.id == id }?.let { e -> e.updatedAt to e.dirty } }, { db.journal().upsert(it) })
        pullCollection("user_challenges", RemoteMapping::userChallenge, { it.id }, { it.updatedAt },
            { id -> db.challenges().getAll().firstOrNull { it.id == id }?.let { e -> e.updatedAt to e.dirty } }, { db.challenges().upsert(it) })
        return changed
    }

    /** Subscription status written by the verifyPurchase Cloud Function. */
    private suspend fun pullEntitlement(fs: FirebaseFirestore, uid: String) {
        val doc = fs.collection("entitlements").document(uid).get().await()
        if (!doc.exists()) return
        val plan = runCatching { Plan.valueOf(doc.getString("plan") ?: "FREE") }.getOrDefault(Plan.FREE)
        val expires = doc.getLong("expiresAt")?.let(Instant::ofEpochMilli)
        settings.setEntitlement(Entitlement(plan, expires, serverVerified = true))
    }
}

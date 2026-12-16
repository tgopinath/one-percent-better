package com.onepercent.app.data.repo

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.onepercent.app.data.core.FirebaseStatus
import com.onepercent.app.data.core.TimeProvider
import com.onepercent.app.data.local.AppDatabase
import com.onepercent.app.data.local.UserEntity
import com.onepercent.app.data.media.JournalMediaRepository
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.sync.SyncScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class AuthUser(
    val uid: String,
    val name: String,
    val email: String,
    val photoPath: String?,
    val createdAt: Long,
    /** True for an on-device profile (no cloud account). */
    val isLocalOnly: Boolean,
)

/**
 * Accounts. Uses Firebase Authentication when the build has a Firebase project; otherwise it
 * offers an on-device profile so every tracking feature still works. The local `users` row
 * mirrors whoever is signed in.
 */
@Singleton
class AuthRepository @Inject constructor(
    private val db: AppDatabase,
    private val firebase: FirebaseStatus,
    private val settings: SettingsStore,
    private val time: TimeProvider,
    private val sync: SyncScheduler,
    private val media: JournalMediaRepository,
) {
    private val auth: FirebaseAuth? get() = if (firebase.isConfigured) FirebaseAuth.getInstance() else null

    val cloudAvailable: Boolean get() = firebase.isConfigured
    val googleClientId: String? get() = if (firebase.isConfigured) firebase.googleWebClientId else null

    val user: Flow<AuthUser?> = db.users().observe().map { it?.toAuthUser() }

    suspend fun current(): AuthUser? = db.users().get()?.toAuthUser()

    suspend fun register(name: String, email: String, password: String): Result<AuthUser> = runCatching {
        val a = auth ?: error("Cloud accounts aren't set up in this build.")
        val result = a.createUserWithEmailAndPassword(email.trim(), password).await()
        val fb = result.user ?: error("Couldn't create the account.")
        fb.updateProfile(userProfileChangeRequest { displayName = name.trim() }).await()
        adopt(fb.uid, name.trim(), fb.email ?: email.trim())
    }

    suspend fun signIn(email: String, password: String): Result<AuthUser> = runCatching {
        val a = auth ?: error("Cloud accounts aren't set up in this build.")
        val fb = a.signInWithEmailAndPassword(email.trim(), password).await().user ?: error("Couldn't sign in.")
        adopt(fb.uid, fb.displayName.orEmpty().ifBlank { email.substringBefore("@") }, fb.email ?: email)
    }

    suspend fun signInWithGoogle(idToken: String): Result<AuthUser> = runCatching {
        val a = auth ?: error("Cloud accounts aren't set up in this build.")
        val fb = a.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user ?: error("Couldn't sign in with Google.")
        adopt(fb.uid, fb.displayName.orEmpty().ifBlank { "Friend" }, fb.email.orEmpty())
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        val a = auth ?: error("Password reset needs a cloud account, which isn't set up in this build.")
        a.sendPasswordResetEmail(email.trim()).await()
        Unit
    }

    /** Creates an on-device profile. Data stays on this phone (and in Android backup). */
    suspend fun createLocalProfile(name: String, email: String): AuthUser = withContext(Dispatchers.IO) {
        val now = time.now().toEpochMilli()
        val entity = UserEntity("local-${UUID.randomUUID()}", name.trim(), email.trim(), null, now, time.zone().id, isLocalOnly = true, updatedAt = now)
        db.users().upsert(entity)
        entity.toAuthUser()
    }

    suspend fun updateProfile(name: String, photoPath: String?) = withContext(Dispatchers.IO) {
        val u = db.users().get() ?: return@withContext
        db.users().upsert(u.copy(name = name.trim(), photoPath = photoPath, updatedAt = time.now().toEpochMilli(), dirty = true))
        auth?.currentUser?.updateProfile(userProfileChangeRequest { displayName = name.trim() })?.await()
        sync.requestSync()
    }

    /** Signs out of the cloud account. Local copies are removed; they live on in the cloud. */
    suspend fun signOut() = withContext(Dispatchers.IO) {
        auth?.signOut()
        wipeLocal()
    }

    /** Deletes the account and everything on this device. Cloud data is removed by a Cloud Function. */
    suspend fun deleteAccount(): Result<Unit> = runCatching {
        auth?.currentUser?.delete()?.await()
        wipeLocal()
    }

    private suspend fun wipeLocal() = withContext(Dispatchers.IO) {
        sync.cancelAll()
        db.clearAllTables()
        settings.clearAll()
        media.wipeFiles()
    }

    /** Makes the signed-in cloud user the owner of this device's data, then syncs both ways. */
    private suspend fun adopt(uid: String, name: String, email: String): AuthUser = withContext(Dispatchers.IO) {
        val now = time.now().toEpochMilli()
        val existing = db.users().get()
        if (existing != null && existing.uid != uid) {
            if (existing.isLocalOnly) {
                // Keep the habits created before signing up.
                db.habits().claim(uid); db.completions().claim(uid); db.journal().claim(uid)
            } else {
                db.clearAllTables()
                media.wipeFiles()
            }
        }
        val entity = UserEntity(uid, name, email, existing?.photoPath, existing?.createdAt ?: now, time.zone().id, isLocalOnly = false, updatedAt = now)
        db.users().upsert(entity)
        sync.requestSync()
        entity.toAuthUser()
    }

    private fun UserEntity.toAuthUser() = AuthUser(uid, name, email, photoPath, createdAt, isLocalOnly)
}

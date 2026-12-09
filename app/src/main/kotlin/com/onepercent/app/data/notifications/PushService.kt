package com.onepercent.app.data.notifications

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.onepercent.app.data.prefs.SettingsStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Friend requests and group activity arrive by FCM (sent by Cloud Functions). */
@AndroidEntryPoint
class PushService : FirebaseMessagingService() {
    @Inject lateinit var settings: SettingsStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(message: RemoteMessage) {
        scope.launch {
            val p = settings.current().notifications
            if (!p.enabled || !p.social || p.isQuiet(java.time.LocalTime.now())) return@launch
            val title = message.notification?.title ?: message.data["title"] ?: return@launch
            val body = message.notification?.body ?: message.data["body"].orEmpty()
            NotificationHelper.show(applicationContext, message.messageId.hashCode(), NotificationHelper.CH_SOCIAL, title, body, message.data["target"] ?: "friends")
        }
    }

    override fun onNewToken(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("users").document(uid)
            .set(mapOf("fcmTokens" to FieldValue.arrayUnion(token)), SetOptions.merge())
    }
}

package com.onepercent.app.data.notifications

import com.baniantree.lang.tr
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.onepercent.app.MainActivity
import com.onepercent.app.R

object NotificationHelper {
    const val CH_REMINDERS = "reminders"
    const val CH_NUDGES = "nudges"
    const val CH_STREAKS = "streaks"
    const val CH_SOCIAL = "social"
    const val EXTRA_TARGET = "target"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        listOf(
            NotificationChannel(CH_REMINDERS, tr("Habit reminders"), NotificationManager.IMPORTANCE_DEFAULT).apply { description = tr("Reminders at the time you set for each habit") },
            NotificationChannel(CH_NUDGES, tr("Daily nudges"), NotificationManager.IMPORTANCE_LOW).apply { description = tr("Morning, afternoon and evening check-ins") },
            NotificationChannel(CH_STREAKS, tr("Streaks & achievements"), NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CH_SOCIAL, tr("Friends & groups"), NotificationManager.IMPORTANCE_DEFAULT),
        ).forEach(nm::createNotificationChannel)
    }

    fun canPost(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun show(context: Context, id: Int, channel: String, title: String, text: String, target: String? = null) {
        if (!canPost(context)) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            target?.let { putExtra(EXTRA_TARGET, it) }
        }
        val pi = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF6C63FF.toInt())
            .setContentTitle(tr(title))
            .setContentText(tr(text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(tr(text)))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify(id, n) } catch (_: SecurityException) { }
    }
}

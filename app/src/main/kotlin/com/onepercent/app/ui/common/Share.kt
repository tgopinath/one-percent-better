package com.onepercent.app.ui.common

import com.baniantree.lang.tr
import android.content.Context
import android.content.Intent
import com.onepercent.app.BuildConfig

/** Invite text with a Play Store link carrying the friend code as referrer, plus the app link. */
fun inviteIntent(context: Context, friendCode: String?): Intent {
    val pkg = context.packageName.removeSuffix(".debug")
    val referrer = friendCode?.let { "&referrer=utm_source%3Dinvite%26utm_content%3D$it" }.orEmpty()
    val code = friendCode?.let { "\nMy friend code: $it (or open onepercentbetter://invite/$it)" }.orEmpty()
    val text = "I'm using 1% Better to build small daily habits. Join me!\nhttps://play.google.com/store/apps/details?id=$pkg$referrer$code"
    return Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, tr(text)) }, tr("Invite friends"))
}

fun supportEmailIntent(subject: String): Intent? {
    if (BuildConfig.SUPPORT_EMAIL.isBlank()) return null
    return Intent(Intent.ACTION_SENDTO).apply {
        data = android.net.Uri.parse("mailto:${BuildConfig.SUPPORT_EMAIL}")
        putExtra(Intent.EXTRA_SUBJECT, tr(subject))
    }
}

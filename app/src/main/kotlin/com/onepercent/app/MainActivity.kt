package com.onepercent.app

import com.baniantree.lang.KeepLayout
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.data.notifications.NotificationHelper
import com.onepercent.app.ui.app.AppViewModel
import com.onepercent.app.ui.app.CelebrationDialog
import com.onepercent.app.ui.navigation.AppNavHost
import com.onepercent.designsystem.theme.Accent
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.ThemeMode
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val app: AppViewModel by viewModels()
    private val pendingTarget = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { app.settings.value == null }
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            val settings by app.settings.collectAsStateWithLifecycle()
            val premium by app.isPremium.collectAsStateWithLifecycle()
            val celebration by app.celebration.collectAsStateWithLifecycle()
            val target by pendingTarget
            val scope = rememberCoroutineScope()
            val s = settings
            // Premium accents fall back to Violet if the subscription lapses.
            val accent = s?.accent?.takeIf { !it.premium || premium } ?: Accent.VIOLET
            OnePercentTheme(mode = s?.themeMode ?: ThemeMode.SYSTEM, accent = accent) {
                KeepLayout {
                AppNavHost(app, target) { pendingTarget.value = null }
                celebration?.let { c ->
                    CelebrationDialog(c, onShare = { card -> scope.launch { startActivity(app.shareIntent(card)) } }, onDismiss = app::dismissCelebration)
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        intent.getStringExtra(NotificationHelper.EXTRA_TARGET)?.let { pendingTarget.value = it }
        val data = intent.data
        if (data?.scheme == "onepercentbetter" && data.host == "invite") {
            data.lastPathSegment?.takeIf { it.isNotBlank() }?.let { code ->
                app.setInvite(code.uppercase())
                pendingTarget.value = "friends"
            }
        }
    }
}

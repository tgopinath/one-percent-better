package com.onepercent.app.ui.screens.entry

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import com.onepercent.app.ui.app.Session
import com.onepercent.designsystem.component.LogoMark
import com.onepercent.designsystem.component.ProgressBar
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

@Composable
fun SplashScreen(session: StateFlow<Session>, onDone: (Session) -> Unit) {
    val intro = remember { Animatable(0f) }
    val bar = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        intro.animateTo(1f, tween(500))
        bar.animateTo(1f, tween(700))
        onDone(session.first { it != Session.LOADING })
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.md), modifier = Modifier.alpha(intro.value)) {
            LogoMark(size = 96.dp, modifier = Modifier.scale(0.85f + 0.15f * intro.value))
            Text("1% Better", style = MaterialTheme.typography.headlineLarge)
            Text("Become 1% better every day.", style = MaterialTheme.typography.bodyLarge, color = OnePercentTheme.colors.textSecondary)
            ProgressBar(bar.value, Modifier.width(140.dp).padding(top = Spacing.md), height = 6.dp)
        }
    }
}

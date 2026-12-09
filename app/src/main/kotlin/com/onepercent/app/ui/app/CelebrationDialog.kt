package com.onepercent.app.ui.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.onepercent.app.data.export.ShareCard
import com.onepercent.app.data.repo.Celebration
import com.onepercent.app.ui.common.achievementIcon
import com.onepercent.app.ui.common.tierColor
import com.onepercent.designsystem.component.ConfettiBurst
import com.onepercent.designsystem.component.LinkButton
import com.onepercent.designsystem.component.Medal
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing

@Composable
fun CelebrationDialog(celebration: Celebration, onShare: (ShareCard) -> Unit, onDismiss: () -> Unit) {
    val (icon, color, title, body, card) = when (celebration) {
        is Celebration.Unlocked -> {
            val a = celebration.achievement
            Quint(achievementIcon(a.icon), tierColor(a.tier), a.title, "${a.description}  +${a.xpReward} XP", ShareCard("I unlocked an achievement", "🏅", "${a.title} — ${a.description}"))
        }
        is Celebration.Milestone -> Quint(
            Icons.Rounded.LocalFireDepartment, Color(0xFFF5A623), "${celebration.days}-day streak!",
            "Small steps, every day. You're proving it works.",
            ShareCard("I'm on a streak", "${celebration.days}", "I've kept my habits for ${celebration.days} days in a row."),
        )
    }
    val pop = remember(celebration) { Animatable(0.4f) }
    LaunchedEffect(celebration) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
    Dialog(onDismissRequest = onDismiss) {
        Box(contentAlignment = Alignment.Center) {
            OpCard(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(Spacing.sm), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Medal(icon, color, unlocked = true, size = 96.dp, modifier = Modifier.scale(pop.value))
                    Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = OnePercentTheme.colors.textSecondary, textAlign = TextAlign.Center)
                    PrimaryButton("Share", { onShare(card) }, Modifier.fillMaxWidth(), icon = Icons.Rounded.IosShare)
                    LinkButton("Keep going", onDismiss)
                }
            }
            ConfettiBurst(celebration, Modifier.fillMaxSize())
        }
    }
}

private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

package com.onepercent.app.ui.screens.entry

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onepercent.app.BuildConfig
import com.onepercent.designsystem.component.BodyText
import com.onepercent.designsystem.component.EmptyState
import com.onepercent.designsystem.component.LinkButton
import com.onepercent.designsystem.component.OpCard
import com.onepercent.designsystem.component.OpTextField
import com.onepercent.designsystem.component.OpTopBar
import com.onepercent.designsystem.component.PrimaryButton
import com.onepercent.designsystem.component.SecondaryButton
import com.onepercent.designsystem.theme.OnePercentTheme
import com.onepercent.designsystem.theme.Spacing
import kotlinx.coroutines.launch

@Composable
private fun AuthScaffold(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Scaffold(topBar = { OpTopBar("", onBack) }, containerColor = MaterialTheme.colorScheme.background) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.gutter),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            content()
        }
    }
}

@Composable
private fun ErrorText(msg: String?) {
    if (msg != null) Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun LocalModeNote(text: String) {
    OpCard(color = MaterialTheme.colorScheme.primaryContainer) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, error: String?, label: String = "Password") {
    var visible by remember { mutableStateOf(false) }
    OpTextField(
        value, onChange, label, error = error, password = !visible, keyboardType = KeyboardType.Password,
        trailing = {
            IconButton(onClick = { visible = !visible }) {
                Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (visible) "Hide password" else "Show password")
            }
        },
    )
}

@Composable
private fun GoogleButton(vm: AuthViewModel, onDone: (AuthResult) -> Unit, returningOnly: Boolean) {
    val clientId = vm.googleClientId ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Google sign-in by itself: no tap for someone who used it here before.
    androidx.compose.runtime.LaunchedEffect(Unit) {
        val token = com.baniantree.signin.autoGoogleIdToken(context, clientId, returningOnly = returningOnly)
        if (token != null && !vm.form.value.loading) vm.google(token, onDone)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        HorizontalDivider(Modifier.weight(1f))
        Text("  or  ", style = MaterialTheme.typography.bodySmall, color = OnePercentTheme.colors.textSecondary)
        HorizontalDivider(Modifier.weight(1f))
    }
    SecondaryButton("Continue with Google", {
        scope.launch {
            requestGoogleIdToken(context, clientId)
                .onSuccess { vm.google(it, onDone) }
                .onFailure { vm.googleFailed(it.message ?: "Google sign-in failed.") }
        }
    }, Modifier.fillMaxWidth())
}

@Composable
fun RegisterScreen(onBack: () -> Unit, onSignIn: () -> Unit, onDone: (AuthResult) -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val f by vm.form.collectAsStateWithLifecycle()
    val context = LocalContext.current
    AuthScaffold("Create your account", onBack) {
        if (!vm.cloud) LocalModeNote("Cloud accounts aren't set up in this build, so your profile and data stay on this device. Everything else works the same.")
        OpTextField(f.name, vm::onName, "Name", error = f.nameError)
        OpTextField(f.email, vm::onEmail, if (vm.cloud) "Email" else "Email (optional)", error = f.emailError, keyboardType = KeyboardType.Email)
        if (vm.cloud) PasswordField(f.password, vm::onPassword, f.passwordError)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(f.acceptedTerms, vm::onTerms)
            Column {
                Text("I agree to the Terms and Privacy Policy", style = MaterialTheme.typography.bodyMedium)
                Row {
                    if (BuildConfig.TERMS_URL.isNotBlank()) LinkButton("Terms", { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.TERMS_URL))) })
                    if (BuildConfig.PRIVACY_POLICY_URL.isNotBlank()) LinkButton("Privacy", { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_POLICY_URL))) })
                }
            }
        }
        ErrorText(f.error)
        PrimaryButton(if (vm.cloud) "Create account" else "Create profile", { vm.register(onDone) }, Modifier.fillMaxWidth(), loading = f.loading)
        GoogleButton(vm, onDone, returningOnly = true) // new accounts accept the terms first
        if (vm.cloud) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            BodyText("Already have an account?")
            LinkButton("Sign in", onSignIn)
        }
    }
}

@Composable
fun LoginScreen(onBack: () -> Unit, onForgot: () -> Unit, onRegister: () -> Unit, onDone: (AuthResult) -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val f by vm.form.collectAsStateWithLifecycle()
    AuthScaffold("Welcome back", onBack) {
        if (!vm.cloud) {
            EmptyState(
                Icons.Rounded.Info, "Sign-in needs a cloud account",
                "This build keeps data on the device, so there's nothing to sign in to. Create a profile to start.",
                action = "Create a profile", onAction = onRegister,
            )
            return@AuthScaffold
        }
        BodyText("Sign in to pick up where you left off. Your habits sync across devices.")
        OpTextField(f.email, vm::onEmail, "Email", error = f.emailError, keyboardType = KeyboardType.Email)
        PasswordField(f.password, vm::onPassword, f.passwordError)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { LinkButton("Forgot password?", onForgot) }
        ErrorText(f.error)
        PrimaryButton("Sign in", { vm.signIn(onDone) }, Modifier.fillMaxWidth(), loading = f.loading)
        GoogleButton(vm, onDone, returningOnly = false)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            BodyText("New here?")
            LinkButton("Create an account", onRegister)
        }
    }
}

@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, vm: AuthViewModel = hiltViewModel()) {
    val f by vm.form.collectAsStateWithLifecycle()
    AuthScaffold("Reset password", onBack) {
        if (f.resetSent) {
            EmptyState(Icons.Rounded.MarkEmailRead, "Check your inbox", "If an account exists for ${f.email.trim()}, a reset link is on its way. It can take a minute.", action = "Back to sign in", onAction = onBack)
            return@AuthScaffold
        }
        BodyText("Enter the email you signed up with and we'll send you a link to set a new password.")
        OpTextField(f.email, vm::onEmail, "Email", error = f.emailError, keyboardType = KeyboardType.Email)
        ErrorText(f.error)
        PrimaryButton("Send reset link", vm::sendReset, Modifier.fillMaxWidth(), loading = f.loading, enabled = vm.cloud)
        if (!vm.cloud) BodyText("Password reset needs a cloud account, which isn't set up in this build.")
    }
}

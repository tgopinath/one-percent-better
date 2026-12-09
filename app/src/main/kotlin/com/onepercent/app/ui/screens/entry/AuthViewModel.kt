package com.onepercent.app.ui.screens.entry

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onepercent.app.data.core.friendlyMessage
import com.onepercent.app.data.prefs.SettingsStore
import com.onepercent.app.data.repo.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthForm(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val acceptedTerms: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val resetSent: Boolean = false,
)

enum class AuthResult { NEW_ACCOUNT, RETURNING }

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val auth: AuthRepository,
    private val settings: SettingsStore,
) : ViewModel() {
    private val _form = MutableStateFlow(AuthForm())
    val form: StateFlow<AuthForm> = _form

    val cloud: Boolean get() = auth.cloudAvailable
    val googleClientId: String? get() = auth.googleClientId

    fun onName(v: String) = _form.update { it.copy(name = v, nameError = null, error = null) }
    fun onEmail(v: String) = _form.update { it.copy(email = v, emailError = null, error = null) }
    fun onPassword(v: String) = _form.update { it.copy(password = v, passwordError = null, error = null) }
    fun onTerms(v: Boolean) = _form.update { it.copy(acceptedTerms = v, error = null) }

    private fun validEmail(e: String) = Patterns.EMAIL_ADDRESS.matcher(e.trim()).matches()

    fun register(onDone: (AuthResult) -> Unit) {
        val f = _form.value
        val nameErr = if (f.name.isBlank()) "Tell us what to call you" else if (f.name.length > 40) "Keep it under 40 characters" else null
        val emailErr = when {
            cloud && !validEmail(f.email) -> "Enter a valid email"
            !cloud && f.email.isNotBlank() && !validEmail(f.email) -> "Enter a valid email or leave it empty"
            else -> null
        }
        val pwErr = if (cloud && f.password.length < 8) "Use at least 8 characters" else if (cloud && f.password.none { it.isDigit() } ) "Add at least one number" else null
        if (nameErr != null || emailErr != null || pwErr != null) { _form.update { it.copy(nameError = nameErr, emailError = emailErr, passwordError = pwErr) }; return }
        if (!f.acceptedTerms) { _form.update { it.copy(error = "Please accept the Terms and Privacy Policy to continue.") }; return }
        _form.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            if (cloud) {
                auth.register(f.name, f.email, f.password)
                    .onSuccess { _form.update { s -> s.copy(loading = false) }; onDone(AuthResult.NEW_ACCOUNT) }
                    .onFailure { e -> _form.update { s -> s.copy(loading = false, error = e.friendlyMessage()) } }
            } else {
                auth.createLocalProfile(f.name, f.email)
                _form.update { it.copy(loading = false) }
                onDone(AuthResult.NEW_ACCOUNT)
            }
        }
    }

    fun signIn(onDone: (AuthResult) -> Unit) {
        val f = _form.value
        val emailErr = if (!validEmail(f.email)) "Enter a valid email" else null
        val pwErr = if (f.password.isEmpty()) "Enter your password" else null
        if (emailErr != null || pwErr != null) { _form.update { it.copy(emailError = emailErr, passwordError = pwErr) }; return }
        _form.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            auth.signIn(f.email, f.password)
                .onSuccess { settings.setOnboardingDone(true); _form.update { s -> s.copy(loading = false) }; onDone(AuthResult.RETURNING) }
                .onFailure { e -> _form.update { s -> s.copy(loading = false, error = e.friendlyMessage()) } }
        }
    }

    fun google(idToken: String, onDone: (AuthResult) -> Unit) {
        _form.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val hadProfile = auth.current() != null
            auth.signInWithGoogle(idToken)
                .onSuccess { _form.update { s -> s.copy(loading = false) }; onDone(if (hadProfile) AuthResult.RETURNING else AuthResult.NEW_ACCOUNT) }
                .onFailure { e -> _form.update { s -> s.copy(loading = false, error = e.friendlyMessage()) } }
        }
    }

    fun googleFailed(message: String) = _form.update { it.copy(loading = false, error = message) }

    fun sendReset() {
        val f = _form.value
        if (!validEmail(f.email)) { _form.update { it.copy(emailError = "Enter the email you signed up with") }; return }
        _form.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            auth.sendPasswordReset(f.email)
                .onSuccess { _form.update { s -> s.copy(loading = false, resetSent = true) } }
                .onFailure { e -> _form.update { s -> s.copy(loading = false, error = e.friendlyMessage()) } }
        }
    }
}

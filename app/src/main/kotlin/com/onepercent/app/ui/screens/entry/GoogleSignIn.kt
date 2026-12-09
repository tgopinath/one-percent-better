package com.onepercent.app.ui.screens.entry

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** Google Sign-In through Credential Manager. Returns an ID token for Firebase, or an error message. */
suspend fun requestGoogleIdToken(context: Context, webClientId: String): Result<String> = runCatching {
    val option = GetSignInWithGoogleOption.Builder(webClientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    val result = try {
        CredentialManager.create(context).getCredential(context, request)
    } catch (e: GetCredentialCancellationException) {
        throw IllegalStateException("Sign-in was cancelled.")
    } catch (e: NoCredentialException) {
        throw IllegalStateException("No Google account found on this device.")
    }
    val cred = result.credential
    if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        GoogleIdTokenCredential.createFrom(cred.data).idToken
    } else error("Unexpected credential type.")
}

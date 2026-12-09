package com.onepercent.app.data.core

/** Turns platform exceptions into short, human messages. */
fun Throwable.friendlyMessage(): String {
    val msg = message.orEmpty()
    return when {
        this is java.io.IOException || msg.contains("network", true) || msg.contains("UNAVAILABLE") -> "You're offline. Check your connection and try again."
        msg.contains("password is invalid", true) || msg.contains("INVALID_LOGIN_CREDENTIALS") || msg.contains("credential is incorrect", true) -> "That email and password don't match."
        msg.contains("no user record", true) || msg.contains("USER_NOT_FOUND") -> "No account found for that email."
        msg.contains("already in use", true) -> "An account already exists for that email. Try signing in."
        msg.contains("badly formatted", true) -> "That email address doesn't look right."
        msg.contains("WEAK_PASSWORD") || msg.contains("at least 6", true) -> "Use a password with at least 8 characters."
        msg.contains("TOO_MANY", true) || msg.contains("blocked all requests", true) -> "Too many attempts. Please wait a minute and try again."
        msg.contains("recent", true) && msg.contains("login", true) -> "For your security, sign in again before doing this."
        msg.contains("PERMISSION_DENIED") -> "You don't have access to that."
        msg.isNotBlank() && msg.length < 120 -> msg
        else -> "Something went wrong. Please try again."
    }
}

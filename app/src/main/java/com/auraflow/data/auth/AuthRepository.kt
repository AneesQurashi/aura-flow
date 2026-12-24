package com.auraflow.data.auth

import android.content.Context
import com.auraflow.data.preferences.UserPreferencesRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

sealed interface AuthResult {
    data class Success(val email: String) : AuthResult
    data object Guest : AuthResult
    data class Error(val message: String) : AuthResult
}

/**
 * Wraps Firebase Auth with a safe fallback: when google-services.json is absent,
 * Firebase initialization is skipped and the app still works in offline guest mode.
 */
class AuthRepository(
    private val context: Context,
    private val preferences: UserPreferencesRepository
) {
    private var authInstance: FirebaseAuth? = null
    private var initializationAttempted = false

    val isFirebaseConfigured: Boolean
        get() = resolveFirebaseAuth() != null

    private fun resolveFirebaseAuth(): FirebaseAuth? {
        if (initializationAttempted) return authInstance
        initializationAttempted = true
        authInstance = runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context) ?: return@runCatching null
            }
            FirebaseAuth.getInstance()
        }.getOrNull()
        return authInstance
    }

    private fun currentFirebaseUser(): FirebaseUser? = runCatching {
        resolveFirebaseAuth()?.currentUser
    }.getOrNull()

    suspend fun hasActiveSession(): Boolean {
        val settings = preferences.settings.first()
        return when (settings.authMode) {
            "GUEST" -> true
            "FIREBASE" -> currentFirebaseUser() != null
            else -> false
        }
    }

    suspend fun activeSessionMode(): String? =
        preferences.settings.first().authMode.takeIf { hasActiveSession() }

    suspend fun signIn(email: String, password: String): AuthResult {
        val auth = resolveFirebaseAuth()
            ?: return AuthResult.Error(
                "Firebase isn't configured yet. Add google-services.json to app/ to enable accounts, " +
                    "or continue offline as a guest."
            )
        return runCatching {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val userEmail = result.user?.email ?: email.trim()
            preferences.setAuthMode("FIREBASE", userEmail)
            AuthResult.Success(userEmail)
        }.getOrElse { e -> AuthResult.Error(friendlyAuthError(e)) }
    }

    suspend fun signUp(email: String, password: String): AuthResult {
        val auth = resolveFirebaseAuth()
            ?: return AuthResult.Error(
                "Firebase isn't configured yet. Add google-services.json to app/ to enable accounts, " +
                    "or continue offline as a guest."
            )
        return runCatching {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val userEmail = result.user?.email ?: email.trim()
            preferences.setAuthMode("FIREBASE", userEmail)
            AuthResult.Success(userEmail)
        }.getOrElse { e -> AuthResult.Error(friendlyAuthError(e)) }
    }

    suspend fun sendPasswordReset(email: String): AuthResult {
        val auth = resolveFirebaseAuth()
            ?: return AuthResult.Error("Password reset needs google-services.json. You can still use AuraFlow offline.")
        return runCatching {
            auth.sendPasswordResetEmail(email.trim()).await()
            AuthResult.Success(email.trim())
        }.getOrElse { e -> AuthResult.Error(friendlyAuthError(e)) }
    }

    suspend fun continueAsGuest(): AuthResult {
        preferences.setAuthMode("GUEST", "")
        return AuthResult.Guest
    }

    suspend fun signOut(): AuthResult {
        runCatching { resolveFirebaseAuth()?.signOut() }
        preferences.setAuthMode("SIGNED_OUT", "")
        return AuthResult.Guest
    }

    fun currentUserEmail(): String? = currentFirebaseUser()?.email

    private fun friendlyAuthError(error: Throwable): String {
        val message = error.message.orEmpty()
        return when {
            message.contains("INVALID_EMAIL_ADDRESS", ignoreCase = true) -> "Please enter a valid email address."
            message.contains("WEAK_PASSWORD", ignoreCase = true) -> "Password must be at least 6 characters."
            message.contains("USER_NOT_FOUND", ignoreCase = true) -> "No account found for this email. Create one instead."
            message.contains("WRONG_PASSWORD", ignoreCase = true) -> "Incorrect password. Please try again."
            message.contains("EMAIL_ALREADY_IN_USE", ignoreCase = true) -> "An account already exists for this email."
            message.contains("TOO_MANY_REQUESTS", ignoreCase = true) -> "Too many attempts. Please wait a moment."
            message.contains("network", ignoreCase = true) || message.contains("UNAVAILABLE", ignoreCase = true) ->
                "Network unavailable. Continue offline as a guest instead."
            else -> message.substringAfter("Exception:").trim().ifBlank { "Authentication failed. Please try again." }
        }
    }
}

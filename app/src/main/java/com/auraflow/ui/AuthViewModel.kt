package com.auraflow.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.auraflow.data.auth.AuthRepository
import com.auraflow.data.auth.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isInitialized: Boolean = false,
    val isAuthenticated: Boolean = false,
    val authMode: String = "SIGNED_OUT",
    val userEmail: String = "",
    val isLoading: Boolean = false,
    val firebaseConfigured: Boolean = false,
    val notice: String? = null,
    val noticeId: Long = 0L
)

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var noticeCounter = 0L

    init {
        viewModelScope.launch {
            val activeMode = authRepository.activeSessionMode()
            _uiState.update {
                it.copy(
                    isInitialized = true,
                    isAuthenticated = activeMode != null,
                    authMode = activeMode ?: "SIGNED_OUT",
                    firebaseConfigured = authRepository.isFirebaseConfigured,
                    userEmail = authRepository.currentUserEmail().orEmpty()
                )
            }
        }
    }

    fun signIn(email: String, password: String) = perform { authRepository.signIn(email, password) }
    fun signUp(email: String, password: String) = perform { authRepository.signUp(email, password) }
    fun resetPassword(email: String) = perform(isAuthAttempt = false) { authRepository.sendPasswordReset(email) }
    fun continueAsGuest() = perform { authRepository.continueAsGuest() }

    fun signOut(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching { authRepository.signOut() }
            _uiState.update {
                it.copy(isAuthenticated = false, authMode = "SIGNED_OUT", userEmail = "", isLoading = false)
            }
            onDone()
        }
    }

    fun dismissNotice() = _uiState.update { it.copy(notice = null) }

    private fun perform(isAuthAttempt: Boolean = true, call: suspend () -> AuthResult) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = runCatching { call() }.getOrElse { AuthResult.Error(it.message ?: "Unexpected error.") }) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(
                        isAuthenticated = isAuthAttempt,
                        authMode = if (isAuthAttempt) "FIREBASE" else it.authMode,
                        userEmail = result.email,
                        isLoading = false,
                        notice = if (isAuthAttempt) null else "Password reset email sent to ${result.email}.",
                        noticeId = if (isAuthAttempt) it.noticeId else ++noticeCounter
                    )
                }
                is AuthResult.Guest -> _uiState.update {
                    it.copy(isAuthenticated = true, authMode = "GUEST", userEmail = "", isLoading = false, notice = null)
                }
                is AuthResult.Error -> _uiState.update {
                    it.copy(isLoading = false, notice = result.message, noticeId = ++noticeCounter)
                }
            }
        }
    }
}

class AuthViewModelFactory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AuthViewModel::class.java))
        return AuthViewModel(authRepository) as T
    }
}

package mu.moristrails.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mu.moristrails.core.datastore.UserPreferencesRepository
import mu.moristrails.feature.auth.domain.AuthRepository

data class AuthUiState(val loading: Boolean = false, val message: String? = null, val success: Boolean = false, val firebaseConfigured: Boolean = true)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val preferences: UserPreferencesRepository
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState(firebaseConfigured = repository.isFirebaseConfigured))
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun login(email: String, password: String, remember: Boolean) = execute {
        validateEmail(email); require(password.isNotBlank()) { "Enter your password." }
        repository.signIn(email.trim(), password).getOrThrow().also { preferences.setRememberMe(remember) }
    }
    fun register(name: String, email: String, password: String, confirm: String) = execute {
        require(name.trim().length >= 2) { "Enter your full name." }; validateEmail(email)
        require(password.length >= 8) { "Password must contain at least 8 characters." }
        require(password.any(Char::isUpperCase) && password.any(Char::isDigit)) { "Use at least one uppercase letter and one number." }
        require(password == confirm) { "Passwords do not match." }
        repository.register(name.trim(), email.trim(), password).getOrThrow()
    }
    fun reset(email: String) = execute(successMessage = "Password reset email sent.") { validateEmail(email); repository.sendPasswordReset(email.trim()).getOrThrow() }
    fun googleToken(token: String) = execute { repository.signInWithGoogleIdToken(token).getOrThrow() }
    fun clearMessage() { _state.value = _state.value.copy(message = null, success = false) }
    private fun execute(successMessage: String? = null, block: suspend () -> Unit) = viewModelScope.launch {
        _state.value = _state.value.copy(loading = true, message = null)
        runCatching { block() }.onSuccess { _state.value = _state.value.copy(loading = false, success = true, message = successMessage) }
            .onFailure { _state.value = _state.value.copy(loading = false, message = it.message ?: "Authentication failed.") }
    }
    private fun validateEmail(value: String) { require(android.util.Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches()) { "Enter a valid email address." } }
}

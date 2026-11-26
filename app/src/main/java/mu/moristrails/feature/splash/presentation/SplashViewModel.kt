package mu.moristrails.feature.splash.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import mu.moristrails.core.datastore.UserPreferencesRepository
import mu.moristrails.core.navigation.AppDestination
import mu.moristrails.feature.auth.domain.AuthRepository

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val preferences: UserPreferencesRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val _destination = MutableStateFlow<String?>(null)
    val destination: StateFlow<String?> = _destination.asStateFlow()

    init { viewModelScope.launch {
        delay(900)
        _destination.value = when {
            !preferences.onboardingCompleted.first() -> AppDestination.ONBOARDING
            authRepository.currentUser.first() != null -> AppDestination.HOME
            else -> AppDestination.LOGIN
        }
    } }
}

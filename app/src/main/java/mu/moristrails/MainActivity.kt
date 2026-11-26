package mu.moristrails

import android.app.LocaleManager
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import mu.moristrails.core.datastore.ThemeMode
import mu.moristrails.core.datastore.UserPreferencesRepository
import mu.moristrails.core.designsystem.theme.MorisTrailsTheme
import mu.moristrails.core.navigation.MorisTrailsApp

@HiltViewModel
class MainViewModel @Inject constructor(
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val appLanguage: StateFlow<String> = preferencesRepository.appLanguage
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "system")
}

/** "system" follows the device language; anything else is a BCP-47 tag ("en", "fr"). */
private fun resolveLocaleList(appLanguage: String): LocaleListCompat =
    if (appLanguage == "system") {
        LocaleListCompat.getEmptyLocaleList()
    } else {
        LocaleListCompat.forLanguageTags(appLanguage)
    }

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val themeMode by viewModel.themeMode.collectAsState()
            val appLanguage by viewModel.appLanguage.collectAsState()
            val darkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            val context = LocalContext.current
            val isFirstLocaleApply = remember { mutableStateOf(true) }
            LaunchedEffect(appLanguage) {
                // Never let a locale-switching failure crash the app — worst case the
                // language just doesn't change yet.
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        // Call the framework LocaleManager directly. AppCompatDelegate's
                        // static setApplicationLocales() is documented to bridge to this,
                        // but in practice (verified via `adb shell cmd locale
                        // get-app-locales`) it silently never reaches LocaleManager for a
                        // plain ComponentActivity even with the AppLocalesMetadataHolderService
                        // manifest entry present, so this bypasses AppCompatDelegate
                        // entirely on API 33+. The framework applies the change (and
                        // restarts the app's activities) on its own; no manual recreate().
                        val localeManager = context.getSystemService(LocaleManager::class.java)
                        val target = if (appLanguage == "system") {
                            LocaleList.getEmptyLocaleList()
                        } else {
                            LocaleList.forLanguageTags(appLanguage)
                        }
                        if (localeManager.applicationLocales != target) {
                            localeManager.applicationLocales = target
                        }
                    } else {
                        val locales = resolveLocaleList(appLanguage)
                        val changed = AppCompatDelegate.getApplicationLocales() != locales
                        if (changed) {
                            AppCompatDelegate.setApplicationLocales(locales)
                            if (!isFirstLocaleApply.value) {
                                recreate()
                            }
                        }
                    }
                }
                isFirstLocaleApply.value = false
            }

            MorisTrailsTheme(darkTheme = darkTheme) {
                MorisTrailsApp()
            }
        }
    }
}

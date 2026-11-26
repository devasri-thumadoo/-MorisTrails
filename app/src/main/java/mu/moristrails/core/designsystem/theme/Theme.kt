package mu.moristrails.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = ForestGreen,
    onPrimary = MistWhite,
    primaryContainer = Sage,
    onPrimaryContainer = DeepCharcoal,
    secondary = EarthBrown,
    background = MistWhite,
    onBackground = DeepCharcoal,
    surface = MistWhite,
    onSurface = DeepCharcoal,
    error = ErrorRed
)

private val DarkColors = darkColorScheme(
    primary = Sage,
    onPrimary = DeepCharcoal,
    primaryContainer = LeafGreen,
    onPrimaryContainer = MistWhite,
    secondary = Sand,
    background = DeepCharcoal,
    onBackground = MistWhite,
    surface = DeepCharcoal,
    onSurface = MistWhite,
    error = ColorTokens.DarkError
)

private object ColorTokens {
    val DarkError = androidx.compose.ui.graphics.Color(0xFFFFB4AB)
}

@Composable
fun MorisTrailsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MorisTrailsTypography,
        content = content
    )
}

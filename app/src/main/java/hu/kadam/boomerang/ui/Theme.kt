package hu.kadam.boomerang.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Az ikon színei: éjlila háttér, narancs bumeráng, halvány barack pöttyök.
private val Orange = Color(0xFFFF8A4C)
private val Peach = Color(0xFFFFE3B3)
private val NightPurple = Color(0xFF120B2E)
private val DeepPurple = Color(0xFF2B1B5E)

private val DarkColors = darkColorScheme(
    primary = Orange,
    onPrimary = NightPurple,
    secondary = Peach,
    background = NightPurple,
    onBackground = Color(0xFFF1ECFF),
    surface = NightPurple,
    onSurface = Color(0xFFF1ECFF),
    surfaceVariant = DeepPurple,
    onSurfaceVariant = Color(0xFFCBC2E6),
    surfaceContainerHigh = Color(0xFF241848),
    surfaceContainerHighest = Color(0xFF2E2156),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFC2410C),
    onPrimary = Color.White,
    secondary = DeepPurple,
    background = Color(0xFFFBF8FF),
    surface = Color(0xFFFBF8FF),
    surfaceVariant = Color(0xFFEDE7F8),
)

@Composable
fun BoomerangTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}

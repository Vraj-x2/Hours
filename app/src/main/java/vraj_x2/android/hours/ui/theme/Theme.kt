package vraj_x2.android.hours.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = ForestContainer,
    onPrimaryContainer = OnForestContainer,
    tertiary = Amber,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Mist,
    onSurfaceVariant = Stone,
    surfaceContainer = Mist,
    surfaceContainerHigh = Color(0xFFE6E4DE),
    surfaceContainerLow = Color.White,
    outlineVariant = Color(0xFFD9D6CF)
)

private val DarkColors = darkColorScheme(
    primary = Mint,
    onPrimary = Color(0xFF00382C),
    primaryContainer = MintContainer,
    onPrimaryContainer = OnMintContainer,
    tertiary = Apricot,
    background = Night,
    onBackground = Fog,
    surface = Night,
    onSurface = Fog,
    surfaceVariant = NightRaised,
    onSurfaceVariant = FogMuted,
    surfaceContainer = NightSurface,
    surfaceContainerHigh = NightRaised,
    surfaceContainerLow = NightSurface,
    outlineVariant = Color(0xFF353B38)
)

@Composable
fun HoursTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}

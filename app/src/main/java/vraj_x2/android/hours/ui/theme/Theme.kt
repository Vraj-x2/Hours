package vraj_x2.android.hours.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = SignalRed,
    onPrimary = Color.White,
    secondary = Slate,
    onSecondary = Color.White,
    tertiary = SignalRed,
    background = Onyx,
    onBackground = OffWhite,
    surface = Graphite,
    onSurface = OffWhite,
    surfaceVariant = CardTint,
    onSurfaceVariant = OffWhite.copy(alpha = 0.8f)
)

@Composable
fun HoursTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}

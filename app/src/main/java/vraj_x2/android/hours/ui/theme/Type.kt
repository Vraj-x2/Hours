package vraj_x2.android.hours.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Base = Typography()

val Typography = Typography(
    displayLarge = Base.displayLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 72.sp, lineHeight = 76.sp),
    displayMedium = Base.displayMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.Medium),
    labelLarge = Base.labelLarge.copy(fontWeight = FontWeight.SemiBold)
)

/** Tabular figures so numbers don't jiggle as they change. */
val TextStyle.tabular: TextStyle get() = copy(fontFeatureSettings = "tnum")

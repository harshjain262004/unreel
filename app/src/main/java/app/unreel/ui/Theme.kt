package app.unreel.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

val EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

private val Accent = Color(0xFFFF5F3D)

private val Calm = Color(0xFF30C46A)
private val Warning = Color(0xFFFFB020)
private val Breach = Color(0xFFFF453A)

// Green while there is room, amber past half, red at the limit.
fun budgetColor(fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return if (f < 0.5f) lerp(Calm, Warning, f / 0.5f) else lerp(Warning, Breach, (f - 0.5f) / 0.5f)
}

fun budgetFraction(count: Int, budget: Int): Float = when {
    budget > 0 -> count / budget.toFloat()
    count > 0 -> 1f
    else -> 0f
}

private val DarkColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF1A0702),
    background = Color(0xFF0B0B0C),
    onBackground = Color(0xFFF2F2F3),
    surface = Color(0xFF0B0B0C),
    onSurface = Color(0xFFF2F2F3),
    surfaceContainer = Color(0xFF161618),
    surfaceContainerHigh = Color(0xFF202023),
    onSurfaceVariant = Color(0xFF8E8E93),
    outlineVariant = Color(0xFF26262A),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFEC4A26),
    onPrimary = Color.White,
    background = Color(0xFFFAFAF9),
    onBackground = Color(0xFF111113),
    surface = Color(0xFFFAFAF9),
    onSurface = Color(0xFF111113),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF0F0EE),
    onSurfaceVariant = Color(0xFF6E6E73),
    outlineVariant = Color(0xFFE6E6E3),
)

private val Tabular = "tnum"

private val UnreelTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(
            fontSize = 72.sp, lineHeight = 76.sp, fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.04).em, fontFeatureSettings = Tabular,
        ),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.02).em),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em),
        titleSmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.02.em),
        bodyLarge = bodyLarge.copy(fontFeatureSettings = Tabular),
        bodyMedium = bodyMedium.copy(fontFeatureSettings = Tabular),
        labelSmall = labelSmall.copy(fontFeatureSettings = Tabular),
    )
}

@Composable
fun UnreelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = UnreelTypography,
        content = content,
    )
}

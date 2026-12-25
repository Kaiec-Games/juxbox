package com.kaiec.juxbox.ui

import com.kaiec.juxbox.core.tr
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.kaiec.juxbox.R

/** Juxbox palette: a deep "night sky" base with bright candy accents. */
object Jux {
    val Bg = Color(0xFF1B1446)
    val Bg2 = Color(0xFF120D33)
    val Surface = Color(0xFF2A2165)
    val Surface2 = Color(0xFF3A2E85)
    val Surface3 = Color(0xFF4A3DA0)
    val Muted = Color(0xFFBDB4F0)
    val Faint = Color(0xFF7D72B8)

    val Sun = Color(0xFFFFC93C)
    val Coral = Color(0xFFFF6B6B)
    val Mint = Color(0xFF3DDC97)
    val Sky = Color(0xFF4CC9F0)
    val Grape = Color(0xFF9B5DE5)
    val Pink = Color(0xFFF15BB5)
    val Orange = Color(0xFFFF9F1C)

    val logo = Brush.linearGradient(listOf(Sun, Coral, Pink, Grape))
    val party = Brush.linearGradient(listOf(Pink, Grape))
    val go = Brush.linearGradient(listOf(Mint, Sky))
}

/** Fixed colours for player 1-4 (and more for party tools). Used everywhere so red is always player 1. */
object PlayerColors {
    val all = listOf(
        Color(0xFFFF4D6D), // rot
        Color(0xFF3A86FF), // blau
        Color(0xFF2EC47E), // grün
        Color(0xFFFFBE0B), // gelb
        Color(0xFFB15EFF), // lila
        Color(0xFFFF8A3D), // orange
        Color(0xFF2EE6F5), // türkis
        Color(0xFFFF6EC7), // pink
    )
    val names = listOf(R.string.red, R.string.blue, R.string.green, R.string.yellow, R.string.purple, R.string.orange, R.string.turquoise, R.string.pink)
    operator fun get(i: Int) = all[i % all.size]
    fun name(i: Int) = tr(names[i % names.size])
}

/** Darker shade used for the "3D" bottom edge of chunky buttons and tiles. */
fun Color.shade(f: Float = 0.68f) = Color(red * f, green * f, blue * f, alpha)

@OptIn(ExperimentalTextApi::class)
private fun fredoka(weight: Int) = Font(
    R.font.fredoka,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

@OptIn(ExperimentalTextApi::class)
val Fredoka = FontFamily(fredoka(400), fredoka(500), fredoka(600), fredoka(700))

/** Chunky display font for titles, scores and big call-outs. */
val Display = FontFamily(Font(R.font.luckiest_guy))

private val base = Typography()
private fun TextStyle.f() = copy(fontFamily = Fredoka)

val JuxTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Display),
    displayMedium = base.displayMedium.copy(fontFamily = Display),
    displaySmall = base.displaySmall.copy(fontFamily = Display),
    headlineLarge = base.headlineLarge.copy(fontFamily = Display),
    headlineMedium = base.headlineMedium.copy(fontFamily = Display),
    headlineSmall = base.headlineSmall.f().copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.f().copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.f().copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.f().copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.f(),
    bodyMedium = base.bodyMedium.f(),
    bodySmall = base.bodySmall.f(),
    labelLarge = base.labelLarge.f().copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
    labelMedium = base.labelMedium.f().copy(fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.f().copy(fontWeight = FontWeight.Medium),
)

@Composable
fun JuxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Jux.Sun,
            onPrimary = Jux.Bg,
            secondary = Jux.Pink,
            tertiary = Jux.Sky,
            background = Jux.Bg,
            onBackground = Color.White,
            surface = Jux.Surface,
            onSurface = Color.White,
            surfaceVariant = Jux.Surface2,
            onSurfaceVariant = Jux.Muted,
            surfaceContainer = Jux.Surface,
            surfaceContainerHigh = Jux.Surface2,
            surfaceContainerHighest = Jux.Surface3,
            surfaceContainerLow = Jux.Surface,
            outline = Jux.Faint,
            outlineVariant = Jux.Surface3,
            error = Jux.Coral,
        ),
        typography = JuxTypography,
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White, content = content)
    }
}

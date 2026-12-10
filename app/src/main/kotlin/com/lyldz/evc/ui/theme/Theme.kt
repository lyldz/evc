package com.lyldz.evc.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.lyldz.evc.domain.PlateColor

val EvcAnodizedDark = Color(0xFF121316)
val EvcSurfaceSteel = Color(0xFF1E2026)
val EvcBorderSteel = Color(0xFF3B4048)
val EvcSignalAmber = Color(0xFFF59E0B)
val EvcAmberDark = Color(0xFFD97706)
val EvcOffWhite = Color(0xFFF4F5F7)
val EvcMutedText = Color(0xFF9CA3AF)
val EvcError = Color(0xFFF87171)

/** IPF plaka renkleri. */
fun PlateColor.toColor(): Color = when (this) {
    PlateColor.RED -> Color(0xFFD32F2F)
    PlateColor.BLUE -> Color(0xFF1976D2)
    PlateColor.YELLOW -> Color(0xFFFBC02D)
    PlateColor.GREEN -> Color(0xFF388E3C)
    PlateColor.WHITE -> Color(0xFFF5F5F5)
    PlateColor.DARK -> Color(0xFF424242)
    PlateColor.GREY -> Color(0xFF9E9E9E)
}

/** Plaka üzerine yazılacak rakamın rengi. */
fun PlateColor.onColor(): Color = when (this) {
    PlateColor.YELLOW, PlateColor.WHITE, PlateColor.GREY -> EvcAnodizedDark
    else -> EvcOffWhite
}

/**
 * Hareket tokenları. Sistemde "Animasyonları kaldır" açıksa Compose süreleri
 * kendiliğinden sıfırlar (MotionDurationScale).
 */
object Motion {
    fun <T> small(): TweenSpec<T> = tween(180, easing = FastOutSlowInEasing)
    fun <T> medium(): TweenSpec<T> = tween(280, easing = FastOutSlowInEasing)
    fun <T> spring(): SpringSpec<T> = SpringSpec(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
}

private val darkColors = darkColorScheme(
    primary = EvcSignalAmber,
    onPrimary = EvcAnodizedDark,
    primaryContainer = EvcAmberDark,
    onPrimaryContainer = EvcAnodizedDark,
    secondary = EvcSignalAmber,
    onSecondary = EvcAnodizedDark,
    secondaryContainer = EvcBorderSteel,
    onSecondaryContainer = EvcOffWhite,
    background = EvcAnodizedDark,
    onBackground = EvcOffWhite,
    surface = EvcAnodizedDark,
    onSurface = EvcOffWhite,
    // Kart rengiyle aynı olmamalı: yoksa contentColorFor kart metnini soluk seçer.
    surfaceVariant = EvcBorderSteel,
    onSurfaceVariant = EvcMutedText,
    surfaceContainerLowest = EvcAnodizedDark,
    surfaceContainerLow = EvcSurfaceSteel,
    surfaceContainer = EvcSurfaceSteel,
    surfaceContainerHigh = EvcSurfaceSteel,
    surfaceContainerHighest = EvcSurfaceSteel,
    inverseSurface = EvcOffWhite,
    inverseOnSurface = EvcAnodizedDark,
    inversePrimary = Color(0xFF92400E),
    outline = EvcBorderSteel,
    outlineVariant = EvcBorderSteel,
    error = EvcError,
)

/** Açık temada vurgu koyu kehribar: beyaz üzerinde büyük rakamlar okunur. */
private val Ink = Color(0xFF17181C)
private val Paper = Color(0xFFF4F5F7)
private val Line = Color(0xFFD5D8DE)
private val LightAmber = Color(0xFFB45309)

private val lightColors = lightColorScheme(
    primary = LightAmber,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFDE7C2),
    onPrimaryContainer = Ink,
    secondary = LightAmber,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6E8EC),
    onSecondaryContainer = Ink,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE6E8EC),
    onSurfaceVariant = Color(0xFF50565F),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    inversePrimary = EvcSignalAmber,
    outline = Line,
    outlineVariant = Line,
    error = Color(0xFFB91C1C),
)

/** Rakamlar eşit genişlikte: sayarken ve çarkta yerlerinden oynamaz. */
private fun TextStyle.numeric(weight: FontWeight) = copy(fontFeatureSettings = "tnum", fontWeight = weight)

private val typography = Typography().run {
    copy(
        displayLarge = displayLarge.numeric(FontWeight.Bold),
        displayMedium = displayMedium.numeric(FontWeight.Bold),
        headlineLarge = headlineLarge.numeric(FontWeight.Bold),
        headlineMedium = headlineMedium.numeric(FontWeight.Bold),
        headlineSmall = headlineSmall.numeric(FontWeight.SemiBold),
        titleLarge = titleLarge.numeric(FontWeight.SemiBold),
    )
}

/** Tema telefonun açık/koyu ayarını izler. */
@Composable
fun EvcTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) darkColors else lightColors
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

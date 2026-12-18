package com.ultimalarm.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Colores del estilo cristal. Salen de los colores del fondo de pantalla del
 * usuario (Material You), así que el cristal toma el tono de cada móvil.
 */
@Immutable
data class GlassColors(
    /** Fondo, de arriba abajo. */
    val backgroundTop: Color,
    val backgroundBottom: Color,
    /** Manchas de luz que se ven difuminadas a través del cristal. */
    val glow1: Color,
    val glow2: Color,
    val glow3: Color,
    /** Relleno y borde de las superficies de cristal. */
    val surface: Color,
    val surfaceStrong: Color,
    val border: Color,
    /** Color de acento: interruptores, días marcados, botón de guardar. */
    val accent: Color,
    val onAccent: Color,
    val content: Color,
    val contentMuted: Color,
    val warning: Color,
)

val LocalGlassColors = staticCompositionLocalOf<GlassColors> { error("Falta UltimalarmTheme") }

/** Atajo para leer los colores de cristal dentro del tema. */
val glassColors: GlassColors
    @Composable get() = LocalGlassColors.current

private val baseTypography = Typography()

private val glassTypography = Typography(
    displayLarge = baseTypography.displayLarge.copy(fontWeight = FontWeight.Thin, fontSize = 72.sp, letterSpacing = (-1).sp),
    displayMedium = baseTypography.displayMedium.copy(fontWeight = FontWeight.ExtraLight, letterSpacing = (-0.5).sp),
    displaySmall = baseTypography.displaySmall.copy(fontWeight = FontWeight.Light),
    headlineMedium = baseTypography.headlineMedium.copy(fontWeight = FontWeight.Light),
    titleLarge = baseTypography.titleLarge.copy(fontWeight = FontWeight.Medium),
)

/**
 * Tema de Ultimalarm: cristal esmerilado sobre un fondo oscuro con manchas de
 * color. Siempre es oscuro, porque el cristal se lee mejor sobre fondo oscuro y
 * es lo que se ve al despertarse de noche.
 */
@Composable
fun UltimalarmTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scheme = remember(context) { dynamicDarkColorScheme(context) }
    val glass = remember(scheme) {
        GlassColors(
            backgroundTop = lerp(Color(0xFF0B0F1E), scheme.primary, 0.10f),
            backgroundBottom = lerp(Color(0xFF05060C), scheme.tertiary, 0.06f),
            glow1 = scheme.primary,
            glow2 = scheme.tertiary,
            glow3 = scheme.secondary,
            surface = Color.White.copy(alpha = 0.09f),
            surfaceStrong = lerp(Color(0xFF151A2C), scheme.primary, 0.12f).copy(alpha = 0.92f),
            border = Color.White.copy(alpha = 0.22f),
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            content = Color.White,
            contentMuted = Color.White.copy(alpha = 0.62f),
            warning = Color(0xFFFFB4A0),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = glassTypography) {
        androidx.compose.runtime.CompositionLocalProvider(LocalGlassColors provides glass, content = content)
    }
}

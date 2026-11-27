package com.ibrahim.mkstinybee.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class ClayPalette(
    val isDark: Boolean,
    val backdrop: Color,
    val surface: Color,
    val raised: Color,
    val well: Color,
    val ink: Color,
    val ink2: Color,
    val muted: Color,
    val hairline: Color,
    val highlightTop: Color,
    val shadowAmbient: Color,
    val primary: Color,
    val primarySoft: Color,
    val sage: Color,
    val sageSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val crimson: Color,
    val crimsonSoft: Color,
    val bedBlue: Color,
    val bedBlueSoft: Color
)

val LightClay = ClayPalette(
    isDark = false,
    backdrop = Color(0xFFEFECE6),
    surface = Color(0xFFF7F5F0),
    raised = Color(0xFFFCFBF8),
    well = Color(0xFFE5E0D8),
    ink = Color(0xFF23201C),
    ink2 = Color(0xFF635D54),
    muted = Color(0xFF837C72),
    hairline = Color(0x1723201C),
    highlightTop = Color(0xC7FFFFFF),
    shadowAmbient = Color(0x1A23201C),
    primary = Color(0xFFC85A32),
    primarySoft = Color(0x1FC85A32),
    sage = Color(0xFF3D7A5A),
    sageSoft = Color(0x1F3D7A5A),
    amber = Color(0xFFB57924),
    amberSoft = Color(0x1FB57924),
    crimson = Color(0xFFB83B3B),
    crimsonSoft = Color(0x1FB83B3B),
    bedBlue = Color(0xFF3B6E9C),
    bedBlueSoft = Color(0x1F3B6E9C)
)

val DarkClay = ClayPalette(
    isDark = true,
    backdrop = Color(0xFF1B1A18),
    surface = Color(0xFF242220),
    raised = Color(0xFF2C2A27),
    well = Color(0xFF141311),
    ink = Color(0xFFF0ECE4),
    ink2 = Color(0xFFA69F95),
    muted = Color(0xFF7D776E),
    hairline = Color(0x18F0ECE4),
    highlightTop = Color(0x12FFFFFF),
    shadowAmbient = Color(0x66000000),
    primary = Color(0xFFD96B43),
    primarySoft = Color(0x29D96B43),
    sage = Color(0xFF559E77),
    sageSoft = Color(0x29559E77),
    amber = Color(0xFFD4963A),
    amberSoft = Color(0x29D4963A),
    crimson = Color(0xFFD95757),
    crimsonSoft = Color(0x29D95757),
    bedBlue = Color(0xFF5A94C7),
    bedBlueSoft = Color(0x295A94C7)
)

val LocalClay = staticCompositionLocalOf { LightClay }

private val ClayTypography = Typography(
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 13.sp)
)

@Composable
fun TinyBeeClayTheme(
    darkMode: Boolean,
    content: @Composable () -> Unit
) {
    val clay = if (darkMode) DarkClay else LightClay
    val scheme = if (darkMode) {
        darkColorScheme(
            primary = clay.primary,
            onPrimary = Color.White,
            background = clay.backdrop,
            onBackground = clay.ink,
            surface = clay.surface,
            onSurface = clay.ink,
            surfaceVariant = clay.well,
            onSurfaceVariant = clay.ink2,
            error = clay.crimson
        )
    } else {
        lightColorScheme(
            primary = clay.primary,
            onPrimary = Color.White,
            background = clay.backdrop,
            onBackground = clay.ink,
            surface = clay.surface,
            onSurface = clay.ink,
            surfaceVariant = clay.well,
            onSurfaceVariant = clay.ink2,
            error = clay.crimson
        )
    }

    CompositionLocalProvider(LocalClay provides clay) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ClayTypography,
            content = content
        )
    }
}

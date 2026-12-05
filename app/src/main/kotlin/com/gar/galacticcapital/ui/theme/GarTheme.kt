package com.gar.galacticcapital.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

object GarColors {
    val Obsidian = Color(0xFF02050A)
    val DeepNavy = Color(0xFF040A14)
    val PanelBg = Color(0xFF081221)
    val PanelBgElevated = Color(0xFF0D1B2E)
    val BorderHairline = Color(0xFF1E3A5F)
    val BorderActive = Color(0xFF38BDF8)

    val HoloBlue = Color(0xFF38BDF8)
    val HoloCyan = Color(0xFF00E5FF)
    val RepublicRed = Color(0xFFDC2626)
    val RepublicRedMuted = Color(0xFF7F1D1D)
    val MarketGreen = Color(0xFF10B981)
    val MarketRed = Color(0xFFEF4444)
    val WarningAmber = Color(0xFFF59E0B)
    val CisIndigo = Color(0xFF6366F1)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val GarDarkScheme = darkColorScheme(
    primary = GarColors.HoloBlue,
    onPrimary = GarColors.Obsidian,
    secondary = GarColors.RepublicRed,
    onSecondary = Color.White,
    tertiary = GarColors.WarningAmber,
    background = GarColors.Obsidian,
    onBackground = GarColors.TextPrimary,
    surface = GarColors.PanelBg,
    onSurface = GarColors.TextPrimary,
    surfaceVariant = GarColors.PanelBgElevated,
    onSurfaceVariant = GarColors.TextSecondary,
    outline = GarColors.BorderHairline,
    error = GarColors.MarketRed
)

private val GarShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(3.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp)
)

private val GarTypography = Typography(
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 0.6.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.4.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, letterSpacing = 0.5.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 11.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium, fontSize = 11.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 10.sp)
)

@Composable
fun GarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GarDarkScheme,
        shapes = GarShapes,
        typography = GarTypography,
        content = content
    )
}

fun fmtCredits(value: Double): String {
    val a = abs(value)
    val sign = if (value < 0) "-" else ""
    return when {
        a >= 1_000_000_000_000.0 -> "${sign}${"%.2f".format(a / 1_000_000_000_000.0)} Bio. Cr"
        a >= 1_000_000_000.0 -> "${sign}${"%.2f".format(a / 1_000_000_000.0)} Mrd. Cr"
        a >= 1_000_000.0 -> "${sign}${"%.2f".format(a / 1_000_000.0)} Mio. Cr"
        a >= 10_000.0 -> "${sign}${"%.1f".format(a / 1_000.0)} Tsd. Cr"
        else -> "${sign}${"%.2f".format(a)} Cr"
    }
}

fun fmtPrice(value: Double): String = "${"%.2f".format(value)} Cr"

fun fmtPct(value: Double): String {
    val prefix = if (value >= 0.0) "+" else ""
    return "$prefix${"%.2f".format(value)}%"
}

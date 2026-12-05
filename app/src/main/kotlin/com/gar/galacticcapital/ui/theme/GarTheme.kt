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

/**
 * V1.1 Mobile-First Design System:
 * Combines Trade Republic / modern banking clarity with Galactic Republic identity.
 * Calm deep marine-blue surfaces, generous spacing, modern Sans-Serif typography,
 * monospace reserved strictly for tabular numeric quotes.
 */
object GarColors {
    val Obsidian = Color(0xFF060B14)
    val DeepNavy = Color(0xFF0B1322)
    val PanelBg = Color(0xFF101A2D)
    val PanelBgElevated = Color(0xFF17253D)
    val BorderHairline = Color(0xFF1F304D)
    val BorderActive = Color(0xFF38BDF8)

    val HoloBlue = Color(0xFF38BDF8)
    val HoloCyan = Color(0xFF7DD3FC)
    val RepublicRed = Color(0xFFDC2626)
    val RepublicRedSoft = Color(0xFF2B1218)
    val MarketGreen = Color(0xFF10B981)
    val MarketGreenSoft = Color(0xFF0C2A23)
    val MarketRed = Color(0xFFEF4444)
    val MarketRedSoft = Color(0xFF2E1216)
    val WarningAmber = Color(0xFFF59E0B)
    val CisIndigo = Color(0xFF818CF8)

    val TextPrimary = Color(0xFFF8FAFC)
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
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

private val GarTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp)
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

package com.gar.galacticcapital.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.R
import com.gar.galacticcapital.sim.model.FactionId
import com.gar.galacticcapital.sim.model.SimulationSpeed
import com.gar.galacticcapital.ui.theme.GarColors
import com.gar.galacticcapital.ui.theme.fmtPct

/**
 * Calm, spacious modern banking/trading card (no harsh neon borders).
 */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = GarColors.PanelBg,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardMod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Surface(
        modifier = cardMod.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, GarColors.BorderHairline.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = GarColors.TextPrimary,
            fontWeight = FontWeight.Bold
        )
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(actionLabel, color = GarColors.HoloBlue, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    valueColor: Color = GarColors.TextPrimary,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        shape = RoundedCornerShape(12.dp),
        color = GarColors.PanelBg,
        border = BorderStroke(1.dp, GarColors.BorderHairline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = GarColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/**
 * Color + directional arrow pill so status is never communicated by color alone.
 */
@Composable
fun TrendPill(changePercent: Double) {
    val positive = changePercent >= 0.0
    val fg = if (positive) GarColors.MarketGreen else GarColors.MarketRed
    val bg = if (positive) GarColors.MarketGreenSoft else GarColors.MarketRedSoft
    val arrow = if (positive) "▲" else "▼"
    Row(
        modifier = Modifier
            .background(bg, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(arrow, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(fmtPct(changePercent), color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
fun StatusPill(text: String, color: Color = GarColors.HoloBlue) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = GarColors.HoloBlue,
    contentColor: Color = GarColors.Obsidian,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = GarColors.PanelBgElevated,
            disabledContentColor = GarColors.TextMuted
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SecondaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = GarColors.HoloBlue,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.7f) else GarColors.BorderHairline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (enabled) accent else GarColors.TextMuted)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun NavListRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    accent: Color = GarColors.HoloBlue,
    badgeText: String? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = GarColors.PanelBg,
        border = BorderStroke(1.dp, GarColors.BorderHairline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(accent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary, fontSize = 15.sp)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (badgeText != null) {
                Spacer(Modifier.width(8.dp))
                StatusPill(badgeText, accent)
            }
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = GarColors.TextMuted)
        }
    }
}

@Composable
fun CompanyAvatar(ticker: String, factionId: FactionId, primaryHex: Long, size: Dp = 42.dp) {
    val accent = Color(primaryHex)
    Box(
        modifier = Modifier
            .size(size)
            .background(accent.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ticker.take(4),
            color = accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@DrawableRes
fun resolveVisualDrawable(assetVisualKey: String): Int = when (assetVisualKey) {
    "ship_venator" -> R.drawable.art_ship_venator
    "ship_acclamator" -> R.drawable.art_ship_acclamator
    "ship_arquitens" -> R.drawable.art_ship_arquitens
    "ship_consular" -> R.drawable.ship_consular
    "ship_victory" -> R.drawable.ship_victory
    "ship_providence" -> R.drawable.art_ship_providence
    "ship_munificent" -> R.drawable.art_ship_munificent
    "ship_recusant" -> R.drawable.ship_recusant
    "ship_lucrehulk" -> R.drawable.art_ship_lucrehulk
    "ship_gozanti" -> R.drawable.ship_gozanti
    "ship_arc170" -> R.drawable.art_fighter_arc170
    "ship_v19" -> R.drawable.art_fighter_v19
    "ship_laat_i" -> R.drawable.art_ship_laat_i
    "ship_ywing" -> R.drawable.ship_ywing
    "ship_jedi_fighter" -> R.drawable.ship_jedi_fighter
    "ship_starfighter" -> R.drawable.ship_starfighter
    "ship_cis_fighter" -> R.drawable.ship_cis_fighter
    "ship_gunship" -> R.drawable.ship_gunship
    "ship_freighter" -> R.drawable.ship_freighter
    "ship_cruiser" -> R.drawable.ship_cruiser
    "ship_frigate" -> R.drawable.ship_frigate
    "planet_coruscant" -> R.drawable.art_planet_coruscant
    "planet_kuat" -> R.drawable.art_planet_kuat
    "planet_kamino" -> R.drawable.art_planet_kamino
    "planet_geonosis" -> R.drawable.art_planet_geonosis
    "station_orbital", "station_hq", "station_tower", "station_shipyard" -> R.drawable.station_orbital
    "emblem_gar", "logo_gar" -> R.drawable.art_logo_gar
    "emblem_cis", "logo_cis" -> R.drawable.emblem_cis
    else -> 0
}

@Composable
fun ShipArtwork(
    assetVisualKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 76.dp
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .background(GarColors.DeepNavy),
        contentAlignment = Alignment.Center
    ) {
        val artwork = resolveVisualDrawable(assetVisualKey)
        if (artwork == 0) {
            Text("Keine Abbildung", style = MaterialTheme.typography.labelSmall, color = GarColors.TextSecondary)
        } else {
            Image(
                painter = painterResource(id = artwork),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Clean Time Control Bottom Sheet reachable from the single top-bar Date/Speed pill.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeControlBottomSheet(
    dateLabel: String,
    currentSpeed: SimulationSpeed,
    onSelectSpeed: (SimulationSpeed) -> Unit,
    onStepDays: (Int) -> Unit,
    onSaveNow: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = GarColors.DeepNavy
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Zeitsteuerung & Simulation", style = MaterialTheme.typography.titleLarge, color = GarColors.TextPrimary)
            Text("Aktuelles galaktisches Datum: $dateLabel", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(SimulationSpeed.PAUSED, SimulationSpeed.X1, SimulationSpeed.X5).forEach { sp ->
                    val active = currentSpeed == sp
                    if (active) {
                        PrimaryActionButton(sp.labelDe, onClick = { onSelectSpeed(sp) }, modifier = Modifier.weight(1f))
                    } else {
                        SecondaryActionButton(sp.labelDe, onClick = { onSelectSpeed(sp) }, modifier = Modifier.weight(1f))
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(SimulationSpeed.X2, SimulationSpeed.X20, SimulationSpeed.X100).forEach { sp ->
                    val active = currentSpeed == sp
                    if (active) {
                        PrimaryActionButton(sp.labelDe, onClick = { onSelectSpeed(sp) }, modifier = Modifier.weight(1f))
                    } else {
                        SecondaryActionButton(sp.labelDe, onClick = { onSelectSpeed(sp) }, modifier = Modifier.weight(1f))
                    }
                }
            }

            HorizontalDivider(color = GarColors.BorderHairline)
            Text("Zeitsprung ausführen", style = MaterialTheme.typography.titleSmall, color = GarColors.TextSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryActionButton("+1 Tag", onClick = { onStepDays(1); onDismiss() }, modifier = Modifier.weight(1f))
                SecondaryActionButton("+7 Tage", onClick = { onStepDays(7); onDismiss() }, modifier = Modifier.weight(1f))
                SecondaryActionButton("+30 Tage", onClick = { onStepDays(30); onDismiss() }, modifier = Modifier.weight(1f))
            }

            PrimaryActionButton(
                text = "Spielstand jetzt speichern",
                onClick = { onSaveNow(); onDismiss() },
                modifier = Modifier.fillMaxWidth(),
                containerColor = GarColors.MarketGreen,
                contentColor = GarColors.Obsidian,
                icon = Icons.Default.Save
            )
        }
    }
}

/**
 * Short, skippable 3-point onboarding card on first launch.
 */
@Composable
fun OnboardingCard(onDismiss: () -> Unit) {
    SurfaceCard(containerColor = GarColors.PanelBgElevated) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Willkommen, Oberbefehlshaber", style = MaterialTheme.typography.titleMedium, color = GarColors.HoloCyan)
            TextButton(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Überspringen", color = GarColors.TextSecondary)
            }
        }
        Text("1. Privates Depot vs. GAR-Kasse: Ihr privates Kapital (10 Mio. Cr) und die GAR-Kasse (20 Mio. Cr) sind strikt getrennt.", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text("2. Zeitsteuerung: Tippen Sie oben rechts auf das Datum, um die Simulation zu starten, zu pausieren oder vorzuspulen.", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text("3. Handel & Flotte: Handeln Sie GAR und 105+ galaktische Konzerne unter Börse und bauen Sie Venatoren unter Militär.", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
        Spacer(Modifier.height(12.dp))
        PrimaryActionButton("Verstanden – Los geht's", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

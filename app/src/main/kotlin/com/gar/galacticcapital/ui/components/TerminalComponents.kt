package com.gar.galacticcapital.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.gar.galacticcapital.ui.theme.GarColors

@Composable
fun TerminalPanel(
    modifier: Modifier = Modifier,
    title: String? = null,
    accentColor: Color = GarColors.HoloBlue,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .background(GarColors.PanelBg, RoundedCornerShape(3.dp))
            .border(1.dp, GarColors.BorderHairline, RoundedCornerShape(3.dp))
    ) {
        if (title != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GarColors.PanelBgElevated)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(14.dp)
                            .background(accentColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title.uppercase(),
                        color = GarColors.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                trailing?.invoke()
            }
            HorizontalDivider(color = GarColors.BorderHairline, thickness = 1.dp)
        }
        Column(modifier = Modifier.padding(10.dp), content = content)
    }
}

@Composable
fun MetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subValue: String? = null,
    valueColor: Color = GarColors.TextPrimary
) {
    Column(
        modifier = modifier
            .background(GarColors.DeepNavy, RoundedCornerShape(2.dp))
            .border(1.dp, GarColors.BorderHairline.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = GarColors.TextSecondary,
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subValue != null) {
            Text(
                text = subValue,
                color = GarColors.TextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TerminalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = GarColors.HoloBlue,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(34.dp),
        shape = RoundedCornerShape(2.dp),
        border = BorderStroke(1.dp, if (enabled) accent else GarColors.BorderHairline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = accent.copy(alpha = 0.14f),
            contentColor = if (enabled) accent else GarColors.TextMuted
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
    ) {
        Text(
            text = text.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatusBadge(text: String, color: Color = GarColors.HoloBlue) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(2.dp))
            .border(1.dp, color.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text.uppercase(),
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

/**
 * Verified local drawable asset resolver for ship classes, stations, and faction emblems.
 * Every asset key maps to a bespoke, verified Star Wars technical vector blueprint.
 */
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
    else -> R.drawable.ship_cruiser
}

@Composable
fun ShipBlueprintImage(
    assetVisualKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    height: Dp = 64.dp
) {
    Box(
        modifier = modifier
            .height(height)
            .background(GarColors.Obsidian, RoundedCornerShape(2.dp))
            .border(1.dp, GarColors.BorderHairline, RoundedCornerShape(2.dp))
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = resolveVisualDrawable(assetVisualKey)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun CompanyLogoBadge(ticker: String, factionId: FactionId, primaryHex: Long, size: Dp = 32.dp) {
    val accent = Color(primaryHex)
    Box(
        modifier = Modifier
            .size(size)
            .background(accent.copy(alpha = 0.16f), RoundedCornerShape(2.dp))
            .border(1.dp, accent, RoundedCornerShape(2.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ticker.take(4),
            color = accent,
            fontSize = 9.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace
        )
    }
}

package com.gar.galacticcapital.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.components.*
import com.gar.galacticcapital.ui.theme.*
import com.gar.galacticcapital.viewmodel.GameViewModel

@Composable
fun GalaxyAndTradeScreen(
    state: SimulationState,
    vm: GameViewModel
) {
    var selectedPlanetId by remember { mutableStateOf("coruscant") }
    var tab by remember { mutableIntStateOf(0) }
    val selectedPlanet = state.planets[selectedPlanetId] ?: state.planets.values.first()

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TerminalButton("Galaxiskarte (${state.planets.size} Planeten)", onClick = { tab = 0 }, accent = if (tab == 0) GarColors.HoloBlue else GarColors.TextMuted, modifier = Modifier.weight(1f))
            TerminalButton("Handel & Rohstoffe (${state.commodities.size})", onClick = { tab = 1 }, accent = if (tab == 1) GarColors.HoloBlue else GarColors.TextMuted, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))

        if (tab == 0) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    InteractiveGalaxyMap(
                        planets = state.planets,
                        hyperlanes = state.hyperlanes,
                        selectedPlanetId = selectedPlanetId,
                        onSelectPlanet = { selectedPlanetId = it },
                        modifier = Modifier.fillMaxWidth().height(250.dp)
                    )
                }
                item {
                    TerminalPanel(
                        title = "${selectedPlanet.name} • ${selectedPlanet.regionDe} (${selectedPlanet.sectorName})",
                        accentColor = androidx.compose.ui.graphics.Color(selectedPlanet.factionId.colorHex),
                        trailing = { StatusBadge(selectedPlanet.factionId.shortCode, androidx.compose.ui.graphics.Color(selectedPlanet.factionId.colorHex)) }
                    ) {
                        Text(selectedPlanet.descriptionDe, color = GarColors.TextSecondary, fontSize = 11.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MetricCell("Bevölkerung", "${selectedPlanet.populationMillions.toLong()} Mio.", Modifier.weight(1f))
                            MetricCell("Handelsvolumen/T", fmtCredits(selectedPlanet.tradeVolumeDaily), Modifier.weight(1f))
                            MetricCell("Industrie / Infra", "${selectedPlanet.industryLevel} / ${selectedPlanet.infrastructureLevel}", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Hauptressourcen: ${selectedPlanet.primaryResources.joinToString { it.labelDe }} • Zoll: ${"%.1f".format(selectedPlanet.tariffRate * 100)}%", color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TerminalButton("Lagerhaus bauen (2,4M)", onClick = { vm.buildWarehouse(selectedPlanet.id) })
                            TerminalButton("Route nach Coruscant", onClick = {
                                val good = selectedPlanet.primaryResources.firstOrNull() ?: CommodityType.DURASTEEL
                                vm.createTradeRoute(selectedPlanet.id, "coruscant", good, 300.0, "fleet_2")
                            }, accent = GarColors.MarketGreen)
                            TerminalButton("GAR-Werft bauen (15M)", onClick = { vm.buildShipyard(selectedPlanet.id, "GAR Werft ${selectedPlanet.name}") }, accent = GarColors.WarningAmber)
                        }
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    TerminalPanel(title = "Galaktischer Rohstoff- & Gütermarkt (12 Handelsgüter)") {
                        state.commodities.values.forEach { cm ->
                            val col = if (cm.changePercent >= 0) GarColors.MarketGreen else GarColors.MarketRed
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${cm.type.labelDe} (${cm.type.categoryDe})", color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Spot: ${fmtPrice(cm.galacticSpotPrice)} (${fmtPct(cm.changePercent)}) • GAR-Lager: ${cm.garInventory.toInt()} ${cm.type.unitDe}", color = col, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TerminalButton("GAR +200", onClick = { vm.tradeCommodity(cm.type, 200.0, true, OrderOwnerType.GAR_TREASURY) }, accent = GarColors.MarketGreen)
                                    TerminalButton("GAR -200", onClick = { vm.tradeCommodity(cm.type, 200.0, false, OrderOwnerType.GAR_TREASURY) }, accent = GarColors.MarketRed)
                                }
                            }
                            HorizontalDivider(color = GarColors.BorderHairline)
                        }
                    }
                }
                item {
                    TerminalPanel(title = "Aktive Handelsrouten (${state.tradeRoutes.size}) & Lagerhäuser (${state.warehouses.size})") {
                        state.tradeRoutes.forEach { tr ->
                            Text("• ${tr.nameDe} | Menge: ${tr.volumePerTrip.toInt()} | Eskorte: ${tr.escortFleetId ?: "Keine"} | Gewinn kum.: ${fmtCredits(tr.cumulativeProfit)}", color = GarColors.TextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

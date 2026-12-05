package com.gar.galacticcapital.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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
fun FleetAndBattlesScreen(
    state: SimulationState,
    vm: GameViewModel
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Flottenbestand", "Werften & Bau", "Schiffsklassen (${state.shipClasses.size})", "Schiffsmarkt", "Schlachten & Radar")

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEachIndexed { idx, label ->
                TerminalButton(label, onClick = { tab = idx }, accent = if (tab == idx) GarColors.HoloBlue else GarColors.TextMuted)
            }
        }
        Spacer(Modifier.height(8.dp))

        when (tab) {
            0 -> {
                val playerShips = state.ships.values.filter { it.isPlayerControlled && it.status != ShipStatus.SCRAPPED }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(playerShips, key = { it.id }) { ship ->
                        val spec = state.shipClasses[ship.classId]
                        TerminalPanel(
                            title = "${ship.name} • ${ship.serialNumber}",
                            accentColor = when (ship.status) {
                                ShipStatus.ACTIVE -> GarColors.HoloBlue
                                ShipStatus.DAMAGED -> GarColors.WarningAmber
                                ShipStatus.DESTROYED -> GarColors.MarketRed
                                else -> GarColors.TextSecondary
                            },
                            trailing = { StatusBadge(ship.status.labelDe, if (ship.status == ShipStatus.ACTIVE) GarColors.MarketGreen else GarColors.WarningAmber) }
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                ShipBlueprintImage(spec?.assetVisualKey ?: "ship_cruiser", ship.name, modifier = Modifier.width(110.dp), height = 62.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${spec?.name ?: ship.classId} (${spec?.variant ?: ""})", color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Hersteller: ${ship.manufacturerName} • Baujahr: ${-ship.buildYear} VSY", color = GarColors.TextSecondary, fontSize = 10.sp)
                                    Text("Rumpf: ${(ship.hullCondition * 100).toInt()}% • Stufe ${ship.modernizationLevel} • Unterhalt/T: ${fmtCredits(ship.dailyUpkeep)}", color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    Text("Kommandant: ${ship.commanderName} • Marktwert: ${fmtCredits(ship.marketValue)}", color = GarColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                            if (ship.status != ShipStatus.DESTROYED) {
                                Spacer(Modifier.height(6.dp))
                                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (ship.hullCondition < 0.99) TerminalButton("Reparieren", onClick = { vm.repairShip(ship.id) }, accent = GarColors.MarketGreen)
                                    if (ship.modernizationLevel < 3) TerminalButton("Modernisieren", onClick = { vm.modernizeShip(ship.id) })
                                    TerminalButton(if (ship.status == ShipStatus.LEASED_OUT) "Leasing beenden" else "Verleasen", onClick = { vm.toggleLeaseShip(ship.id) }, accent = GarColors.HoloCyan)
                                    TerminalButton(if (ship.status == ShipStatus.MOTHBALLED) "Reaktivieren" else "Einmotten", onClick = { vm.toggleMothballShip(ship.id) }, accent = GarColors.WarningAmber)
                                    TerminalButton("Versichern", onClick = { vm.insureShip(ship.id) }, accent = GarColors.MarketGreen)
                                    TerminalButton("Verschrotten", onClick = { vm.scrapShip(ship.id) }, accent = GarColors.MarketRed)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                var selectedYardId by remember { mutableStateOf("sy_kdy_kuat") }
                var selectedClassId by remember { mutableStateOf("venator_mk1") }
                var customName by remember { mutableStateOf("RAS Resolute") }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        TerminalPanel(title = "Neubauauftrag vergeben (Eigenwerft oder externer Konzern)", accentColor = GarColors.WarningAmber) {
                            Text("Werft wählen:", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                state.shipyards.values.forEach { sy ->
                                    TerminalButton(
                                        "${sy.name.take(18)}${if (sy.isGarOwned) " [GAR]" else ""}",
                                        onClick = { selectedYardId = sy.id },
                                        accent = if (selectedYardId == sy.id) GarColors.HoloBlue else GarColors.TextMuted
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("Schiffsklasse:", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            val quickClasses = listOf("venator_mk1", "acclamator_1", "acclamator_2", "arquitens_light", "consular_c70", "victory_1", "cr90_corvette", "arc_170", "y_wing_btlb", "action_vi", "gr_75")
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                quickClasses.mapNotNull { state.shipClasses[it] }.forEach { sp ->
                                    TerminalButton(sp.name.take(18), onClick = { selectedClassId = sp.id }, accent = if (selectedClassId == sp.id) GarColors.WarningAmber else GarColors.TextMuted)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            val chosenSpec = state.shipClasses[selectedClassId]
                            if (chosenSpec != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ShipBlueprintImage(chosenSpec.assetVisualKey, chosenSpec.name, modifier = Modifier.width(100.dp), height = 56.dp)
                                    Column {
                                        Text("${chosenSpec.name} • Kosten ${fmtCredits(chosenSpec.baseCostCredits)} • ${chosenSpec.buildTimeDays} Tage", color = GarColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text("Bedarf (Eigenbau): ${chosenSpec.durasteelRequired.toInt()}t Durastahl, ${chosenSpec.reactorComponentsRequired.toInt()} Reakt., ${chosenSpec.electronicsRequired.toInt()} Elektr.", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = customName, onValueChange = { customName = it }, label = { Text("Schiffsname", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                                TerminalButton("BAU STARTEN", onClick = { vm.commissionShip(selectedYardId, selectedClassId, customName) }, accent = GarColors.MarketGreen)
                            }
                        }
                    }

                    item {
                        TerminalPanel(title = "Aktive Werft-Warteschlange (${state.buildOrders.size})") {
                            if (state.buildOrders.isEmpty()) {
                                Text("Keine laufenden Bauaufträge.", color = GarColors.TextMuted, fontSize = 11.sp)
                            } else {
                                state.buildOrders.forEach { bo ->
                                    val yard = state.shipyards[bo.shipyardId]
                                    Text("${bo.customShipName} @ ${yard?.name ?: bo.shipyardId} • ${bo.daysRemaining}/${bo.daysTotal} Tage • ${fmtCredits(bo.totalContractPrice)}", color = GarColors.TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }

                    item {
                        TerminalPanel(
                            title = "Galaktische Werften (${state.shipyards.size})",
                            trailing = { TerminalButton("Neue GAR-Werft (15M)", onClick = { vm.buildShipyard("corellia", "GAR Sektorwerft Corellia") }) }
                        ) {
                            state.shipyards.values.forEach { sy ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sy.name, color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Docks: ${sy.slipways} • Max ${sy.maxShipLengthMeters.toInt()}m • Qualität ${(sy.qualityRating * 100).toInt()}% • Wert ${fmtCredits(sy.marketValue)}", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    if (sy.isGarOwned) {
                                        TerminalButton("Erweitern (6,5M)", onClick = { vm.expandShipyard(sy.id) }, accent = GarColors.HoloBlue)
                                    } else {
                                        TerminalButton("Übernehmen", onClick = { vm.acquireShipyard(sy.id) }, accent = GarColors.WarningAmber)
                                    }
                                }
                                HorizontalDivider(color = GarColors.BorderHairline)
                            }
                        }
                    }
                }
            }

            2 -> {
                var filter by remember { mutableStateOf("") }
                val list = state.shipClasses.values.filter { filter.isBlank() || it.name.contains(filter, true) || it.category.labelDe.contains(filter, true) }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        OutlinedTextField(value = filter, onValueChange = { filter = it }, label = { Text("Schiffsklasse suchen (z.B. Venator, Acclamator, Providence, Y-Wing)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    items(list, key = { it.id }) { sp ->
                        TerminalPanel(title = "${sp.name} – ${sp.variant}") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                ShipBlueprintImage(sp.assetVisualKey, sp.name, modifier = Modifier.width(96.dp), height = 54.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${sp.category.labelDe} • ${sp.manufacturerName} • Ab ${-sp.availableFromYear} VSY", color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    Text("Länge ${sp.lengthMeters.toInt()}m • Kosten ${fmtCredits(sp.baseCostCredits)} • Feuerkraft ${sp.firepower.toInt()} / Schilde ${sp.shielding.toInt()}", color = GarColors.TextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    Text(sp.descriptionDe, color = GarColors.TextSecondary, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        TerminalPanel(title = "Galaktischer Schiffs- & Auktionsmarkt") {
                            state.shipAuctions.forEach { auc ->
                                val spec = state.shipClasses[auc.shipClassId]
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${auc.shipName} (${spec?.name ?: auc.shipClassId})", color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("Verkäufer: ${auc.sellerName} • Zustand ${(auc.condition * 100).toInt()}% • Preis ${fmtCredits(auc.askingPrice)}", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    TerminalButton("Kaufen", onClick = { vm.buyAuctionShip(auc.id) }, accent = GarColors.MarketGreen)
                                }
                                HorizontalDivider(color = GarColors.BorderHairline)
                            }
                        }
                    }
                }
            }

            4 -> {
                var battleName by remember { mutableStateOf("Operation Geonosis-Sektor") }
                var selectedPlanetId by remember { mutableStateOf("geonosis") }
                var selectedDomain by remember { mutableStateOf(BattleDomain.COMBINED) }
                var attackerFleetId by remember { mutableStateOf("fleet_1") }
                var defenderFleetId by remember { mutableStateOf("fleet_cis_1") }

                val attCount = state.fleets[attackerFleetId]?.shipIds?.size ?: 0
                val defCount = state.fleets[defenderFleetId]?.shipIds?.size ?: 0

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        TerminalPanel(title = "Schlachteneditor & Taktisches Radar", accentColor = GarColors.RepublicRed) {
                            TacticalBattleRadar(attCount, defCount, modifier = Modifier.fillMaxWidth().height(155.dp))
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = battleName, onValueChange = { battleName = it }, label = { Text("Operationsname", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                BattleDomain.entries.forEach { d ->
                                    TerminalButton(d.labelDe, onClick = { selectedDomain = d }, accent = if (selectedDomain == d) GarColors.RepublicRed else GarColors.TextMuted, modifier = Modifier.weight(1f))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("Zielplanet:", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("geonosis", "raxus", "christophsis", "mygeeto", "felucia", "mustafar", "cato_neimoidia", "serenno").mapNotNull { state.planets[it] }.forEach { pl ->
                                    TerminalButton("${pl.name} (${pl.factionId.shortCode})", onClick = { selectedPlanetId = pl.id }, accent = if (selectedPlanetId == pl.id) GarColors.HoloBlue else GarColors.TextMuted)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TerminalButton("AUTO-SIMULATION", onClick = { vm.resolveBattle(battleName, selectedPlanetId, selectedDomain, attackerFleetId, defenderFleetId, null) }, accent = GarColors.RepublicRed, modifier = Modifier.weight(1f))
                                TerminalButton("MANUELL: GAR-SIEG", onClick = { vm.resolveBattle(battleName, selectedPlanetId, selectedDomain, attackerFleetId, defenderFleetId, BattleOutcome.ATTACKER_VICTORY) }, accent = GarColors.MarketGreen)
                                TerminalButton("MANUELL: RÜCKZUG", onClick = { vm.resolveBattle(battleName, selectedPlanetId, selectedDomain, attackerFleetId, defenderFleetId, BattleOutcome.TACTICAL_RETREAT) }, accent = GarColors.WarningAmber)
                            }
                        }
                    }

                    item {
                        TerminalPanel(title = "Militärische & Wirtschaftliche Nachberichte (${state.battles.size})") {
                            if (state.battles.isEmpty()) {
                                Text("Noch keine abgeschlossenen Gefechte.", color = GarColors.TextMuted, fontSize = 11.sp)
                            } else {
                                state.battles.reversed().forEach { b ->
                                    Text("[${b.dateFormatted}] ${b.nameDe} – ${b.outcome.labelDe}", color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(b.summaryDe, color = GarColors.TextSecondary, fontSize = 10.sp)
                                    HorizontalDivider(color = GarColors.BorderHairline, modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

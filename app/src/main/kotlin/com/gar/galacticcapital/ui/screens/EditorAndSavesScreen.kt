package com.gar.galacticcapital.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.data.SaveSlotEntity
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.components.*
import com.gar.galacticcapital.ui.theme.*
import com.gar.galacticcapital.viewmodel.GameViewModel

@Composable
fun EditorAndSavesScreen(
    state: SimulationState,
    saveSlots: List<SaveSlotEntity>,
    vm: GameViewModel
) {
    var tab by remember { mutableIntStateOf(0) }
    val clipboard = LocalClipboardManager.current

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TerminalButton("Welteditor & Oberkommando", onClick = { tab = 0 }, accent = if (tab == 0) GarColors.WarningAmber else GarColors.TextMuted, modifier = Modifier.weight(1f))
            TerminalButton("Spielstände & Import/Export", onClick = { tab = 1 }, accent = if (tab == 1) GarColors.HoloBlue else GarColors.TextMuted, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))

        if (tab == 0) {
            var targetTicker by remember { mutableStateOf("GAR") }
            var newPriceText by remember { mutableStateOf("120.0") }
            var spawnClassId by remember { mutableStateOf("venator_mk1") }
            var spawnName by remember { mutableStateOf("RAS Negotiator") }
            var crisisTitle by remember { mutableStateOf("Muunilinst-Kreditklemme") }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    TerminalPanel(
                        title = "Oberkommando-Modus & Simulationsparameter",
                        accentColor = GarColors.WarningAmber,
                        trailing = {
                            TerminalButton(
                                if (state.gameMode == GameMode.SANDBOX) "SANDBOX AKTIV" else "SANDBOX AKTIVIEREN",
                                onClick = { vm.toggleSandbox() },
                                accent = GarColors.WarningAmber
                            )
                        }
                    ) {
                        Text("Alle direkten Eingriffe werden lückenlos im Audit-Protokoll sowie in der Buchhaltung als Editor-Buchung markiert.", color = GarColors.TextSecondary, fontSize = 10.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TerminalButton("GAR Cash +10 Mio.", onClick = { vm.editorAdjustGarCash(10_000_000.0) }, accent = GarColors.MarketGreen)
                            TerminalButton("Privat Cash +5 Mio.", onClick = { vm.editorAdjustPrivateCash(5_000_000.0) }, accent = GarColors.HoloCyan)
                            TerminalButton("Zeit +30 Tage", onClick = { vm.editorAdvanceDays(30) })
                            TerminalButton("Zeit +360 Tage (1J)", onClick = { vm.editorAdvanceDays(360) }, accent = GarColors.WarningAmber)
                        }
                    }
                }

                item {
                    TerminalPanel(title = "Börsenkurs & Unternehmen bearbeiten") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = targetTicker, onValueChange = { targetTicker = it.uppercase() }, label = { Text("Ticker", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.width(90.dp))
                            OutlinedTextField(value = newPriceText, onValueChange = { newPriceText = it }, label = { Text("Neuer Kurs (Cr)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                            TerminalButton("Setzen", onClick = {
                                val comp = state.companies.values.find { it.ticker.equals(targetTicker, true) }
                                val p = newPriceText.toDoubleOrNull()
                                if (comp != null && p != null) vm.editorSetCompany(comp.id, p, null)
                            }, accent = GarColors.WarningAmber)
                        }
                    }
                }

                item {
                    TerminalPanel(title = "Schiff direkt in Dienst stellen & Wirtschaftskrise") {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("venator_mk1", "victory_1", "acclamator_1", "providence_carrier", "lucrehulk_battleship", "mandator_2").forEach { cid ->
                                TerminalButton(cid, onClick = { spawnClassId = cid }, accent = if (spawnClassId == cid) GarColors.HoloBlue else GarColors.TextMuted)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = spawnName, onValueChange = { spawnName = it }, label = { Text("Schiffsname", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                            TerminalButton("Erzeugen", onClick = { vm.editorSpawnShip(spawnClassId, spawnName) }, accent = GarColors.MarketGreen)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = crisisTitle, onValueChange = { crisisTitle = it }, label = { Text("Wirtschaftskrise auslösen", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                            TerminalButton("Auslösen", onClick = { vm.editorTriggerCrisis(crisisTitle, 0.22) }, accent = GarColors.MarketRed)
                        }
                    }
                }

                item {
                    TerminalPanel(title = "Editor-Audit-Protokoll (${state.editorAuditLog.size} Eingriffe)") {
                        if (state.editorAuditLog.isEmpty()) {
                            Text("Keine Editor-Eingriffe protokolliert (reine Simulation).", color = GarColors.MarketGreen, fontSize = 11.sp)
                        } else {
                            state.editorAuditLog.take(25).forEach { e ->
                                Text("[${e.dateFormatted}] ${e.targetDe}: ${e.changeSummaryDe}", color = GarColors.WarningAmber, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        } else {
            var newSlotName by remember { mutableStateOf("GAR Kampagne 22 VSY") }
            var garCashText by remember { mutableStateOf("20000000") }
            var privCashText by remember { mutableStateOf("10000000") }
            var importJsonText by remember { mutableStateOf("") }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    TerminalPanel(title = "Aktiver Spielstand & Hintergrundfortschritt") {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TerminalButton("Jetzt speichern", onClick = { vm.saveCurrentSlot() }, accent = GarColors.MarketGreen)
                            TerminalButton(
                                if (state.allowOfflineProgression) "Offline-Fortschritt: EIN" else "Offline-Fortschritt: AUS",
                                onClick = { vm.toggleOfflineProgression() },
                                accent = if (state.allowOfflineProgression) GarColors.HoloBlue else GarColors.TextMuted
                            )
                            TerminalButton("JSON kopieren (Export)", onClick = {
                                val raw = vm.exportSaveJson()
                                clipboard.setText(AnnotatedString(raw))
                            }, accent = GarColors.HoloCyan)
                        }
                    }
                }

                item {
                    TerminalPanel(title = "Neue Kampagne konfigurieren (Startjahr 22 VSY)") {
                        OutlinedTextField(value = newSlotName, onValueChange = { newSlotName = it }, label = { Text("Kampagnenname", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(value = garCashText, onValueChange = { garCashText = it.filter { c -> c.isDigit() } }, label = { Text("GAR-Liquidität (Cr)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = privCashText, onValueChange = { privCashText = it.filter { c -> c.isDigit() } }, label = { Text("Privatkapital (Cr)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(6.dp))
                        TerminalButton("NEUE KAMPAGNE STARTEN", onClick = {
                            val cfg = StartConfiguration(
                                garInitialLiquidity = garCashText.toDoubleOrNull() ?: 20_000_000.0,
                                privateInitialCash = privCashText.toDoubleOrNull() ?: 10_000_000.0,
                                randomSeed = System.currentTimeMillis()
                            )
                            vm.createNewCampaign(cfg, newSlotName)
                        }, accent = GarColors.RepublicRed)
                    }
                }

                item {
                    TerminalPanel(title = "Gespeicherte Spielstände (Room DB: ${saveSlots.size})") {
                        saveSlots.forEach { slot ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${slot.slotName} • ${slot.galacticDateLabel}", color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("GAR MCap ${fmtCredits(slot.garMarketCap)} • Privat ${fmtCredits(slot.personalNetWorth)} • ${slot.activeShipsCount} Schiffe", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TerminalButton("Laden", onClick = { vm.loadSlot(slot.slotId) }, accent = GarColors.HoloBlue)
                                    TerminalButton("X", onClick = { vm.deleteSlot(slot.slotId) }, accent = GarColors.MarketRed)
                                }
                            }
                            HorizontalDivider(color = GarColors.BorderHairline)
                        }
                    }
                }

                item {
                    TerminalPanel(title = "Vollständigen Spielstand aus JSON importieren") {
                        OutlinedTextField(value = importJsonText, onValueChange = { importJsonText = it }, label = { Text("Exportiertes JSON hier einfügen", fontSize = 10.sp) }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(4.dp))
                        TerminalButton("IMPORTIEREN", onClick = {
                            if (importJsonText.isNotBlank()) {
                                vm.importSaveJson(importJsonText)
                                importJsonText = ""
                            }
                        }, accent = GarColors.MarketGreen)
                    }
                }
            }
        }
    }
}

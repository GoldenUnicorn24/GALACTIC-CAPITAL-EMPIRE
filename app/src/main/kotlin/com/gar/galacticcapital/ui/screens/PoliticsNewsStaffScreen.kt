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
fun PoliticsNewsStaffScreen(
    state: SimulationState,
    vm: GameViewModel
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("KI-Führungsstab (9)", "Nachrichten & Berichte", "Senat & Forschung", "KI-Investoren (${state.aiInvestors.size})")

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEachIndexed { idx, label ->
                TerminalButton(label, onClick = { tab = idx }, accent = if (tab == idx) GarColors.HoloBlue else GarColors.TextMuted)
            }
        }
        Spacer(Modifier.height(8.dp))

        when (tab) {
            0 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.staffRecommendations.any { !it.isExecuted }) {
                        item {
                            TerminalPanel(title = "Aktuelle Stabsempfehlungen (Validierte Engine-Befehle)", accentColor = GarColors.WarningAmber) {
                                state.staffRecommendations.filter { !it.isExecuted }.forEach { rec ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${rec.role.titleDe}: ${rec.headlineDe}", color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text(rec.analysisDe, color = GarColors.TextSecondary, fontSize = 10.sp)
                                        }
                                        TerminalButton(rec.proposedActionLabelDe, onClick = { vm.executeStaffRec(rec.id) }, accent = GarColors.MarketGreen)
                                    }
                                    HorizontalDivider(color = GarColors.BorderHairline)
                                }
                            }
                        }
                    }
                    items(state.staff, key = { it.role.name }) { advisor ->
                        TerminalPanel(
                            title = "${advisor.role.titleDe} • ${advisor.name}",
                            trailing = {
                                TerminalButton(
                                    if (advisor.delegatedAuthorityEnabled) "Vollmacht: EIN" else "Vollmacht: AUS",
                                    onClick = { vm.toggleStaffDelegation(advisor.role) },
                                    accent = if (advisor.delegatedAuthorityEnabled) GarColors.MarketGreen else GarColors.TextMuted
                                )
                            }
                        ) {
                            Text(advisor.lastBriefingDe, color = GarColors.TextPrimary, fontSize = 11.sp)
                            Spacer(Modifier.height(4.dp))
                            Text("Loyalität: ${(advisor.loyalty * 100).toInt()}% • Kompetenz: ${(advisor.competence * 100).toInt()}% • Limit: ${fmtCredits(advisor.delegationBudgetLimit)}", color = GarColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            1 -> {
                var title by remember { mutableStateOf("") }
                var body by remember { mutableStateOf("") }
                var category by remember { mutableStateOf(NewsCategory.PRESS_RELEASE) }
                var visibility by remember { mutableStateOf(VisibilityLevel.PUBLIC) }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        TerminalPanel(title = "Eigene Mitteilung / Bericht verfassen & veröffentlichen", accentColor = GarColors.HoloCyan) {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                NewsCategory.entries.forEach { cat ->
                                    TerminalButton(cat.labelDe, onClick = { category = cat }, accent = if (category == cat) GarColors.HoloBlue else GarColors.TextMuted)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                VisibilityLevel.entries.forEach { vis ->
                                    TerminalButton(vis.labelDe, onClick = { visibility = vis }, accent = if (visibility == vis) GarColors.WarningAmber else GarColors.TextMuted)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Überschrift (z.B. GAR meldet Rekordgewinn)", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(4.dp))
                            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Berichtstext (wird von KI nach Inhalt & Glaubwürdigkeit bewertet)", fontSize = 10.sp) }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            TerminalButton("VERÖFFENTLICHEN", onClick = {
                                if (title.isNotBlank()) {
                                    vm.publishReport(title, body, category, visibility, listOf("gar", "kdy"))
                                    title = ""
                                    body = ""
                                }
                            }, accent = GarColors.MarketGreen)
                        }
                    }

                    items(state.news.take(30), key = { it.id }) { art ->
                        TerminalPanel(
                            title = "${art.category.labelDe} • ${art.dateFormatted}",
                            trailing = { StatusBadge(art.visibility.labelDe, if (art.visibility == VisibilityLevel.PUBLIC) GarColors.HoloBlue else GarColors.WarningAmber) }
                        ) {
                            Text(art.titleDe, color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(art.bodyDe, color = GarColors.TextSecondary, fontSize = 11.sp)
                            Spacer(Modifier.height(4.dp))
                            Text("KI-Bewertung: ${art.aiEvaluationDe}", color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }

            2 -> {
                var billTitle by remember { mutableStateOf("Sonderkredit Flottenmodernisierung") }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        TerminalPanel(title = "Galaktischer Senat • Republik-Stabilität ${(state.republicStability * 100).toInt()}%", accentColor = GarColors.RepublicRed) {
                            state.politicalFactions.forEach { pf ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${pf.nameDe} (${pf.seats} Sitze)", color = GarColors.TextPrimary, fontSize = 11.sp)
                                    Text("GAR-Support ${(pf.supportForGar * 100).toInt()}%", color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(value = billTitle, onValueChange = { billTitle = it }, label = { Text("Gesetzesantrag", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                                TerminalButton("Einreichen (+10M)", onClick = { vm.proposeBill(billTitle, "Antrag des Oberbefehlshabers auf Flottenfinanzierung.", "Rüstung", 10_000_000.0, 0.0) }, accent = GarColors.HoloBlue)
                            }
                            Spacer(Modifier.height(6.dp))
                            TerminalButton("Senatskonsultation (1 Mio. Cr)", onClick = { vm.lobbySenate(1_000_000.0) }, accent = GarColors.WarningAmber)
                        }
                    }
                    item {
                        TerminalPanel(title = "Gesetzesvorhaben & Abstimmungen") {
                            state.senateBills.reversed().forEach { bill ->
                                Text("${bill.titleDe} [${bill.status.labelDe}] • Ja: ${bill.votesFor} / Nein: ${bill.votesAgainst}", color = GarColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(bill.descriptionDe, color = GarColors.TextSecondary, fontSize = 10.sp)
                                HorizontalDivider(color = GarColors.BorderHairline, modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                    item {
                        TerminalPanel(title = "GAR Research • Forschungsprojekte") {
                            state.researchProjects.forEach { rp ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rp.nameDe, color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${rp.domainDe} • Kosten ${fmtCredits(rp.costCredits)} • Fortschritt ${rp.daysProgress}/${rp.daysTotal} Tage", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    when {
                                        rp.isCompleted -> StatusBadge("ABGESCHLOSSEN", GarColors.MarketGreen)
                                        rp.isStarted -> StatusBadge("LÄUFT", GarColors.HoloBlue)
                                        else -> TerminalButton("Starten", onClick = { vm.startResearch(rp.id) }, accent = GarColors.MarketGreen)
                                    }
                                }
                                HorizontalDivider(color = GarColors.BorderHairline)
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.shareholderMeetings.isNotEmpty()) {
                        item {
                            TerminalPanel(title = "Hauptversammlungen & Aktionärsabstimmungen", accentColor = GarColors.WarningAmber) {
                                state.shareholderMeetings.reversed().forEach { agm ->
                                    Text("${agm.resolutionTitleDe} (Antrag: ${agm.requestedByInvestorName})", color = GarColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("Status: ${agm.outcomeDe}", color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    if (!agm.isConcluded) {
                                        Spacer(Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TerminalButton("ZUSTIMMEN (${"%.0f".format(state.playerOwnershipOfGarPercent())}%)", onClick = { vm.voteMeeting(agm.id, true) }, accent = GarColors.MarketGreen)
                                            TerminalButton("ABLEHNEN", onClick = { vm.voteMeeting(agm.id, false) }, accent = GarColors.MarketRed)
                                        }
                                    }
                                    HorizontalDivider(color = GarColors.BorderHairline, modifier = Modifier.padding(vertical = 4.dp))
                                }
                            }
                        }
                    }
                    items(state.aiInvestors.values.sortedByDescending { it.cash }.take(40), key = { it.id }) { inv ->
                        TerminalPanel(
                            title = "${inv.name} • ${inv.strategy.labelDe}",
                            trailing = { StatusBadge(inv.factionId.shortCode, androidx.compose.ui.graphics.Color(inv.factionId.colorHex)) }
                        ) {
                            Text("Bargeld: ${fmtCredits(inv.cash)} • GAR-Aktien: ${inv.holdings["gar"] ?: 0L} • Vertrauen: ${(inv.trustInPlayer * 100).toInt()}%", color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            Text("Ziel: ${inv.goalDe} • Interesse: ${inv.politicalInterestDe}", color = GarColors.TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

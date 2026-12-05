package com.gar.galacticcapital.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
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
import com.gar.galacticcapital.ui.navigation.AppNavigator
import com.gar.galacticcapital.ui.navigation.AppRoute
import com.gar.galacticcapital.ui.theme.*
import com.gar.galacticcapital.viewmodel.GameViewModel

/**
 * Tab 5: Mehr – Clean grouped menu separating daily command features from Editor/Sandbox.
 */
@Composable
fun MoreHubScreen(state: SimulationState, saveSlots: List<SaveSlotEntity>, navigator: AppNavigator) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SectionHeading("Kommunikation, Politik & Stab") }
        item { NavListRow("Nachrichten & Berichte", "HoloNet-Feed & eigener Berichtseditor mit KI-Bewertung", Icons.Default.Newspaper, onClick = { navigator.navigate(AppRoute.NewsAndReports) }, badgeText = "${state.news.size}") }
        item { NavListRow("KI-Führungsstab (9 Berater)", "Live-Briefings, Empfehlungen, Vollmachten & optionaler KI-Chat", Icons.Default.Groups, onClick = { navigator.navigate(AppRoute.CommandStaff) }, accent = GarColors.HoloCyan) }
        item { NavListRow("Aktionäre & Hauptversammlungen", "${state.aiInvestors.size} Großinvestoren • Abstimmungen", Icons.Default.HowToVote, onClick = { navigator.navigate(AppRoute.Shareholders) }, accent = GarColors.WarningAmber) }
        item { NavListRow("Galaktischer Senat & Forschung", "Stabilität ${(state.republicStability * 100).toInt()}% • ${state.researchProjects.size} Forschungsprojekte", Icons.Default.Gavel, onClick = { navigator.navigate(AppRoute.SenateAndResearch) }, accent = GarColors.RepublicRed) }
        item { NavListRow("Galaktische Chronik", "Vollständige Ereignishistorie seit 22 VSY", Icons.Default.History, onClick = { navigator.navigate(AppRoute.Chronicle) }) }

        item { Spacer(Modifier.height(6.dp)); SectionHeading("Spielverwaltung & Einstellungen") }
        item { NavListRow("Spielstände & Neue Kampagne", "${saveSlots.size} Spielstände • JSON Import/Export", Icons.Default.Save, onClick = { navigator.navigate(AppRoute.SavesAndCampaign) }, accent = GarColors.MarketGreen) }
        item { NavListRow("Einstellungen", "Offline-Fortschritt & optionaler externer LLM-Endpunkt", Icons.Default.Settings, onClick = { navigator.navigate(AppRoute.Settings) }) }

        item { Spacer(Modifier.height(6.dp)); SectionHeading("Sandbox & Oberkommando-Editor") }
        item {
            NavListRow(
                title = "Welteditor & Sandbox-Modus",
                subtitle = "Direkte Eingriffe mit vollständigem Audit-Protokoll (${state.gameMode.labelDe})",
                icon = Icons.Default.Tune,
                onClick = { navigator.navigate(AppRoute.WorldEditor) },
                accent = GarColors.WarningAmber,
                badgeText = if (state.gameMode == GameMode.SANDBOX) "SANDBOX" else null
            )
        }
    }
}

@Composable
fun NewsAndReportsSubScreen(state: SimulationState, vm: GameViewModel) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(NewsCategory.PRESS_RELEASE) }
    var visibility by remember { mutableStateOf(VisibilityLevel.PUBLIC) }
    var showComposer by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Bericht oder Mitteilung verfassen", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                    IconButton(onClick = { showComposer = !showComposer }, modifier = Modifier.size(48.dp)) {
                        Icon(if (showComposer) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                    }
                }
                if (showComposer) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Überschrift (z.B. GAR meldet Rekordgewinn)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Berichtstext (wird von KI-Anlegern ausgewertet)") }, minLines = 2, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text("Kategorie: ${category.labelDe}", style = MaterialTheme.typography.labelMedium, color = GarColors.TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(NewsCategory.PRESS_RELEASE, NewsCategory.QUARTERLY_REPORT, NewsCategory.AD_HOC).forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.labelDe.take(12), fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VisibilityLevel.entries.forEach { vis ->
                            FilterChip(selected = visibility == vis, onClick = { visibility = vis }, label = { Text(vis.labelDe.take(9), fontSize = 11.sp) }, modifier = Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    PrimaryActionButton(
                        text = "Veröffentlichen",
                        onClick = {
                            if (title.isNotBlank()) {
                                vm.publishReport(title, body, category, visibility, listOf("gar", "kdy"))
                                title = ""
                                body = ""
                            }
                        },
                        enabled = title.isNotBlank(),
                        containerColor = GarColors.MarketGreen,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        item { SectionHeading("HoloNet-Nachrichtenfeed (${state.news.size})") }
        items(state.news.take(40), key = { it.id }) { art ->
            SurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatusPill(art.category.labelDe, GarColors.HoloBlue)
                    StatusPill(art.visibility.labelDe, if (art.visibility == VisibilityLevel.PUBLIC) GarColors.MarketGreen else GarColors.WarningAmber)
                }
                Spacer(Modifier.height(6.dp))
                Text(art.titleDe, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(art.bodyDe, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                Spacer(Modifier.height(6.dp))
                Text("${art.dateFormatted} • ${art.aiEvaluationDe}", style = MaterialTheme.typography.labelSmall, color = GarColors.HoloCyan)
            }
        }
    }
}

@Composable
fun CommandStaffSubScreen(
    state: SimulationState,
    llmReply: String?,
    llmLoading: Boolean,
    vm: GameViewModel
) {
    var selectedRole by remember { mutableStateOf(StaffRole.CFO) }
    var question by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.staffRecommendations.any { !it.isExecuted }) {
            item { SectionHeading("Offene Stabsempfehlungen") }
            items(state.staffRecommendations.filter { !it.isExecuted }, key = { it.id }) { rec ->
                SurfaceCard(containerColor = GarColors.PanelBgElevated) {
                    Text("${rec.role.titleDe}: ${rec.headlineDe}", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                    Text(rec.analysisDe, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    PrimaryActionButton(rec.proposedActionLabelDe, onClick = { vm.executeStaffRec(rec.id) }, containerColor = GarColors.MarketGreen, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Advisor consultation (Offline + Optional LLM)
        item {
            SurfaceCard {
                Text("Berater konsultieren (${selectedRole.titleDe})", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = question, onValueChange = { question = it }, placeholder = { Text("Frage an ${selectedRole.defaultName} stellen...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                PrimaryActionButton(
                    text = if (llmLoading) "Wird ausgewertet..." else "Anfrage senden",
                    onClick = { vm.askLlmAdvisor(selectedRole, question); question = "" },
                    enabled = !llmLoading && question.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (llmReply != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(llmReply, style = MaterialTheme.typography.bodySmall, color = GarColors.HoloCyan)
                }
            }
        }

        item { SectionHeading("Ihr Führungsstab (${state.staff.size})") }
        items(state.staff, key = { it.role.name }) { adv ->
            SurfaceCard(onClick = { selectedRole = adv.role }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(adv.role.titleDe, style = MaterialTheme.typography.titleSmall, color = GarColors.HoloBlue)
                        Text(adv.name, style = MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
                    }
                    Switch(checked = adv.delegatedAuthorityEnabled, onCheckedChange = { vm.toggleStaffDelegation(adv.role) })
                }
                Spacer(Modifier.height(6.dp))
                Text(adv.lastBriefingDe, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
            }
        }
    }
}

@Composable
fun ShareholdersSubScreen(state: SimulationState, vm: GameViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.shareholderMeetings.isNotEmpty()) {
            item { SectionHeading("Hauptversammlungen") }
            items(state.shareholderMeetings.reversed(), key = { it.id }) { agm ->
                SurfaceCard(containerColor = GarColors.PanelBgElevated) {
                    Text(agm.resolutionTitleDe, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                    Text("Antragsteller: ${agm.requestedByInvestorName} • Status: ${agm.outcomeDe}", style = MaterialTheme.typography.bodySmall, color = GarColors.HoloBlue)
                    if (!agm.isConcluded) {
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryActionButton("Zustimmen", onClick = { vm.voteMeeting(agm.id, true) }, containerColor = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                            SecondaryActionButton("Ablehnen", onClick = { vm.voteMeeting(agm.id, false) }, accent = GarColors.MarketRed, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        item { SectionHeading("Top-Großinvestoren (${state.aiInvestors.size} gesamt)") }
        items(state.aiInvestors.values.sortedByDescending { it.cash }.take(40), key = { it.id }) { inv ->
            SurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(inv.name, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("${inv.strategy.labelDe} • Vertrauen ${(inv.trustInPlayer * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    }
                    StatusPill(inv.factionId.shortCode, androidx.compose.ui.graphics.Color(inv.factionId.colorHex))
                }
                Spacer(Modifier.height(4.dp))
                Text("Kapital: ${fmtCredits(inv.cash)} • GAR-Aktien: ${inv.holdings["gar"] ?: 0L}", style = MaterialTheme.typography.labelSmall, color = GarColors.HoloBlue)
            }
        }
    }
}

@Composable
fun SenateAndResearchSubScreen(state: SimulationState, vm: GameViewModel) {
    var billTitle by remember { mutableStateOf("Sonderkredit Flottenmodernisierung") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SurfaceCard {
                Text("Galaktischer Senat", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Text("Stabilität: ${(state.republicStability * 100).toInt()}% • GAR-Zustimmung: ${(state.senateApprovalForGar * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = GarColors.HoloBlue)
                Spacer(Modifier.height(8.dp))
                state.politicalFactions.forEach { pf ->
                    Text("• ${pf.nameDe} (${pf.seats} Sitze): ${(pf.supportForGar * 100).toInt()}% GAR-Support", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = billTitle, onValueChange = { billTitle = it }, label = { Text("Gesetzesantrag") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryActionButton("Antrag (+10M)", onClick = { vm.proposeBill(billTitle, "Finanzierungsantrag der GAR.", "Rüstung", 10_000_000.0, 0.0) }, modifier = Modifier.weight(1f))
                    SecondaryActionButton("Lobbying (1M)", onClick = { vm.lobbySenate(1_000_000.0) }, accent = GarColors.WarningAmber, modifier = Modifier.weight(1f))
                }
            }
        }
        item { SectionHeading("Forschungsprojekte (${state.researchProjects.size})") }
        items(state.researchProjects, key = { it.id }) { rp ->
            SurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rp.nameDe, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("${rp.domainDe} • ${fmtCredits(rp.costCredits)} • ${rp.daysProgress}/${rp.daysTotal} Tage", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    }
                    when {
                        rp.isCompleted -> StatusPill("Fertig", GarColors.MarketGreen)
                        rp.isStarted -> StatusPill("Läuft", GarColors.HoloBlue)
                        else -> PrimaryActionButton("Starten", onClick = { vm.startResearch(rp.id) }, containerColor = GarColors.MarketGreen)
                    }
                }
            }
        }
    }
}

@Composable
fun ChronicleSubScreen(state: SimulationState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(state.chronicle.reversed(), key = { it.id }) { ev ->
            SurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatusPill(ev.categoryDe, GarColors.HoloBlue)
                    Text(ev.dateFormatted, style = MaterialTheme.typography.labelSmall, color = GarColors.TextMuted)
                }
                Spacer(Modifier.height(6.dp))
                Text(ev.headlineDe, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                Text(ev.detailDe, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
            }
        }
    }
}

@Composable
fun SavesAndCampaignSubScreen(state: SimulationState, saveSlots: List<SaveSlotEntity>, vm: GameViewModel) {
    val clipboard = LocalClipboardManager.current
    var newName by remember { mutableStateOf("GAR Kampagne 22 VSY") }
    var garCash by remember { mutableStateOf("20000000") }
    var privCash by remember { mutableStateOf("10000000") }
    var importJson by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SurfaceCard {
                Text("Aktiver Spielstand: ${state.saveSlotName}", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryActionButton("Jetzt speichern", onClick = { vm.saveCurrentSlot() }, containerColor = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                    SecondaryActionButton("JSON kopieren", onClick = { clipboard.setText(AnnotatedString(vm.exportSaveJson())) }, modifier = Modifier.weight(1f))
                }
            }
        }
        item { SectionHeading("Gespeicherte Spielstände (${saveSlots.size})") }
        items(saveSlots, key = { it.slotId }) { slot ->
            SurfaceCard {
                Text("${slot.slotName} • ${slot.galacticDateLabel}", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                Text("GAR MCap ${fmtCredits(slot.garMarketCap)} • Privat ${fmtCredits(slot.personalNetWorth)}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryActionButton("Laden", onClick = { vm.loadSlot(slot.slotId) }, modifier = Modifier.weight(1f))
                    SecondaryActionButton("Löschen", onClick = { vm.deleteSlot(slot.slotId) }, accent = GarColors.MarketRed)
                }
            }
        }
        item {
            SurfaceCard {
                Text("Neue Kampagne starten (22 VSY)", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Kampagnenname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = garCash, onValueChange = { garCash = it.filter { c -> c.isDigit() } }, label = { Text("GAR-Kasse") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = privCash, onValueChange = { privCash = it.filter { c -> c.isDigit() } }, label = { Text("Privatkapital") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                PrimaryActionButton("Neue Kampagne erstellen", onClick = {
                    vm.createNewCampaign(StartConfiguration(garInitialLiquidity = garCash.toDoubleOrNull() ?: 20_000_000.0, privateInitialCash = privCash.toDoubleOrNull() ?: 10_000_000.0, randomSeed = System.currentTimeMillis()), newName)
                }, containerColor = GarColors.RepublicRed, contentColor = GarColors.TextPrimary, modifier = Modifier.fillMaxWidth())
            }
        }
        item {
            SurfaceCard {
                Text("Spielstand aus JSON importieren", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = importJson, onValueChange = { importJson = it }, placeholder = { Text("JSON einfügen...") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                SecondaryActionButton("Importieren", onClick = { if (importJson.isNotBlank()) { vm.importSaveJson(importJson); importJson = "" } }, accent = GarColors.MarketGreen, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun WorldEditorSubScreen(state: SimulationState, vm: GameViewModel) {
    var ticker by remember { mutableStateOf("GAR") }
    var price by remember { mutableStateOf("120.0") }
    var shipName by remember { mutableStateOf("RAS Negotiator") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SurfaceCard(containerColor = GarColors.RepublicRedSoft) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Oberkommando-Sandbox", style = MaterialTheme.typography.titleMedium, color = GarColors.WarningAmber)
                        Text("Alle direkten Eingriffe werden getrennt im Audit-Protokoll & Buchungsjournal markiert.", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    }
                    Switch(checked = state.gameMode == GameMode.SANDBOX, onCheckedChange = { vm.toggleSandbox() })
                }
            }
        }
        item {
            SurfaceCard {
                Text("Direkt-Eingriffe (Protokolliert)", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryActionButton("GAR +10 Mio.", onClick = { vm.editorAdjustGarCash(10_000_000.0) }, accent = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                        SecondaryActionButton("Privat +5 Mio.", onClick = { vm.editorAdjustPrivateCash(5_000_000.0) }, accent = GarColors.HoloCyan, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryActionButton("Zeit +30 Tage", onClick = { vm.editorAdvanceDays(30) }, modifier = Modifier.weight(1f))
                        SecondaryActionButton("Krise auslösen", onClick = { vm.editorTriggerCrisis("Muunilinst-Kreditklemme", 0.20) }, accent = GarColors.MarketRed, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            SurfaceCard {
                Text("Aktienkurs oder Venator setzen", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ticker, onValueChange = { ticker = it.uppercase() }, label = { Text("Ticker") }, singleLine = true, modifier = Modifier.width(100.dp))
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Kurs (Cr)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                SecondaryActionButton("Kurs setzen", onClick = {
                    val comp = state.companies.values.find { it.ticker.equals(ticker, true) }
                    val p = price.toDoubleOrNull()
                    if (comp != null && p != null) vm.editorSetCompany(comp.id, p, null)
                }, accent = GarColors.WarningAmber, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = shipName, onValueChange = { shipName = it }, label = { Text("Venator-Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                PrimaryActionButton("Venator direkt in Dienst stellen", onClick = { vm.editorSpawnShip("venator_mk1", shipName) }, containerColor = GarColors.MarketGreen, modifier = Modifier.fillMaxWidth())
            }
        }
        item { SectionHeading("Audit-Protokoll (${state.editorAuditLog.size})") }
        items(state.editorAuditLog.take(20), key = { it.id }) { e ->
            SurfaceCard {
                Text("${e.targetDe}: ${e.changeSummaryDe}", style = MaterialTheme.typography.bodySmall, color = GarColors.WarningAmber)
                Text(e.dateFormatted, style = MaterialTheme.typography.labelSmall, color = GarColors.TextMuted)
            }
        }
    }
}

@Composable
fun SettingsSubScreen(state: SimulationState, vm: GameViewModel) {
    var llmEnabled by remember(state.llmConfig) { mutableStateOf(state.llmConfig.enabled) }
    var llmUrl by remember(state.llmConfig) { mutableStateOf(state.llmConfig.baseUrl) }
    var llmModel by remember(state.llmConfig) { mutableStateOf(state.llmConfig.modelName) }
    var llmKey by remember(state.llmConfig) { mutableStateOf(state.llmConfig.apiKey) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Offline-Fortschritt bei geschlossener App", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("Simuliert im Hintergrund weiter (max. 60 Tage pro Pause).", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    }
                    Switch(checked = state.allowOfflineProgression, onCheckedChange = { vm.toggleOfflineProgression() })
                }
            }
        }
        item {
            SurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Optionales Sprachmodell (LLM-Endpunkt)", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("OpenAI-kompatibel oder lokales Ollama. Keine Übertragung ohne Aktivierung.", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    }
                    Switch(checked = llmEnabled, onCheckedChange = { llmEnabled = it })
                }
                if (llmEnabled) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = llmUrl, onValueChange = { llmUrl = it }, label = { Text("Endpunkt-URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = llmModel, onValueChange = { llmModel = it }, label = { Text("Modellname (z.B. llama3.1)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = llmKey, onValueChange = { llmKey = it }, label = { Text("API-Key (optional, lokal gespeichert)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(10.dp))
                PrimaryActionButton("Einstellungen speichern", onClick = { vm.updateLlmConfig(llmEnabled, llmUrl, llmModel, llmKey) }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

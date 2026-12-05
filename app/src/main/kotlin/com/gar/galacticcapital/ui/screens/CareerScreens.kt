package com.gar.galacticcapital.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.gar.galacticcapital.data.PortraitFiles
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.gar.galacticcapital.sim.engine.ProductEngine
import com.gar.galacticcapital.sim.engine.CorporateEquityEngine
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gar.galacticcapital.sim.engine.CareerEngine
import com.gar.galacticcapital.sim.engine.SimulationEngine
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.components.*
import com.gar.galacticcapital.ui.theme.fmtCredits
import com.gar.galacticcapital.viewmodel.GameViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.util.UUID

private val steps = listOf("Charakter", "Fraktion und Karriere", "Engster Kreis", "Corporation", "Startbedingungen", "Einleitung")

@Composable
fun CareerWizard(state: SimulationState, sandbox: Boolean, vm: GameViewModel, onStarted: () -> Unit) {
    var payload by rememberSaveable { mutableStateOf(SimulationEngine.json.encodeToString(CareerDraft())) }
    val draft = remember(payload) { SimulationEngine.json.decodeFromString<CareerDraft>(payload) }
    fun update(next: CareerDraft) { payload = SimulationEngine.json.encodeToString(next) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var founding by rememberSaveable { mutableStateOf(false) }
    var year by rememberSaveable { mutableStateOf("-22") }
    var busy by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<SimulationState?>(null) }
    var previewFor by remember { mutableStateOf<CareerDraft?>(null) }
    var previewLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val seed = rememberSaveable { System.currentTimeMillis() }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        LinearProgressIndicator(progress = { (step + 1f) / steps.size }, modifier = Modifier.fillMaxWidth())
        Text(steps[step], style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(vertical = 12.dp))
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (step) {
                0 -> ProfileFields(draft.player, state.planets, { update(draft.copy(player = it)) })
                1 -> CareerFields(draft.player) { update(draft.copy(player = it)) }
                2 -> {
                    draft.contacts.forEach { contact ->
                        key(contact.id) {
                            var expanded by rememberSaveable { mutableStateOf(false) }
                            fun change(next: Contact) = update(draft.copy(contacts = draft.contacts.map { if (it.id == next.id) next else it }))
                            SurfaceCard {
                                TextButton(onClick = { expanded = !expanded }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(contact.profile.name.ifBlank { "Neuer Kontakt" })
                                }
                                if (expanded) {
                                    ProfileFields(contact.profile, state.planets, { change(contact.copy(profile = it)) })
                                    CareerFields(contact.profile) { change(contact.copy(profile = it)) }
                                    Choice("Beziehung", contact.relationship, RelationshipKind.entries, { it.labelDe }) {
                                        change(contact.copy(relationship = it, mutualConsent = false))
                                    }
                                    if (contact.relationship == RelationshipKind.PARTNER) {
                                        ToggleField("Beide Figuren stimmen der Partnerschaft zu", contact.mutualConsent) {
                                            change(contact.copy(mutualConsent = it))
                                        }
                                    }
                                    CareerField("Fähigkeiten", contact.skills) { change(contact.copy(skills = it)) }
                                    CareerField("Persönlichkeit", contact.personality) { change(contact.copy(personality = it)) }
                                    CareerField("Persönliche Ziele", contact.goals) { change(contact.copy(goals = it)) }
                                    CreditField("Privates Startguthaben (Cr)", contact.cashCents) { change(contact.copy(cashCents = it)) }
                                    TextButton({ update(draft.copy(contacts = draft.contacts.filterNot { it.id == contact.id },
                                        corporation = draft.corporation?.let { CareerEngine.balanceFounderShares(it.copy(founders = it.founders.filterNot { f -> f.personId == contact.id })) })) }) { Text("Kontakt entfernen") }
                                }
                            }
                        }
                    }
                    if (draft.contacts.size < 12) {
                        SecondaryActionButton("Kontakt hinzufügen", onClick = {
                            update(draft.copy(contacts = draft.contacts + Contact(
                                UUID.randomUUID().toString(), CharacterProfile(homePlanetId = draft.player.homePlanetId),
                                RelationshipKind.ACQUAINTANCE
                            )))
                        }, modifier = Modifier.fillMaxWidth())
                    }
                }
                3 -> {
                    StartFundingFields(draft, sandbox, ::update)
                    ToggleField("Corporation bei Spielbeginn gründen", founding) {
                        founding = it
                        update(draft.copy(corporation = if (it) draft.corporation ?: initialCharter(draft.player.homePlanetId) else null))
                    }
                    if (founding) {
                        val charter = draft.corporation ?: initialCharter(draft.player.homePlanetId)
                        IncorporationFields(charter, draft.contacts, state.planets, CareerEngine.startCashCents(draft, sandbox) / 100.0,
                            changeContactCash = { id, cents ->
                                update(draft.copy(contacts = draft.contacts.map { if (it.id == id) it.copy(cashCents = cents) else it }))
                            }) { update(draft.copy(corporation = it)) }
                    }
                }
                4 -> {
                    CareerField("Startjahr (z. B. −22 für 22 VSY)", year) { year = it }
                    ToggleField("Direkte Leitungsrolle in alternativer Zeitlinie", draft.leadership) {
                        update(draft.copy(leadership = it, garMajority = draft.garMajority && it))
                    }
                    if (draft.leadership && draft.player.faction in setOf(FactionId.REPUBLIC, FactionId.GAR)) {
                        ToggleField("60 % der GAR-Aktien übernehmen", draft.garMajority) { update(draft.copy(garMajority = it)) }
                    }
                    StartFundingFields(draft, sandbox, ::update)
                    if (founding) {
                        draft.corporation?.let { charter ->
                            val cash = CareerEngine.startCashCents(draft, sandbox) / 100.0
                            CareerEngine.founderFundingError(charter, draft.contacts, cash)?.let {
                                Text(it, color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = { error = null; step = 3 }) { Text("Finanzierung bearbeiten") }
                            }
                        }
                    }
                }
                5 -> {
                    val campaign = preview
                    if (previewLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        Text("Karriere wird vorbereitet …")
                    }
                    if (campaign == null) {
                        Text("${draft.player.name.ifBlank { "Dein Charakter" }} · ${draft.player.career.labelDe} · ${CareerEngine.politicalAffiliation(draft.player.faction).displayNameDe}", style = MaterialTheme.typography.titleMedium)
                        Text("Startjahr: $year · Kontakte: ${draft.contacts.size}")
                        if (founding) Text("Corporation: ${draft.corporation?.name.orEmpty().ifBlank { "Noch nicht benannt" }}")
                        Text("Prüfe bei einer Fehlermeldung die betreffenden Angaben. Du kannst jederzeit zurückgehen.")
                        if (error != null && founding) TextButton(onClick = { error = null; step = 3 }) { Text("Unternehmensangaben bearbeiten") }
                    }
                    if (campaign != null) {
                        Text(campaign.career?.introduction.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                        campaign.career?.companies?.forEach { company ->
                            Text("${company.charter.name} · ${fmtCredits(company.charter.capitalCents / 100.0)} Gründungskapital")
                        }
                        Text("Privates Guthaben nach Gründung · ${fmtCredits(campaign.personal.cash)}")
                    }
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 6.dp)) }
        val finishedDraft = draft.copy(startYear = year.replace('−', '-').toIntOrNull() ?: Int.MIN_VALUE,
            corporation = if (founding) draft.corporation ?: initialCharter(draft.player.homePlanetId) else null)
        LaunchedEffect(step, finishedDraft) {
            preview = null
            previewFor = null
            previewLoading = step == 5
            if (step == 5) {
                val result = withContext(Dispatchers.Default) { runCatching { CareerEngine.start(finishedDraft, sandbox, seed) } }
                preview = result.getOrNull()
                previewFor = finishedDraft
                error = result.exceptionOrNull()?.message
                previewLoading = false
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (step > 0) TextButton(onClick = { error = null; step-- }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Zurück") }
            Spacer(Modifier.weight(1f))
            Button(
                enabled = !busy && (step < 5 || (preview != null && previewFor == finishedDraft && !previewLoading)),
                modifier = Modifier.heightIn(min = 48.dp),
                onClick = {
                    if (step < 5) {
                        val issue = when (step) {
                            0 -> if (draft.player.name.isBlank()) "Bitte gib deinem Charakter einen Namen." else if (draft.player.startingAge !in 0..draft.player.species.maximumAge) "Bitte ein gültiges Alter eingeben." else null
                            2 -> if (draft.contacts.any { it.profile.name.isBlank() }) "Bitte benenne alle hinzugefügten Kontakte." else null
                            3 -> if (CareerEngine.startCashCents(finishedDraft, sandbox) !in 0L..CareerEngine.MAX_START_CASH_CENTS) "Bitte ein gültiges Startguthaben eingeben." else finishedDraft.corporation?.let { charter ->
                                CareerEngine.founderAllocationError(charter) ?: when {
                                    charter.name.trim().length !in 2..80 -> "Bitte einen gültigen Firmennamen eingeben."
                                    !charter.ticker.trim().uppercase(java.util.Locale.ROOT).matches(Regex("[A-Z][A-Z0-9]{1,5}")) -> "Ticker: 2–6 Buchstaben/Ziffern, beginnend mit einem Buchstaben."
                                    charter.capitalCents !in 10_000..100_000_000_000L || charter.capitalCents % CareerEngine.ISSUED_SHARES != 0L -> "Gründungskapital muss ein Vielfaches von 100 Cr sein."
                                    else -> CareerEngine.founderFundingError(charter, finishedDraft.contacts, CareerEngine.startCashCents(finishedDraft, sandbox) / 100.0)
                                }
                            }
                            4 -> when {
                                finishedDraft.startYear !in -1000..1000 -> "Bitte ein gültiges Startjahr eingeben."
                                CareerEngine.startCashCents(finishedDraft, sandbox) !in 0L..CareerEngine.MAX_START_CASH_CENTS -> "Bitte ein gültiges Startguthaben eingeben."
                                else -> finishedDraft.corporation?.let { CareerEngine.founderFundingError(it, finishedDraft.contacts, CareerEngine.startCashCents(finishedDraft, sandbox) / 100.0) }
                            }
                            else -> null
                        }
                        error = issue
                        if (issue == null) step++
                    } else {
                        val campaign = preview ?: return@Button
                        busy = true
                        scope.launch {
                            val result = vm.activateCareer(campaign)
                            busy = false
                            result.onSuccess { onStarted() }.onFailure { error = it.message ?: "Spielstand konnte nicht gespeichert werden." }
                        }
                    }
                }
            ) { Text(if (step < 5) "Weiter" else "Karriere beginnen") }
        }
    }
}

@Composable
private fun ProfileFields(profile: CharacterProfile, planets: Map<String, Planet>, change: (CharacterProfile) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onProfileChange by rememberUpdatedState(change)
    val currentProfile by rememberUpdatedState(profile)
    var portraitError by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { PortraitFiles.import(context, uri) } }
            result.onSuccess { onProfileChange(currentProfile.copy(portraitFile = it)); portraitError = false }
                .onFailure { portraitError = true }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Portrait(profile)
        TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.heightIn(min = 48.dp)) {
            Text(if (profile.portraitFile == null) "Profilbild wählen" else "Bild austauschen")
        }
        if (profile.portraitFile != null) {
            TextButton(onClick = { change(profile.copy(portraitFile = null)) }) { Text("Entfernen") }
        }
    }
    if (portraitError) Text("Das Profilbild konnte nicht lokal gespeichert werden.", color = MaterialTheme.colorScheme.error)
    CareerField("Name", profile.name) { change(profile.copy(name = it.take(64))) }
    var age by rememberSaveable { mutableStateOf(profile.startingAge.toString()) }
    CareerField("Alter zu Spielbeginn", age) {
        age = it
        change(profile.copy(startingAge = it.toIntOrNull() ?: -1))
    }
    Choice("Spezies", profile.species, Species.entries, { it.labelDe }) { change(profile.copy(species = it)) }
    Choice("Heimatplanet", profile.homePlanetId, planets.values.sortedBy { it.name }.map { it.id }, { planets[it]?.name ?: it }) {
        change(profile.copy(homePlanetId = it))
    }
    val pronouns = listOf("", "er/ihm", "sie/ihr", "they/them", "keine Pronomen")
    Choice("Pronomen", profile.pronouns, pronouns, { if (it.isBlank()) "Keine Angabe" else it }) {
        change(profile.copy(pronouns = it))
    }
    CareerField("Biografie (optional)", profile.biography, singleLine = false) { change(profile.copy(biography = it.take(1200))) }
}

@Composable
private fun Portrait(profile: CharacterProfile) {
    val context = LocalContext.current
    var bitmap by remember(profile.portraitFile) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(profile.portraitFile) {
        bitmap = withContext(Dispatchers.IO) {
            PortraitFiles.file(context, profile.portraitFile)?.takeIf { it.isFile }?.let { BitmapFactory.decodeFile(it.path) }
        }
    }
    val visible = bitmap
    if (visible != null) {
        Image(visible.asImageBitmap(), contentDescription = "Profilbild von ${profile.name}",
            modifier = Modifier.size(52.dp).clip(CircleShape), contentScale = ContentScale.Crop)
    } else {
        Surface(modifier = Modifier.size(52.dp), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
            Box(contentAlignment = Alignment.Center) {
                val initials = profile.name.trim().split(Regex("""\s+""")).take(2).joinToString("") { it.take(1).uppercase() }
                Text(initials.ifBlank { "·" }, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun CareerFields(profile: CharacterProfile, change: (CharacterProfile) -> Unit) {
    val forcePaths = setOf(CareerPath.JEDI, CareerPath.SITH, CareerPath.FORCE_ADEPT)
    Choice("Laufbahn", profile.career, CareerPath.entries, { it.labelDe }) { path ->
        change(profile.copy(career = path, forceSensitive = when {
            path in forcePaths -> true
            path == CareerPath.CLONE -> false
            else -> profile.forceSensitive
        }, faction = if (path == CareerPath.CLONE) FactionId.REPUBLIC else CareerEngine.politicalAffiliation(profile.faction),
            species = if (path == CareerPath.CLONE) Species.HUMAN else profile.species))
    }
    Choice("Fraktion / Zugehörigkeit", CareerEngine.politicalAffiliation(profile.faction), CareerEngine.selectableAffiliations, { it.displayNameDe }) {
        change(profile.copy(faction = it))
    }
    Text("Die GAR ist die Armee der Republik, keine zweite politische Seite.", style = MaterialTheme.typography.bodySmall)
    if (profile.career in forcePaths) Text("Machtbegabung · für diese Laufbahn erforderlich")
    else if (profile.career != CareerPath.CLONE) ToggleField("Machtbegabung", profile.forceSensitive) { change(profile.copy(forceSensitive = it)) }
    val orders = listOf("", "Jedi-Orden", "Sith-Orden")
    Choice("Orden (optional)", profile.orderName.orEmpty(), orders, { it.ifBlank { "Kein Orden" } }) {
        change(profile.copy(orderName = it.ifBlank { null }))
    }
}

private fun initialCharter(planet: String) = Incorporation(
    "", "", planet, SectorType.LOGISTICS, Governance.FOUNDER, 1_000_000,
    listOf(FounderSubscription(CareerEngine.PLAYER_ID, CareerEngine.ISSUED_SHARES, setOf(CompanyRole.CEO)))
)

@Composable
private fun StartFundingFields(draft: CareerDraft, sandbox: Boolean, change: (CareerDraft) -> Unit) {
    SurfaceCard {
        Text("Private Startfinanzen", style = MaterialTheme.typography.titleMedium)
        Text("Standard: 60.000 Cr; direkte Leitungsrolle oder Sandbox: 10 Mio. Cr.", style = MaterialTheme.typography.bodySmall)
        ToggleField("Individuelles Startvermögen (alternative Startbedingungen)", draft.privateStartCashCents != null) {
            change(draft.copy(privateStartCashCents = if (it) CareerEngine.startCashCents(draft, sandbox) else null))
        }
        val customCash = draft.privateStartCashCents
        if (customCash != null) {
            CreditField("Privates Startguthaben (Cr)", customCash) { change(draft.copy(privateStartCashCents = it)) }
        }
        val cash = CareerEngine.startCashCents(draft, sandbox)
        Text("Verfügbar vor Gründung: ${fmtCredits(cash / 100.0)}", style = MaterialTheme.typography.titleSmall)
        if (cash !in 0L..CareerEngine.MAX_START_CASH_CENTS) Text("Erlaubt: 0 bis 1 Milliarde Cr.", color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun IncorporationFields(
    charter: Incorporation, contacts: List<Contact>, planets: Map<String, Planet>, playerCashCredits: Double,
    changeContactCash: ((String, Long) -> Unit)? = null, change: (Incorporation) -> Unit
) {
    CareerField("Firmenname", charter.name) { change(charter.copy(name = it.take(80))) }
    CareerField("Ticker", charter.ticker) { change(charter.copy(ticker = it.take(6))) }
    Choice("Hauptsitz", charter.headquartersId, planets.values.sortedBy { it.name }.map { it.id }, { planets[it]?.name ?: it }) {
        change(charter.copy(headquartersId = it))
    }
    Choice("Branche", charter.sector, SectorType.entries, { it.labelDe }) { change(charter.copy(sector = it)) }
    Choice("Leitung", charter.governance, Governance.entries, { it.labelDe }) { change(charter.copy(governance = it)) }
    Choice("Unternehmenszugehörigkeit", CareerEngine.politicalAffiliation(charter.faction), CareerEngine.selectableAffiliations, { it.displayNameDe }) { change(charter.copy(faction = it)) }
    CreditField("Gründungskapital (Cr, Vielfaches von 100)", charter.capitalCents) { change(charter.copy(capitalCents = it)) }
    Text("Unternehmensanteile · in Prozent", style = MaterialTheme.typography.titleMedium)
    Text("Die Anteile der Mitgründer werden von deinen 100 % abgezogen. Beispiel: 30 bedeutet 30 %.", style = MaterialTheme.typography.bodySmall)
    val total = charter.founders.sumOf { it.shares.toLong() }
    Text("Verteilt: ${CareerEngine.formatOwnershipPercent(total.coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt())} % / 100 %", style = MaterialTheme.typography.titleSmall)
    CareerEngine.founderFundingError(charter, contacts, playerCashCredits)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    val people = listOf(CareerEngine.PLAYER_ID to "Du") + contacts.map { it.id to it.profile.name }
    people.forEach { (id, name) ->
        key(id) {
            val allocation = charter.founders.firstOrNull { it.personId == id } ?: FounderSubscription(id, 0)
            fun allocate(next: FounderSubscription) {
                val entries = charter.founders.filterNot { it.personId == id }
                change(CareerEngine.balanceFounderShares(charter.copy(founders = if (id == CareerEngine.PLAYER_ID || next.shares != 0 || next.roles.isNotEmpty()) entries + next else entries)))
            }
            Text(name.ifBlank { "Kontakt" }, style = MaterialTheme.typography.titleSmall)
            if (id == CareerEngine.PLAYER_ID) {
                Text("Dein Anteil: ${CareerEngine.formatOwnershipPercent(allocation.shares)} % (automatisch)", style = MaterialTheme.typography.titleMedium)
            } else {
                var shares by rememberSaveable { mutableStateOf(CareerEngine.formatOwnershipPercent(allocation.shares)) }
                CareerField("Anteile von $name (%)", shares) {
                    shares = it
                    allocate(allocation.copy(shares = CareerEngine.parseOwnershipPercent(it) ?: -1))
                }
            }
            val contact = contacts.firstOrNull { it.id == id }
            val available = if (id == CareerEngine.PLAYER_ID) playerCashCredits else (contact?.cashCents ?: 0L) / 100.0
            if (contact != null && changeContactCash != null) {
                CreditField("Startguthaben von $name (Cr)", contact.cashCents) { changeContactCash(id, it) }
            }
            CareerEngine.contributionCents(charter, allocation.shares)?.let { cents ->
                val contribution = cents / 100.0
                Text("Einlage: ${fmtCredits(contribution)} · Verfügbar: ${fmtCredits(available)}", style = MaterialTheme.typography.bodySmall)
                if (contribution > available) Text("Fehlbetrag: ${fmtCredits(contribution - available)}", color = MaterialTheme.colorScheme.error)
                else Text("Privates Restguthaben: ${fmtCredits(available - contribution)}", style = MaterialTheme.typography.bodySmall)
            }
            CompanyRole.entries.forEach { role ->
                ToggleField(role.labelDe, role in allocation.roles) { selected ->
                    allocate(allocation.copy(roles = if (selected) allocation.roles + role else allocation.roles - role))
                }
            }
            if (allocation.roles.any { it in setOf(CompanyRole.CEO, CompanyRole.CO_CEO, CompanyRole.BOARD) }) {
                CreditField("Budgetvollmacht pro Vorgang (Cr)", allocation.approvalLimitCents) {
                    allocate(allocation.copy(approvalLimitCents = it))
                }
            }
        }
    }
}

@Composable
fun CareerProfileScreen(state: SimulationState, vm: GameViewModel) {
    val career = state.career ?: return
    var founding by rememberSaveable { mutableStateOf(false) }
    var payload by rememberSaveable { mutableStateOf(SimulationEngine.json.encodeToString(initialCharter(career.player.homePlanetId))) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val charter = remember(payload) { SimulationEngine.json.decodeFromString<Incorporation>(payload) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Portrait(career.player)
        Text(career.player.name, style = MaterialTheme.typography.headlineMedium)
        Text("${career.player.career.labelDe} · ${career.player.species.labelDe} · ${career.player.ageAt(state.date.totalDaysElapsed)} Jahre")
        Text(career.introduction)
        if (career.contacts.isNotEmpty()) Text("Engster Kreis", style = MaterialTheme.typography.titleLarge)
        for (person in career.contacts) {
            SurfaceCard {
                Portrait(person.profile)
                Text(person.profile.name, style = MaterialTheme.typography.titleMedium)
                Text("${person.relationship.labelDe} · ${person.profile.ageAt(state.date.totalDaysElapsed, person.joinedDay)} Jahre")
                if (person.profile.biography.isNotBlank()) Text(person.profile.biography)
                Text("Vertrauen · ${person.trust} / 100")
                person.memories.lastOrNull()?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { vm.converseWith(person.id, false) }, enabled = person.lastInteractionDay != state.date.totalDaysElapsed) {
                        Text("Persönlich sprechen")
                    }
                    TextButton(onClick = { vm.converseWith(person.id, true) }, enabled = person.lastInteractionDay != state.date.totalDaysElapsed) {
                        Text("Aufträge besprechen")
                    }
                }
            }
        }
        if (career.companies.isNotEmpty()) Text("Deine Corporations", style = MaterialTheme.typography.titleLarge)
        for (company in career.companies) {
            SurfaceCard {
                Text("${company.charter.name} · ${company.charter.ticker}", style = MaterialTheme.typography.titleMedium)
                Text("${company.charter.sector.labelDe} · ${company.charter.governance.labelDe}")
                Text("Firmenkasse · ${fmtCredits(state.organizationAccount(company.id)?.treasuryCash ?: 0.0)}")
                for (allocation in company.charter.founders) {
                    val person = career.contacts.firstOrNull { it.id == allocation.personId }?.profile?.name ?: career.player.name
                    val roles = allocation.roles.joinToString { it.labelDe }
                    val total = state.companies[company.id]?.totalShares ?: CareerEngine.ISSUED_SHARES.toLong()
                    val shares = if (allocation.personId == CareerEngine.PLAYER_ID && company.id in state.companies)
                        state.personal.holdings[company.id]?.shares ?: 0L else allocation.shares.toLong()
                    val percent = java.text.NumberFormat.getNumberInstance(java.util.Locale.GERMANY).apply { maximumFractionDigits = 2 }
                        .format(shares * 100.0 / total)
                    Text("$person · $percent %${if (roles.isBlank()) "" else " · $roles"}")
                }
                if (company.id != career.activeCompanyId) TextButton(onClick = { vm.selectCorporation(company.id) }) { Text("Als aktive Corporation wählen") }
            }
        }
        if (career.activeCompanyId != null) {
            CorporateEquityPanel(state, vm)
            ProductStudio(state, vm)
        }
        ToggleField("Weitere Corporation gründen", founding) { founding = it }
        if (founding) {
            IncorporationFields(charter, career.contacts, state.planets, state.personal.cash) { payload = SimulationEngine.json.encodeToString(it) }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(enabled = CareerEngine.founderFundingError(charter, career.contacts, state.personal.cash) == null, onClick = {
                scope.launch {
                    vm.incorporate(charter).onSuccess { founding = false; error = null }.onFailure { error = it.message }
                }
            }) { Text("Einlagen buchen und gründen") }
        }
    }
}

@Composable
internal fun CareerField(label: String, value: String, singleLine: Boolean = true, change: (String) -> Unit) {
    OutlinedTextField(value, change, label = { Text(label) }, singleLine = singleLine,
        maxLines = if (singleLine) 1 else 4, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun CreditField(label: String, cents: Long, change: (Long) -> Unit) {
    var text by rememberSaveable { mutableStateOf(if (cents >= 0) (cents / 100).toString() else "") }
    CareerField(label, text) {
        text = it
        change(runCatching { it.trim().replace(',', '.').toBigDecimal().movePointRight(2).longValueExact() }.getOrDefault(-1))
    }
}

@Composable
private fun ToggleField(label: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, modifier = Modifier.weight(1f).padding(top = 12.dp))
        Switch(checked = checked, onCheckedChange = change)
    }
}

@Composable
internal fun <T> Choice(label: String, selected: T, options: List<T>, name: (T) -> String, choose: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("$label · ${name(selected)}")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 360.dp)) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(name(option)) }, onClick = { choose(option); open = false })
            }
        }
    }
}

@Composable
private fun CorporateEquityPanel(state: SimulationState, vm: GameViewModel) {
    val firmId = state.career?.activeCompanyId ?: return
    var error by rememberSaveable(firmId) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var shares by rememberSaveable(firmId) { mutableStateOf("2000") }
    var price by rememberSaveable(firmId) { mutableStateOf("100") }
    var dividend by rememberSaveable(firmId) { mutableStateOf("0,10") }
    fun execute(action: (SimulationState) -> SimulationState) {
        if (busy) return
        busy = true
        scope.launch {
            error = vm.applyProductAction(action).exceptionOrNull()?.message
            busy = false
        }
    }
    SurfaceCard {
        Text("Kapitalmarkt", style = MaterialTheme.typography.titleLarge)
        if (state.companies[firmId] == null) {
            CareerField("Neue Aktien", shares) { shares = it }
            CareerField("Emissionspreis (Cr)", price) { price = it }
            val quantity = shares.toLongOrNull() ?: 0L
            val unitPrice = price.replace(',', '.').toDoubleOrNull() ?: 0.0
            if (quantity > 0 && unitPrice.isFinite() && unitPrice > 0.0) {
                Text("Bruttoerlös · ${fmtCredits(quantity * unitPrice)}")
            }
            Button(onClick = { execute { CorporateEquityEngine.list(it, quantity, unitPrice) } }, enabled = !busy) {
                Text("Börsengang durchführen")
            }
        } else {
            val listing = state.companies.getValue(firmId)
            Text("${listing.ticker} · ${listing.totalShares} Aktien · ${fmtCredits(listing.currentPrice)} je Aktie")
            CareerField("Dividende je Aktie (Cr)", dividend) { dividend = it }
            val cents = runCatching { dividend.replace(',', '.').toBigDecimal().movePointRight(2).longValueExact() }.getOrDefault(0)
            if (cents > 0) Text("Gesamtausschüttung · ${fmtCredits(cents / 100.0 * listing.totalShares)}")
            Button(onClick = { execute { CorporateEquityEngine.distribute(it, cents) } }, enabled = !busy && cents > 0) {
                Text("Dividende ausschütten")
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun ProductStudio(state: SimulationState, vm: GameViewModel) {
    val companyId = state.career?.activeCompanyId ?: return
    var designJson by rememberSaveable(companyId) {
        mutableStateOf(SimulationEngine.json.encodeToString(ProductDesign("", ProductChassis.WALKER, "")))
    }
    val design = remember(designJson) { SimulationEngine.json.decodeFromString<ProductDesign>(designJson) }
    fun changeDesign(next: ProductDesign) { designJson = SimulationEngine.json.encodeToString(next) }
    var editing by rememberSaveable(companyId) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by rememberSaveable(companyId) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun execute(transform: (SimulationState) -> SimulationState) {
        if (busy) return
        busy = true
        scope.launch {
            val result = vm.applyProductAction(transform)
            message = result.exceptionOrNull()?.message
            busy = false
        }
    }

    Text("Produktentwicklung", style = MaterialTheme.typography.titleLarge)
    message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    val factory = state.productFactories[companyId]
    if (factory == null) {
        OutlinedButton(onClick = { execute(ProductEngine::openFactory) }, enabled = !busy) {
            Text("Fabrik errichten · ${fmtCredits(ProductEngine.FACTORY_COST)}")
        }
    } else {
        Text("Fabrik in ${state.planets[factory.planetId]?.name} · ${factory.capacity} Produktionsplätze")
    }
    ToggleField("Neues Modell entwerfen", editing) { editing = it }
    if (editing) {
        SurfaceCard {
            CareerField("Modellname", design.name) { changeDesign(design.copy(name = it.take(80))) }
            Choice("Chassis", design.chassis, ProductChassis.entries, { it.labelDe }) { changeDesign(design.copy(chassis = it)) }
            CareerField("Einsatzrolle", design.role) { changeDesign(design.copy(role = it.take(80))) }
            CareerField("Beschreibung", design.description, singleLine = false) { changeDesign(design.copy(description = it.take(400))) }
            Choice("Farbe", design.color, listOf(0xFF529CCAL, 0xFFBC7154L, 0xFF8DAA73L, 0xFFB7B6C5L),
                { listOf("Blau", "Kupfer", "Grün", "Silber")[listOf(0xFF529CCAL, 0xFFBC7154L, 0xFF8DAA73L, 0xFFB7B6C5L).indexOf(it).coerceAtLeast(0)] }) {
                changeDesign(design.copy(color = it))
            }
            ProductPreview(design)
            Text("Module ${design.points} / ${design.chassis.budget} · Stückkosten ${fmtCredits(design.unitCost.toDouble())}")
            ProductSlider("Mobilität", design.mobility) { changeDesign(design.copy(mobility = it)) }
            ProductSlider("Panzerung", design.armor) { changeDesign(design.copy(armor = it)) }
            ProductSlider("Schilde", design.shield) { changeDesign(design.copy(shield = it)) }
            ProductSlider("Feuerkraft", design.firepower) { changeDesign(design.copy(firepower = it)) }
            ProductSlider("Kapazität", design.cargo) { changeDesign(design.copy(cargo = it)) }
            ProductSlider("Zuverlässigkeit", design.reliability) { changeDesign(design.copy(reliability = it)) }
            Button(onClick = { execute { ProductEngine.design(it, design) } }, enabled = !busy && design.points <= design.chassis.budget) {
                Text("Entwurf registrieren")
            }
        }
    }
    for (product in state.blueprints.values.filter { it.companyId == companyId }) {
        key(product.id) {
            SurfaceCard {
                Text(product.design.name, style = MaterialTheme.typography.titleMedium)
                Text("${product.design.chassis.labelDe} · ${product.phase.labelDe} · ${product.design.role}")
                product.completesOn?.let { Text("Verbleibend · ${it - state.date.totalDaysElapsed} Tage") }
                when (product.phase) {
                    ProductPhase.DESIGN -> Button(onClick = { execute { ProductEngine.beginResearch(it, product.id) } }, enabled = !busy) {
                        Text("Forschung starten · ${fmtCredits(ProductEngine.researchCost(product))}")
                    }
                    ProductPhase.PROTOTYPE -> Button(onClick = { execute { ProductEngine.startPrototype(it, product.id) } }, enabled = !busy) {
                        Text("Prototyp erproben · ${fmtCredits(product.design.unitCost.toDouble())}")
                    }
                    ProductPhase.APPROVED -> {
                        Text("${product.unitsInStock} auf Lager · ${product.unitsSold} verkauft")
                        state.productionRuns.filter { it.productId == product.id }.forEach {
                            Text("${it.quantity} im Bau · noch ${it.completesOn - state.date.totalDaysElapsed} Tage")
                        }
                        var quantity by rememberSaveable { mutableStateOf("1") }
                        val units = quantity.toIntOrNull() ?: 0
                        CareerField("Stückzahl", quantity) { quantity = it }
                        if (factory != null) {
                            Button(onClick = { execute { ProductEngine.produce(it, product.id, units) } }, enabled = !busy && units > 0) {
                                Text("Produzieren · ${fmtCredits(product.design.unitCost * units.toDouble())}")
                            }
                        }
                        if (product.unitsInStock > 0) {
                            var price by rememberSaveable { mutableStateOf(product.design.unitCost.toString()) }
                            var buyer by rememberSaveable { mutableStateOf("gar") }
                            val buyers = state.companies.values.filterNot { it.isBankrupt }.sortedBy { it.name }
                            Choice("Abnehmer", buyer, buyers.map { it.id }, { state.companies[it]?.name ?: it }) { buyer = it }
                            CareerField("Verkaufspreis pro Stück", price) { price = it }
                            Button(
                                onClick = { execute { ProductEngine.sell(it, product.id, units, price.replace(',', '.').toDoubleOrNull() ?: 0.0, buyer) } },
                                enabled = !busy && units in 1..product.unitsInStock
                            ) { Text("Lieferung verkaufen") }
                        }
                    }
                    ProductPhase.RESEARCH, ProductPhase.TESTING -> Unit
                }
            }
        }
    }
}

@Composable
private fun ProductSlider(label: String, value: Int, change: (Int) -> Unit) {
    Text("$label · $value")
    Slider(value.toFloat(), { change(it.toInt()) }, valueRange = 0f..8f, steps = 7)
}

@Composable
private fun ProductPreview(design: ProductDesign) {
    Text("Schematische Modellvorschau", style = MaterialTheme.typography.labelMedium)
    Canvas(Modifier.fillMaxWidth().height(104.dp)) {
        val center = size.width / 2f
        val scale = size.height / 100f
        val tint = Color(design.color)
        val halfSpan = (18 + design.cargo * 4) * scale
        val height = 41f * scale
        val top = size.height / 2f
        if (design.chassis.shipCategory != null) {
            drawPath(Path().apply {
                moveTo(center, top - height)
                lineTo(center + halfSpan, top + height * 0.7f)
                lineTo(center, top + height * 0.48f)
                lineTo(center - halfSpan, top + height * 0.7f)
                close()
            }, tint)
            drawCircle(tint.copy(alpha = 0.55f), (3 + design.shield).toFloat() * scale, Offset(center, top))
        } else {
            drawRoundRect(tint, topLeft = Offset(center - halfSpan, top - height * 0.5f),
                size = androidx.compose.ui.geometry.Size(halfSpan * 2, height))
            val suspension = if (design.chassis == ProductChassis.WALKER) 3 else 2
            for (leg in 0 until suspension) {
                val x = center - halfSpan + halfSpan * 2 * leg / (suspension - 1)
                drawLine(tint.copy(alpha = 0.72f), Offset(x, top + height * 0.4f),
                    Offset(x + 5 * scale, top + height), (3 + design.armor).toFloat() * scale)
            }
        }
    }
}

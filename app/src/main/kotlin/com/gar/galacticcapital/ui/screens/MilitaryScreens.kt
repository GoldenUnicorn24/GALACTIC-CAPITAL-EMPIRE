package com.gar.galacticcapital.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.gar.galacticcapital.sim.engine.ProcurementPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.components.*
import com.gar.galacticcapital.ui.navigation.AppNavigator
import com.gar.galacticcapital.ui.navigation.AppRoute
import com.gar.galacticcapital.ui.theme.*
import com.gar.galacticcapital.viewmodel.GameViewModel

/**
 * Tab 3: Militär – Clean Overview of Active Fleet, Shipyards, Battles, and Ship Catalog.
 */
@Composable
fun MilitaryHubScreen(
    state: SimulationState,
    navigator: AppNavigator
) {
    val playerShips = state.ships.values.filter { it.isPlayerControlled && it.status != ShipStatus.SCRAPPED && it.status != ShipStatus.DESTROYED }
    val damagedCount = playerShips.count { it.hullCondition < 0.99 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Aktive Flotte", "${playerShips.size} Schiffe", subtitle = if (damagedCount > 0) "$damagedCount beschädigt" else "Alle einsatzbereit", modifier = Modifier.weight(1f))
                StatTile("Im Bau", "${state.buildOrders.count { it.organizationId == state.commandOrganizationId }} Aufträge", subtitle = state.commandFaction.shortCode, valueColor = GarColors.WarningAmber, modifier = Modifier.weight(1f))
            }
        }

        item {
            PrimaryActionButton(
                text = "Neues Schiff bauen (Assistent)",
                onClick = { navigator.navigate(AppRoute.ShipBuildWizard) },
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Default.AddCircle
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NavListRow("Werften & Bauwarteschlange", "${state.shipyards.size} Werften • ${state.buildOrders.size} laufende Bauten", Icons.Default.Build, onClick = { navigator.navigate(AppRoute.Shipyards) }, accent = GarColors.WarningAmber)
                NavListRow("Schlachten & Taktisches Radar", "${state.battles.size} Gefechte • Raum- & Bodenoperationen", Icons.Default.GpsFixed, onClick = { navigator.navigate(AppRoute.Battles) }, accent = GarColors.RepublicRed)
                NavListRow("Schiffskatalog & Schiffsmarkt", "${state.shipClasses.size} Klassen & Varianten • ${state.shipAuctions.size} Auktionen", Icons.Default.DirectionsBoat, onClick = { navigator.navigate(AppRoute.ShipCatalogAndMarket) }, accent = GarColors.HoloCyan)
            }
        }

        item { SectionHeading("Eigene Schiffe (${playerShips.size})") }
        items(playerShips, key = { it.id }) { ship ->
            val spec = state.shipClasses[ship.classId]
            SurfaceCard(onClick = { navigator.navigate(AppRoute.ShipDetail(ship.id)) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShipArtwork(spec?.assetVisualKey ?: "unknown", ship.name, modifier = Modifier.width(104.dp), height = 66.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ship.name, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(spec?.name ?: ship.classId, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { ship.hullCondition.toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = if (ship.hullCondition > 0.75) GarColors.MarketGreen else GarColors.WarningAmber,
                            trackColor = GarColors.DeepNavy
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Rumpf ${(ship.hullCondition * 100).toInt()}% • ${ship.status.labelDe}", style = MaterialTheme.typography.labelSmall, color = GarColors.TextMuted)
                    }
                }
            }
        }
    }
}

/**
 * Clean Individual Ship Record with overflow menu and scrap confirmation dialog.
 */
@Composable
fun ShipDetailScreen(
    shipId: String,
    state: SimulationState,
    vm: GameViewModel,
    navigator: AppNavigator
) {
    var fleetTarget by rememberSaveable(shipId) { mutableStateOf("") }
    val ship = state.ships[shipId] ?: return
    val spec = state.shipClasses[ship.classId]
    var showScrapConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val fleetsAtShip = state.fleets.values.filter {
            it.organizationId == state.commandOrganizationId && it.locationPlanetId == ship.locationPlanetId &&
                it.travelDestinationId == null && it.id != ship.fleetId
        }
        if (fleetsAtShip.isNotEmpty()) item {
            SurfaceCard {
                Choice("Andere Flotte", fleetTarget, fleetsAtShip.map { it.id },
                    { state.fleets[it]?.name ?: "Auswählen" }) { fleetTarget = it }
                OutlinedButton(onClick = { vm.assignShipToFleet(ship.id, fleetTarget) },
                    enabled = fleetsAtShip.any { it.id == fleetTarget }) { Text("Schiff zuweisen") }
            }
        }
        item {
            ShipArtwork(spec?.assetVisualKey ?: "unknown", ship.name, modifier = Modifier.fillMaxWidth(), height = 175.dp)
        }

        item {
            SurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ship.name, style = MaterialTheme.typography.titleLarge, color = GarColors.TextPrimary)
                        Text("${spec?.name ?: ship.classId} • ${ship.serialNumber}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    }
                    StatusPill(ship.status.labelDe, if (ship.status == ShipStatus.ACTIVE) GarColors.MarketGreen else GarColors.WarningAmber)
                }
                Spacer(Modifier.height(12.dp))
                Text("Hersteller: ${ship.manufacturerName} • Baujahr: ${-ship.buildYear} VSY", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
                Text("Kommandant: ${ship.commanderName} • Besatzung: ${ship.crewCount}", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
                Text("Rumpf: ${(ship.hullCondition * 100).toInt()}% • Modernisierung: Stufe ${ship.modernizationLevel}/3", style = MaterialTheme.typography.bodyMedium, color = GarColors.HoloBlue)
                Text("Marktwert: ${fmtCredits(ship.marketValue)} • Unterhalt/Tag: ${fmtCredits(ship.dailyUpkeep)}", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)
            }
        }

        if (ship.status != ShipStatus.DESTROYED && ship.status != ShipStatus.SCRAPPED) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (ship.hullCondition < 0.99) {
                        PrimaryActionButton("Schiff reparieren", onClick = { vm.repairShip(ship.id) }, containerColor = GarColors.MarketGreen, modifier = Modifier.fillMaxWidth())
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryActionButton("Modernisieren", onClick = { vm.modernizeShip(ship.id) }, enabled = ship.modernizationLevel < 3, modifier = Modifier.weight(1f))
                        SecondaryActionButton("Versichern", onClick = { vm.insureShip(ship.id) }, accent = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryActionButton(if (ship.status == ShipStatus.LEASED_OUT) "Leasing beenden" else "Verleasen", onClick = { vm.toggleLeaseShip(ship.id) }, accent = GarColors.HoloCyan, modifier = Modifier.weight(1f))
                        SecondaryActionButton(if (ship.status == ShipStatus.MOTHBALLED) "Reaktivieren" else "Einmotten", onClick = { vm.toggleMothballShip(ship.id) }, accent = GarColors.WarningAmber, modifier = Modifier.weight(1f))
                    }
                    SecondaryActionButton("Schiff verschrotten", onClick = { showScrapConfirm = true }, accent = GarColors.MarketRed, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            SurfaceCard {
                Text("Einsatzhistorie", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Spacer(Modifier.height(8.dp))
                ship.serviceHistory.reversed().forEach { h ->
                    Text("• $h", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }

    if (showScrapConfirm) {
        AlertDialog(
            onDismissRequest = { showScrapConfirm = false },
            title = { Text("Schiff wirklich verschrotten?") },
            text = { Text("${ship.name} wird dauerhaft außer Dienst gestellt. Geschätzter Schrotterlös: ${fmtCredits(ship.marketValue * 0.35 * ship.hullCondition)}.") },
            confirmButton = {
                TextButton(onClick = { showScrapConfirm = false; vm.scrapShip(ship.id); navigator.popBack() }) {
                    Text("Verschrotten", color = GarColors.MarketRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showScrapConfirm = false }) { Text("Abbrechen") }
            }
        )
    }
}

/**
 * Guided 3-Step Ship Build Wizard (NO endless horizontal chip rows!):
 * Step 1: Searchable Ship Class list with images & category filter
 * Step 2: Shipyard selection with slipways & cost preview
 * Step 3: Name & Final Confirmation
 */
@Composable
fun ShipBuildWizardScreen(
    state: SimulationState,
    vm: GameViewModel,
    navigator: AppNavigator
) {
    var step by rememberSaveable { mutableIntStateOf(1) }
    var search by rememberSaveable { mutableStateOf("") }
    var showLocked by rememberSaveable { mutableStateOf(false) }
    var selectedClassId by rememberSaveable { mutableStateOf("") }
    var selectedYardId by rememberSaveable { mutableStateOf("") }
    var customName by rememberSaveable { mutableStateOf("") }

    val selectedSpec = state.shipClasses[selectedClassId]
    val selectedYard = state.shipyards[selectedYardId]

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Step Indicator
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("1. Klasse", "2. Werft", "3. Auftrag").forEachIndexed { idx, label ->
                val s = idx + 1
                FilterChip(selected = step == s, onClick = { step = s }, enabled = s == 1 || (selectedSpec != null && (s == 2 || selectedYard != null)), label = { Text(label) }, modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp))
            }
        }

        when (step) {
            1 -> {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Schiffsklasse suchen (z.B. Venator, Acclamator, Y-Wing)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = showLocked, onCheckedChange = { showLocked = it })
                    Text("Gesperrte Klassen anzeigen", modifier = Modifier.padding(start = 8.dp))
                }
                val matches = state.shipClasses.values.map { spec ->
                    spec to state.shipyards.values.firstOrNull {
                        ProcurementPolicy.constructionBlock(state, spec, it) == null
                    }
                }.filter { (spec, yard) ->
                    (showLocked || yard != null) && (search.isBlank() || spec.name.contains(search, true) ||
                        spec.category.labelDe.contains(search, true))
                }.sortedBy { it.first.name }
                if (matches.isEmpty()) Text("Keine Schiffsklasse entspricht dieser Auswahl.")
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matches, key = { it.first.id }) { (sp, eligibleYard) ->
                        SurfaceCard(
                            onClick = {
                                if (eligibleYard != null) {
                                    selectedClassId = sp.id
                                    selectedYardId = ""
                                    customName = ""
                                    step = 2
                                }
                            },
                            containerColor = if (sp.id == selectedClassId) GarColors.PanelBgElevated else GarColors.PanelBg
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                ShipArtwork(sp.assetVisualKey, sp.name, modifier = Modifier.width(96.dp), height = 60.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${sp.name} (${sp.variant})", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                                    Text("${sp.category.labelDe} • ${fmtCredits(sp.baseCostCredits)} • ${sp.buildTimeDays} Tage", style = MaterialTheme.typography.bodySmall, color = GarColors.HoloBlue)
                                    if (eligibleYard == null) {
                                        val preferred = state.shipyards.values.firstOrNull { it.ownerCompanyId == sp.manufacturerCompanyId }
                                            ?: state.shipyards.values.firstOrNull()
                                        val reason = preferred?.let { ProcurementPolicy.constructionBlock(state, sp, it) }
                                        Text(reason ?: "Keine freigegebene Werft", style = MaterialTheme.typography.labelSmall, color = GarColors.WarningAmber)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                Text("Werft für ${selectedSpec?.name ?: ""} wählen", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.shipyards.values.toList(), key = { it.id }) { sy ->
                        val activeOrders = state.buildOrders.count { it.shipyardId == sy.id }
                        val block = selectedSpec?.let { ProcurementPolicy.constructionBlock(state, it, sy) }
                        val fits = selectedSpec != null && block == null && activeOrders < sy.slipways
                        val price = (selectedSpec?.baseCostCredits ?: 0.0) * if (sy.isGarOwned && state.commandOrganizationId == "gar") 0.85 else 1.08
                        SurfaceCard(
                            onClick = { if (fits) { selectedYardId = sy.id; step = 3 } },
                            containerColor = if (sy.id == selectedYardId) GarColors.PanelBgElevated else GarColors.PanelBg
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sy.name, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                                    Text(
                                        if (sy.isGarOwned) "GAR-Eigenwerft • Verbraucht Rohstoffe • Preis ${fmtCredits(price)}"
                                        else "Externer Konzern • Inkl. Material • Preis ${fmtCredits(price)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GarColors.TextSecondary
                                    )
                                    block?.let { Text(it, color = GarColors.WarningAmber, style = MaterialTheme.typography.bodySmall) }
                                    Text("Docks belegt: $activeOrders/${sy.slipways} • Max. Länge ${sy.maxShipLengthMeters.toInt()} m", style = MaterialTheme.typography.labelSmall, color = if (fits) GarColors.HoloCyan else GarColors.MarketRed)
                                }
                                if (sy.isGarOwned) StatusPill("GAR", GarColors.HoloBlue) else StatusPill("Extern", GarColors.WarningAmber)
                            }
                        }
                    }
                }
            }

            3 -> {
                val price = (selectedSpec?.baseCostCredits ?: 0.0) * if (selectedYard?.isGarOwned == true && state.commandOrganizationId == "gar") 0.85 else 1.08
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        SurfaceCard {
                            if (selectedSpec != null) {
                                ShipArtwork(selectedSpec.assetVisualKey, selectedSpec.name, modifier = Modifier.fillMaxWidth(), height = 140.dp)
                                Spacer(Modifier.height(12.dp))
                                Text("${selectedSpec.name} (${selectedSpec.variant})", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                                Text("Werft: ${selectedYard?.name ?: ""}", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)
                                Spacer(Modifier.height(8.dp))
                                Text("Vertragspreis: ${fmtCredits(price)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = GarColors.HoloBlue)
                                Text("Verfügbare Kasse: ${fmtCredits(state.organizationAccount()?.treasuryCash ?: 0.0)} • Bauzeit: ~${selectedSpec.buildTimeDays} Tage", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Individueller Schiffsname") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        PrimaryActionButton(
                            text = "Bauauftrag verbindlich erteilen",
                            onClick = {
                                vm.commissionShip(selectedYardId, selectedClassId, customName)
                            },
                            containerColor = GarColors.MarketGreen,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ShipyardsScreen(state: SimulationState, vm: GameViewModel, navigator: AppNavigator) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PrimaryActionButton("Neues Schiff in Auftrag geben", onClick = { navigator.navigate(AppRoute.ShipBuildWizard) }, modifier = Modifier.fillMaxWidth())
        }
        item { SectionHeading("Laufende Bauaufträge (${state.buildOrders.size})") }
        if (state.buildOrders.isEmpty()) {
            item { SurfaceCard { Text("Keine aktiven Bauaufträge.", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary) } }
        } else {
            items(state.buildOrders, key = { it.id }) { bo ->
                val yard = state.shipyards[bo.shipyardId]
                SurfaceCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bo.customShipName, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                            Text("${yard?.name ?: bo.shipyardId} • Noch ${bo.daysRemaining}/${bo.daysTotal} Tage", style = MaterialTheme.typography.bodySmall, color = GarColors.HoloBlue)
                        }
                        SecondaryActionButton("Storno", onClick = { vm.cancelBuildOrder(bo.id) }, accent = GarColors.MarketRed)
                    }
                }
            }
        }
        item { SectionHeading("Galaktische Werften (${state.shipyards.size})") }
        items(state.shipyards.values.toList(), key = { it.id }) { sy ->
            SurfaceCard {
                Text(sy.name, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                Text("Docks: ${sy.slipways} • Max. ${sy.maxShipLengthMeters.toInt()} m • Marktwert ${fmtCredits(sy.marketValue)}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                Spacer(Modifier.height(8.dp))
                if (sy.isGarOwned) {
                    SecondaryActionButton("Werft erweitern (+1 Dock, 6,5 Mio.)", onClick = { vm.expandShipyard(sy.id) }, modifier = Modifier.fillMaxWidth())
                } else {
                    SecondaryActionButton("Werft übernehmen (${fmtCredits(sy.marketValue * 1.15)})", onClick = { vm.acquireShipyard(sy.id) }, accent = GarColors.WarningAmber, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun BattlesScreen(state: SimulationState, vm: GameViewModel) {
    var showNewFleet by rememberSaveable { mutableStateOf(false) }
    var fleetName by rememberSaveable { mutableStateOf("") }
    var fleetPlanet by rememberSaveable { mutableStateOf(state.commandHomePlanetId) }
    var battleName by rememberSaveable { mutableStateOf("") }
    var selectedFleetId by rememberSaveable { mutableStateOf("") }
    var targetFleetId by rememberSaveable { mutableStateOf("") }
    var destination by rememberSaveable { mutableStateOf("") }
    var selectedDomain by rememberSaveable { mutableStateOf(BattleDomain.SPACE) }
    val ownFleets = state.fleets.values.filter { it.organizationId == state.commandOrganizationId }
    val fleet = ownFleets.firstOrNull { it.id == selectedFleetId } ?: ownFleets.firstOrNull()
    val location = fleet?.locationPlanetId
    val opponents = state.fleets.values.filter {
        it.locationPlanetId == location && it.travelDestinationId == null &&
            ProcurementPolicy.bloc(it.factionId) != fleet?.factionId?.let(ProcurementPolicy::bloc)
    }
    val opponent = opponents.firstOrNull { it.id == targetFleetId }
    val destinations = state.planets.values.filter { it.id != location }.sortedBy { it.name }.map { it.id }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedButton(onClick = { showNewFleet = !showNewFleet }, modifier = Modifier.fillMaxWidth()) {
                Text(if (showNewFleet) "Flottengründung schließen" else "Neue Flotte")
            }
            if (showNewFleet) {
                SurfaceCard {
                    CareerField("Flottenname", fleetName) { fleetName = it }
                    Choice("Stationierung", fleetPlanet, state.planets.values.sortedBy { it.name }.map { it.id },
                        { state.planets[it]?.name ?: it }) { fleetPlanet = it }
                    Button(onClick = { vm.createFleet(fleetName, state.personal.commanderName, fleetPlanet) },
                        enabled = fleetName.isNotBlank()) { Text("Flotte aufstellen") }
                }
            }
        }
        item {
            SurfaceCard {
                if (fleet == null || location == null) {
                    Text("Es steht keine eigene Flotte zur Verfügung.")
                } else {
                    Choice("Eigene Flotte", fleet.id, ownFleets.map { it.id }, { state.fleets[it]?.name ?: it }) {
                        selectedFleetId = it
                        targetFleetId = ""
                        destination = ""
                    }
                    Text("Standort · ${state.planets[location]?.name ?: location}")
                    fleet.groundProducts.forEach { (id, count) ->
                        Text("${state.blueprints[id]?.design?.name ?: id} · $count Bodeneinheiten")
                    }
                    val deliveries = state.deliveredProducts[state.commandOrganizationId].orEmpty()
                    if (fleet.travelDestinationId == null) {
                        deliveries.filterValues { it > 0 }.forEach { (id, count) ->
                            val design = state.blueprints[id]?.design
                            if (design != null && (design.chassis.shipCategory != null ||
                                    design.chassis in setOf(ProductChassis.WALKER, ProductChassis.REPULSOR, ProductChassis.DROID))) {
                                OutlinedButton(onClick = { vm.deployDeliveredProduct(id, fleet.id) }) {
                                    Text("${design.name} zuweisen · $count verfügbar")
                                }
                            }
                        }
                    }
                    val travelTarget = fleet.travelDestinationId
                    if (travelTarget != null) {
                        Text("Unterwegs nach ${state.planets[travelTarget]?.name} · Ankunft an Spieltag ${fleet.travelArrivalDay}")
                    } else {
                        Choice("Reiseziel", destination, destinations, { state.planets[it]?.name ?: "Auswählen" }) { destination = it }
                        OutlinedButton(onClick = { vm.dispatchFleet(fleet.id, destination) }, enabled = destination in destinations) {
                            Text("Flotte entsenden")
                        }
                        if (state.hasMilitaryCommand) {
                            CareerField("Einsatzname", battleName) { battleName = it }
                            Choice("Einsatzart", selectedDomain, BattleDomain.entries, { it.labelDe }) { selectedDomain = it }
                            Choice("Gegner", opponent?.id.orEmpty(), listOf("") + opponents.map { it.id }, { state.fleets[it]?.name ?: "Planetare Garnison" }) {
                                targetFleetId = it
                            }
                            PrimaryActionButton("Einsatz beginnen", onClick = {
                                vm.resolveBattle(battleName, location, selectedDomain, fleet.id, opponent?.id, null)
                            }, modifier = Modifier.fillMaxWidth())
                            if (state.gameMode == GameMode.SANDBOX) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SecondaryActionButton("Sieg setzen", { vm.resolveBattle(battleName, location, selectedDomain, fleet.id, opponent?.id, BattleOutcome.ATTACKER_VICTORY) },
                                        modifier = Modifier.weight(1f))
                                    SecondaryActionButton("Niederlage setzen", { vm.resolveBattle(battleName, location, selectedDomain, fleet.id, opponent?.id, BattleOutcome.DEFENDER_VICTORY) },
                                        modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
        item { SectionHeading("Schlachtenberichte (${state.battles.size})") }
        items(state.battles.reversed(), key = { it.id }) { b ->
            SurfaceCard {
                Text("${b.nameDe} • ${b.outcome.labelDe}", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                Text(b.dateFormatted, style = MaterialTheme.typography.labelSmall, color = GarColors.TextMuted)
                Spacer(Modifier.height(4.dp))
                Text(b.summaryDe, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
            }
        }
    }
}

@Composable
fun ShipCatalogAndMarketScreen(state: SimulationState, vm: GameViewModel) {
    var search by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeading("Schiffs-Auktionsmarkt (${state.shipAuctions.size})") }
        items(state.shipAuctions, key = { it.id }) { auc ->
            val sp = state.shipClasses[auc.shipClassId]
            val block = ProcurementPolicy.auctionBlock(state, auc)
            SurfaceCard {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShipArtwork(sp?.assetVisualKey ?: "unknown", auc.shipName, modifier = Modifier.width(88.dp), height = 56.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(auc.shipName, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("${sp?.name ?: ""} • ${(auc.condition * 100).toInt()}% • ${fmtCredits(auc.askingPrice)}", style = MaterialTheme.typography.bodySmall, color = GarColors.HoloBlue)
                    }
                    PrimaryActionButton("Kaufen", onClick = { vm.buyAuctionShip(auc.id) },
                        enabled = block == null && (state.organizationAccount()?.treasuryCash ?: 0.0) >= auc.askingPrice,
                        containerColor = GarColors.MarketGreen)
                }
                block?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = GarColors.WarningAmber) }
            }
        }
        item {
            SectionHeading("Schiffsklassen-Datenbank (${state.shipClasses.size})")
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = search, onValueChange = { search = it }, placeholder = { Text("Schiffsklasse suchen...") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        val filtered = state.shipClasses.values.filter { search.isBlank() || it.name.contains(search, true) || it.category.labelDe.contains(search, true) }
        items(filtered, key = { it.id }) { sp ->
            SurfaceCard {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShipArtwork(sp.assetVisualKey, sp.name, modifier = Modifier.width(96.dp), height = 60.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${sp.name} (${sp.variant})", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("${sp.factionOrigin.shortCode} • ${sp.category.labelDe} • ${sp.lengthMeters.toInt()} m • ${fmtCredits(sp.baseCostCredits)}", style = MaterialTheme.typography.bodySmall, color = GarColors.HoloBlue)
                        Text(sp.descriptionDe, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

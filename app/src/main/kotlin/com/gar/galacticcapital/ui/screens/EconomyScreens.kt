package com.gar.galacticcapital.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.sim.engine.AccountingEngine
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.components.*
import com.gar.galacticcapital.ui.navigation.AppNavigator
import com.gar.galacticcapital.ui.navigation.AppRoute
import com.gar.galacticcapital.ui.theme.*
import com.gar.galacticcapital.viewmodel.GameViewModel

/**
 * Tab 4: Wirtschaft – Clean Banking-style Hub with dedicated sub-screens.
 */
@Composable
fun EconomyHubScreen(state: SimulationState, navigator: AppNavigator) {
    val account = state.organizationAccount(state.career?.activeCompanyId ?: state.commandOrganizationId)
    val st = account?.let { AccountingEngine.computeStatements(it, state.date.totalDaysElapsed) }


    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Organisationskasse", fmtCredits(account?.treasuryCash ?: 0.0), subtitle = "Aktiva ${fmtCredits(st?.totalAssets ?: 0.0)}", valueColor = GarColors.HoloBlue, modifier = Modifier.weight(1f))
                StatTile("Periodenergebnis", fmtCredits(st?.netIncome ?: 0.0), subtitle = "Eigenkapital ${fmtCredits(st?.totalEquity ?: 0.0)}", valueColor = if ((st?.netIncome ?: 0.0) >= 0) GarColors.MarketGreen else GarColors.MarketRed, modifier = Modifier.weight(1f))
            }
        }
        item { SectionHeading("Wirtschaftsbereiche") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.commandOrganizationId == "gar") NavListRow("GAR-Finanzen & Doppelte Buchführung", "Bilanz, GuV, Cashflow, 9 Geschäftsbereiche & Kapitalmaßnahmen", Icons.Default.AccountBalance, onClick = { navigator.navigate(AppRoute.GarAccounting) }, accent = GarColors.HoloBlue)
                if (state.career != null) NavListRow("Corporations", "Eigentum, Fertigung und Kapitalmarkt", Icons.Default.Business,
                    onClick = { navigator.navigate(AppRoute.CareerProfile) }, accent = GarColors.HoloBlue)
                NavListRow("Galaxiskarte & Handelsrouten", "${state.planets.size} Planeten • ${state.tradeRoutes.count { it.isActive }} aktive Routen • Lagerhäuser", Icons.Default.Public, onClick = { navigator.navigate(AppRoute.GalaxyAndTrade) }, accent = GarColors.HoloCyan)
                NavListRow("Rohstoffmärkte (12 Güter)", "Durastahl, Tibanna-Gas, Bacta, Reaktoren & mehr", Icons.Default.Inventory2, onClick = { navigator.navigate(AppRoute.Commodities) }, accent = GarColors.WarningAmber)
                NavListRow("Anleihen, ETFs, Derivate & FX", "Staats-/Firmenanleihen, Optionen, Futures, Währungen & Immobilien", Icons.Default.TrendingUp, onClick = { navigator.navigate(AppRoute.AdditionalMarkets) }, accent = GarColors.MarketGreen)
                NavListRow("Banken, Kredite, Töchter & M&A", "Eigene Bank/Versicherung gründen, Übernahmeangebote starten", Icons.Default.Business, onClick = { navigator.navigate(AppRoute.BankingAndMa) }, accent = GarColors.RepublicRed)
            }
        }
    }
}

@Composable
fun GarAccountingSubScreen(state: SimulationState, vm: GameViewModel) {
    val st = remember(state.gar, state.date.totalDaysElapsed) { AccountingEngine.computeStatements(state.gar, state.date.totalDaysElapsed) }
    var tab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Bilanz & GuV", "Bereiche (9)", "Journal").forEachIndexed { idx, label ->
                    FilterChip(selected = tab == idx, onClick = { tab = idx }, label = { Text(label) }, modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp))
                }
            }
        }
        when (tab) {
            0 -> {
                item {
                    SurfaceCard {
                        Text("Bilanz (Doppelte Buchführung)", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        AccountingRow("Kasse & Liquidität", st.cashAndEquivalents)
                        AccountingRow("Flotte, Werften & unfertige Anlagen", st.fleetAndFixedAssets - st.accumulatedDepreciation)
                        AccountingRow("Finanzanlagen & Vorräte", st.financialInvestments + st.inventoryValue)
                        HorizontalDivider(color = GarColors.BorderHairline, modifier = Modifier.padding(vertical = 6.dp))
                        AccountingRow("Aktiva Gesamt", st.totalAssets, bold = true)
                        AccountingRow("Verbindlichkeiten & Kredite", st.totalLiabilities)
                        AccountingRow("Eigenkapital", st.totalEquity, bold = true)
                    }
                }
                item {
                    SurfaceCard {
                        Text("Gewinn- und Verlustrechnung (GuV)", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        AccountingRow("Umsatzerlöse Gesamt", st.totalRevenue)
                        AccountingRow("Aufwendungen Gesamt", -st.totalExpenses)
                        HorizontalDivider(color = GarColors.BorderHairline, modifier = Modifier.padding(vertical = 6.dp))
                        AccountingRow("Periodenergebnis", st.netIncome, bold = true)
                        AccountingRow("Operativer Cashflow", st.operatingCashFlow)
                    }
                }
                item {
                    SurfaceCard {
                        Text("GAR-Kapitalmaßnahmen", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryActionButton("Dividende 1 Cr", onClick = { vm.payGarDividend(1.0) }, containerColor = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                                SecondaryActionButton("Split 2:1", onClick = { vm.splitGarStock(2) }, modifier = Modifier.weight(1f))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SecondaryActionButton("Rückkauf 25k", onClick = { vm.buybackGarShares(25_000L) }, accent = GarColors.WarningAmber, modifier = Modifier.weight(1f))
                                SecondaryActionButton("Privat → GAR (+2M)", onClick = { vm.injectCapitalToGar(2_000_000.0) }, accent = GarColors.HoloCyan, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            1 -> {
                items(state.gar.divisions, key = { it.id.name }) { div ->
                    SurfaceCard {
                        Text(div.id.displayName, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text(div.id.roleDe, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text("Budget: ${fmtCredits(div.allocatedBudget)} • Personal: ${div.personnelCount} • Effizienz: ${(div.efficiencyRating * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = GarColors.HoloBlue)
                    }
                }
            }
            2 -> {
                items(state.gar.journalEntries.takeLast(40).reversed(), key = { it.id }) { je ->
                    SurfaceCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(je.descriptionDe, style = MaterialTheme.typography.bodyMedium, color = if (je.isEditorIntervention) GarColors.WarningAmber else GarColors.TextPrimary, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text(fmtCredits(je.totalDebit), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = GarColors.HoloBlue)
                        }
                        Text("${je.dateFormatted} • ${je.categoryDe}", style = MaterialTheme.typography.labelSmall, color = GarColors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountingRow(label: String, amount: Double, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
        Text(fmtCredits(amount), fontFamily = FontFamily.Monospace, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = if (amount >= 0) GarColors.TextPrimary else GarColors.MarketRed)
    }
}

@Composable
fun GalaxyAndTradeSubScreen(state: SimulationState, vm: GameViewModel) {
    var selectedPlanetId by remember(state.commandHomePlanetId) { mutableStateOf(state.commandHomePlanetId) }
    var destinationId by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("100") }
    var commodity by remember { mutableStateOf(CommodityType.DURASTEEL) }
    val owner = state.career?.activeCompanyId ?: state.commandOrganizationId
    val routes = state.tradeRoutes.filter { it.organizationId == owner }
    val pl = state.planets[selectedPlanetId] ?: state.planets.values.first()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
            SurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.name, style = MaterialTheme.typography.titleLarge, color = GarColors.TextPrimary)
                        Text("${pl.regionDe} • ${pl.sectorName}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    }
                    StatusPill(pl.factionId.shortCode, androidx.compose.ui.graphics.Color(pl.factionId.colorHex))
                }
                Spacer(Modifier.height(8.dp))
                Text(pl.descriptionDe, style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)
                Spacer(Modifier.height(8.dp))
                Text("Ressourcen: ${pl.primaryResources.joinToString { it.labelDe }} • Zoll: ${"%.1f".format(pl.tariffRate * 100)}%", style = MaterialTheme.typography.bodySmall, color = GarColors.HoloBlue)
                Spacer(Modifier.height(10.dp))
                Choice("Ziel", destinationId, state.planets.values.filter { it.id != pl.id }.sortedBy { it.name }.map { it.id },
                    { state.planets[it]?.name ?: "Auswählen" }) { destinationId = it }
                Choice("Ware", commodity, CommodityType.entries, { it.labelDe }) { commodity = it }
                CareerField("Frachtmenge", quantity) { quantity = it }
                val amount = quantity.replace(',', '.').toDoubleOrNull()
                PrimaryActionButton("Handelsroute einrichten", onClick = {
                    vm.createTradeRoute(pl.id, destinationId, commodity, amount ?: 0.0, null)
                }, enabled = destinationId.isNotBlank() && destinationId != pl.id && amount != null && amount.isFinite() && amount > 0.0)
                if (state.commandOrganizationId == "gar") {
                    SecondaryActionButton("Lagerhaus · 2,4 Mio. Cr", onClick = { vm.buildWarehouse(pl.id) })
                }
            }
        }
        item { SectionHeading("Eigene Handelsrouten (${routes.size})") }
        items(routes, key = { it.id }) { tr ->
            SurfaceCard {
                Text(tr.nameDe, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                Text(tr.statusDe)
                Text("Menge: ${tr.volumePerTrip.toInt()} • Eskorte: ${tr.escortFleetId ?: "Keine"} • Kum. Gewinn: ${fmtCredits(tr.cumulativeProfit)}", style = MaterialTheme.typography.bodySmall, color = GarColors.MarketGreen)
            }
        }
    }
}

@Composable
fun CommoditiesSubScreen(state: SimulationState, vm: GameViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(state.commodities.values.toList(), key = { it.type.name }) { cm ->
            SurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cm.type.labelDe, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("${fmtPrice(cm.galacticSpotPrice)}/${cm.type.unitDe} • GAR-Lager: ${cm.garInventory.toInt()}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    }
                    TrendPill(cm.changePercent)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryActionButton("GAR +200 kaufen", onClick = { vm.tradeCommodity(cm.type, 200.0, true, OrderOwnerType.GAR_TREASURY) }, containerColor = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                    SecondaryActionButton("GAR -200 verkaufen", onClick = { vm.tradeCommodity(cm.type, 200.0, false, OrderOwnerType.GAR_TREASURY) }, accent = GarColors.MarketRed, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun AdditionalMarketsSubScreen(state: SimulationState, vm: GameViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Anleihen/ETFs", "Derivate/FX", "Immobilien").forEachIndexed { idx, label ->
                    FilterChip(selected = tab == idx, onClick = { tab = idx }, label = { Text(label) }, modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp))
                }
            }
        }
        when (tab) {
            0 -> {
                item { SectionHeading("Anleihen (${state.bonds.size})") }
                items(state.bonds.values.toList(), key = { it.id }) { b ->
                    SurfaceCard {
                        Text(b.nameDe, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("Kupon ${"%.1f".format(b.couponRateAnnual * 100)}% • Rating ${b.rating} • Kurs ${fmtPrice(b.marketPrice)}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryActionButton("+100 kaufen", onClick = { vm.buyBond(b.id, 100L) }, containerColor = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                            SecondaryActionButton("-100 verkaufen", onClick = { vm.sellBond(b.id, 100L) }, accent = GarColors.MarketRed, modifier = Modifier.weight(1f))
                        }
                    }
                }
                item { SectionHeading("ETFs & Branchenfonds (${state.etfs.size})") }
                items(state.etfs.values.toList(), key = { it.id }) { etf ->
                    val held = state.personal.etfHoldings[etf.id] ?: 0L
                    SurfaceCard {
                        Text("${etf.ticker} • ${etf.nameDe}", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("NAV ${fmtPrice(etf.navPrice)} • Bestand: $held", style = MaterialTheme.typography.bodySmall, color = GarColors.HoloBlue)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryActionButton("+500 kaufen", onClick = { vm.tradeEtf(etf.id, 500L, true) }, containerColor = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                            SecondaryActionButton("-500 verkaufen", onClick = { vm.tradeEtf(etf.id, 500L, false) }, accent = GarColors.MarketRed, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            1 -> {
                item {
                    val garPrice = state.garCompany()?.currentPrice ?: 100.0
                    SurfaceCard {
                        Text("Optionen & Rohstoff-Futures", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryActionButton("GAR Call +10", onClick = { vm.buyOption("gar", OptionKind.CALL, garPrice * 1.02, 30L, 10L) }, containerColor = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                            SecondaryActionButton("GAR Put +10", onClick = { vm.buyOption("gar", OptionKind.PUT, garPrice * 0.98, 30L, 10L) }, accent = GarColors.MarketRed, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        SecondaryActionButton("Durastahl Future Long (500 t)", onClick = { vm.openFuture(CommodityType.DURASTEEL, OrderSide.BUY, 500.0, 30L) }, modifier = Modifier.fillMaxWidth())
                    }
                }
                item { SectionHeading("Währungen (FX)") }
                items(state.currencies.values.filter { it.code != "CRED" }, key = { it.code }) { fx ->
                    SurfaceCard {
                        Text("${fx.code} • ${fx.nameDe}", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("Kurs: ${"%.4f".format(fx.rateToRepublicCredit)} Cr • Bestand: ${(state.personal.currencyBalances[fx.code] ?: 0.0).toLong()}", style = MaterialTheme.typography.bodySmall, color = GarColors.HoloBlue)
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryActionButton("+100k kaufen", onClick = { vm.tradeFx(fx.code, 100_000.0, true) }, containerColor = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                            SecondaryActionButton("-100k verkaufen", onClick = { vm.tradeFx(fx.code, 100_000.0, false) }, accent = GarColors.MarketRed, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            2 -> {
                items(state.realEstate.values.toList(), key = { it.id }) { re ->
                    SurfaceCard {
                        Text(re.name, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("${re.kind.labelDe} • Wert ${fmtCredits(re.marketValue)} • Miete/Tag ${fmtCredits(re.dailyRentIncome)}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                        Spacer(Modifier.height(8.dp))
                        if (re.ownerType == null) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrimaryActionButton("Privat kaufen", onClick = { vm.buyRealEstate(re.id, OrderOwnerType.PLAYER_PRIVATE) }, modifier = Modifier.weight(1f))
                                SecondaryActionButton("GAR kaufen", onClick = { vm.buyRealEstate(re.id, OrderOwnerType.GAR_TREASURY) }, accent = GarColors.RepublicRed, modifier = Modifier.weight(1f))
                            }
                        } else {
                            StatusPill(if (re.ownerType == OrderOwnerType.GAR_TREASURY) "Im GAR-Besitz" else "Im Privatbesitz", GarColors.MarketGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BankingAndMaSubScreen(state: SimulationState, vm: GameViewModel) {
    var subName by remember { mutableStateOf("GAR Orbital Logistics AG") }
    var subTicker by remember { mutableStateOf("GARL") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SurfaceCard {
                Text("Eigene Banken, Versicherungen & Kredite", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text("Banken: ${state.banks.size} • Versicherer: ${state.insurers.size} • Kredite: ${state.loans.size}", style = MaterialTheme.typography.bodySmall, color = GarColors.HoloBlue)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryActionButton("GAR-Bank gründen (5 Mio. Cr)", onClick = { vm.foundBank("GAR Republic Commercial Bank", 5_000_000.0, OrderOwnerType.GAR_TREASURY) }, modifier = Modifier.fillMaxWidth())
                    SecondaryActionButton("GAR-Versicherung gründen (3 Mio. Cr)", onClick = { vm.foundInsurer("GAR Fleet Assurance AG", 3_000_000.0, OrderOwnerType.GAR_TREASURY) }, modifier = Modifier.fillMaxWidth())
                    SecondaryActionButton("Kredit bei IGBC aufnehmen (10 Mio. Cr)", onClick = { vm.takeLoan("InterGalactic Banking Clan", 10_000_000.0, 360, OrderOwnerType.GAR_TREASURY, "GAR Flottenvermögen") }, accent = GarColors.WarningAmber, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            SurfaceCard {
                Text("Neue GAR-Tochtergesellschaft gründen", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = subName, onValueChange = { subName = it }, label = { Text("Firmenname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(value = subTicker, onValueChange = { subTicker = it.uppercase() }, label = { Text("Börsen-Ticker") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                PrimaryActionButton("Gründen & an die Börse bringen (3 Mio. Cr)", onClick = { vm.foundCompany(subName, subTicker, SectorType.LOGISTICS, ExchangeId.CORUSCANT_GALACTIC, 3_000_000.0, true, 0xFF38BDF8) }, modifier = Modifier.fillMaxWidth())
            }
        }
        item { SectionHeading("M&A Übernahmeangebote (51 % Kontrolle)") }
        val targets = state.companies.values.filter { it.id != "gar" && it.isListed && !it.isGarSubsidiary }.sortedBy { it.marketCap }.take(8)
        items(targets, key = { it.id }) { target ->
            val estCost = target.marketCap * 0.51 * 1.15
            SurfaceCard {
                Text("${target.name} (${target.ticker})", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                Text("Marktkap. ${fmtCredits(target.marketCap)} • Übernahmepreis (+15 %): ${fmtCredits(estCost)}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                Spacer(Modifier.height(8.dp))
                SecondaryActionButton("Übernahmeangebot abgeben", onClick = { vm.launchTakeoverOffer(target.id, 15.0) }, accent = GarColors.RepublicRed, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.sim.engine.MatchingEngine
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.components.*
import com.gar.galacticcapital.ui.navigation.AppNavigator
import com.gar.galacticcapital.ui.navigation.AppRoute
import com.gar.galacticcapital.ui.theme.*
import com.gar.galacticcapital.viewmodel.GameViewModel

/**
 * Tab 2: Börse – Clean Trade-Republic-style Market Overview.
 * GAR pinned at top, searchable list, filter/sort via Bottom Sheet,
 * tap any stock to open dedicated StockDetailScreen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketOverviewScreen(
    state: SimulationState,
    navigator: AppNavigator
) {
    var search by remember { mutableStateOf("") }
    var filterTab by remember { mutableIntStateOf(0) } // 0=Alle, 1=Watchlist, 2=Top-Mover
    var selectedExchange by remember { mutableStateOf<ExchangeId?>(null) }
    var sortBy by remember { mutableIntStateOf(0) } // 0=Marktkap, 1=Tagesänderung, 2=Kurs, 3=Name
    var showFilterSheet by remember { mutableStateOf(false) }

    val garComp = state.garCompany()
    val compositeIdx = state.sectorIndices.firstOrNull()

    val filtered = remember(state.companies, search, filterTab, selectedExchange, sortBy, state.personal.watchlistCompanyIds) {
        val base = state.companies.values.filter { c ->
            (search.isBlank() || c.name.contains(search, true) || c.ticker.contains(search, true)) &&
                (selectedExchange == null || c.exchangeId == selectedExchange) &&
                (filterTab != 1 || c.id in state.personal.watchlistCompanyIds)
        }
        when {
            filterTab == 2 -> base.sortedByDescending { kotlin.math.abs(it.dayChangePercent) }
            sortBy == 1 -> base.sortedByDescending { it.dayChangePercent }
            sortBy == 2 -> base.sortedByDescending { it.currentPrice }
            sortBy == 3 -> base.sortedBy { it.name }
            else -> base.sortedByDescending { it.marketCap }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Index & Depot Shortcut Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = compositeIdx?.nameDe ?: "Galactic 100",
                    value = "${"%.1f".format(compositeIdx?.currentValue ?: 1000.0)}",
                    subtitle = fmtPct(compositeIdx?.changePercent ?: 0.0),
                    valueColor = if ((compositeIdx?.changePercent ?: 0.0) >= 0) GarColors.MarketGreen else GarColors.MarketRed,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Mein Depot",
                    value = fmtCredits(state.privateStockPortfolioValue()),
                    subtitle = "${state.personal.holdings.size} Werte • ${state.openOrders.count { it.ownerType == OrderOwnerType.PLAYER_PRIVATE }} Orders",
                    valueColor = GarColors.HoloBlue,
                    modifier = Modifier.weight(1f),
                    onClick = { navigator.navigate(AppRoute.PortfolioAndOrders) }
                )
            }
        }

        // Search + Filter Sheet Button
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Aktie oder Ticker suchen (z.B. KDY, IGBC)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalIconButton(
                    onClick = { showFilterSheet = true },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = "Filter & Sortierung")
                }
            }
        }

        // Clean 3-option segment
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Alle (${state.companies.size})", "Watchlist", "Top-Mover").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = filterTab == idx,
                        onClick = { filterTab = idx },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                    )
                }
            }
        }

        // Pinned GAR Stock Card
        if (garComp != null && search.isBlank()) {
            item {
                SurfaceCard(
                    onClick = { navigator.navigate(AppRoute.StockDetail("gar")) },
                    containerColor = GarColors.PanelBgElevated
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                            CompanyAvatar(garComp.ticker, garComp.factionId, garComp.customLogoPrimaryHex, size = 44.dp)
                            Column {
                                Text("GAR • Angeheftet", style = MaterialTheme.typography.labelSmall, color = GarColors.HoloBlue)
                                Text(garComp.name, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                                Text("Marktkap. ${fmtCredits(garComp.marketCap)}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(fmtPrice(garComp.currentPrice), fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = GarColors.TextPrimary)
                            Spacer(Modifier.height(4.dp))
                            TrendPill(garComp.dayChangePercent)
                        }
                    }
                }
            }
        }

        // Clean Stock List
        items(filtered.filter { it.id != "gar" || search.isNotBlank() }, key = { it.id }) { comp ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 68.dp)
                    .clickable { navigator.navigate(AppRoute.StockDetail(comp.id)) },
                shape = RoundedCornerShape(12.dp),
                color = GarColors.PanelBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                        CompanyAvatar(comp.ticker, comp.factionId, comp.customLogoPrimaryHex)
                        Column {
                            Text(comp.name, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${comp.ticker} • ${comp.exchangeId.code} • ${comp.sector.labelDe}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(fmtPrice(comp.currentPrice), fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = GarColors.TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        TrendPill(comp.dayChangePercent)
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }, containerColor = GarColors.DeepNavy) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Sortierung & Börsenplatz", style = MaterialTheme.typography.titleLarge, color = GarColors.TextPrimary)
                Text("Sortieren nach", style = MaterialTheme.typography.titleSmall, color = GarColors.TextSecondary)
                listOf("Marktkapitalisierung", "Tagesveränderung (%)", "Aktienkurs", "Name (A–Z)").forEachIndexed { i, label ->
                    Row(
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).clickable { sortBy = i },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = sortBy == i, onClick = { sortBy = i })
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = GarColors.TextPrimary)
                    }
                }
                HorizontalDivider(color = GarColors.BorderHairline)
                Text("Börsenplatz", style = MaterialTheme.typography.titleSmall, color = GarColors.TextSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedExchange == null, onClick = { selectedExchange = null }, label = { Text("Alle") })
                    ExchangeId.entries.take(3).forEach { ex ->
                        FilterChip(selected = selectedExchange == ex, onClick = { selectedExchange = ex }, label = { Text(ex.code) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExchangeId.entries.drop(3).forEach { ex ->
                        FilterChip(selected = selectedExchange == ex, onClick = { selectedExchange = ex }, label = { Text(ex.code) })
                    }
                }
                PrimaryActionButton("Anwenden", onClick = { showFilterSheet = false }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Dedicated Trade-Republic-style Stock Detail Screen with fixed Buy / Sell primary bar.
 */
@Composable
fun StockDetailScreen(
    companyId: String,
    state: SimulationState,
    vm: GameViewModel,
    navigator: AppNavigator
) {
    val comp = state.companies[companyId] ?: return
    var subTab by remember { mutableIntStateOf(0) } // 0=Übersicht, 1=Orderbuch, 2=Unternehmen, 3=News
    var range by remember { mutableIntStateOf(40) }
    val candles = remember(comp.candles, range) { comp.candles.takeLast(range) }
    val indicators = remember(candles) { MatchingEngine.computeTechnicalIndicators(candles) }
    val orderBook = remember(state.openOrders, comp.id, comp.currentPrice) { MatchingEngine.getOrderBookSnapshot(state, comp.id) }
    val inWatchlist = comp.id in state.personal.watchlistCompanyIds
    val privateHolding = state.personal.holdings[comp.id]
    val garHolding = state.gar.treasuryHoldings[comp.id]

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                        CompanyAvatar(comp.ticker, comp.factionId, comp.customLogoPrimaryHex, size = 48.dp)
                        Column {
                            Text(comp.name, style = MaterialTheme.typography.titleLarge, color = GarColors.TextPrimary)
                            Text("${comp.ticker} • ${comp.exchangeId.displayNameDe}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                        }
                    }
                    IconButton(onClick = { vm.toggleWatchlist(comp.id) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (inWatchlist) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Watchlist",
                            tint = if (inWatchlist) GarColors.WarningAmber else GarColors.TextSecondary
                        )
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(fmtPrice(comp.currentPrice), fontSize = 32.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = GarColors.TextPrimary)
                    TrendPill(comp.dayChangePercent)
                }
            }

            item {
                CandlestickChart(candles = candles, indicators = indicators, modifier = Modifier.fillMaxWidth().height(190.dp))
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10 to "10T", 40 to "40T", 90 to "90T", 180 to "ALLE").forEach { (d, lbl) ->
                        FilterChip(selected = range == d, onClick = { range = d }, label = { Text(lbl) }, modifier = Modifier.weight(1f))
                    }
                }
            }

            // Segmented Tabs
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Übersicht", "Orderbuch", "Firma", "News").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = subTab == idx,
                            onClick = { subTab = idx },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                        )
                    }
                }
            }

            when (subTab) {
                0 -> {
                    if (privateHolding != null || garHolding != null) {
                        item {
                            SurfaceCard(containerColor = GarColors.PanelBgElevated) {
                                Text("Ihr Bestand", style = MaterialTheme.typography.titleSmall, color = GarColors.HoloCyan)
                                Spacer(Modifier.height(6.dp))
                                if (privateHolding != null) {
                                    val pnl = (comp.currentPrice - privateHolding.averageCostBasis) * privateHolding.shares
                                    Text("Privatdepot: ${privateHolding.shares} Stk. • Wert ${fmtCredits(privateHolding.shares * comp.currentPrice)} (${fmtCredits(pnl)})", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
                                }
                                if (garHolding != null) {
                                    Text("GAR Treasury: ${garHolding.shares} Stk. • Wert ${fmtCredits(garHolding.shares * comp.currentPrice)}", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)
                                }
                            }
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("Marktkapitalisierung", fmtCredits(comp.marketCap), modifier = Modifier.weight(1f))
                            StatTile("KGV / Dividende", "${"%.1f".format(comp.peRatio)} / ${"%.1f".format(comp.dividendYieldAnnual * 100)}%", modifier = Modifier.weight(1f))
                        }
                    }
                    item {
                        val lastRsi = indicators.rsi14.lastOrNull { it != null }
                        val lastMacd = indicators.macdLine.lastOrNull { it != null }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("RSI (14)", lastRsi?.let { "%.1f".format(it) } ?: "–", modifier = Modifier.weight(1f))
                            StatTile("MACD / Rating", "${lastMacd?.let { "%.2f".format(it) } ?: "–"} • ${comp.creditRating}", modifier = Modifier.weight(1f))
                        }
                    }
                }
                1 -> {
                    item {
                        SurfaceCard {
                            Text("Live-Orderbuch (Preis-Zeit-Priorität)", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                            Spacer(Modifier.height(8.dp))
                            OrderBookDepthView(orderBook, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
                2 -> {
                    item {
                        SurfaceCard {
                            Text("Unternehmensprofil", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                            Spacer(Modifier.height(6.dp))
                            Text(comp.descriptionDe, style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)
                            Spacer(Modifier.height(10.dp))
                            Text("Branche: ${comp.sector.labelDe}", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
                            Text("Fraktion: ${comp.factionId.displayNameDe}", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
                            Text("Umsatz (Quartal): ${fmtCredits(comp.quarterlyRevenue)}", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextPrimary)
                            Text("Gewinn (Quartal): ${fmtCredits(comp.quarterlyNetIncome)}", style = MaterialTheme.typography.bodyMedium, color = GarColors.MarketGreen)
                            Text("Auftragsbestand: ${fmtCredits(comp.contractBacklog)}", style = MaterialTheme.typography.bodyMedium, color = GarColors.HoloBlue)
                            Text("Kasse / Schulden: ${fmtCredits(comp.cash)} / ${fmtCredits(comp.totalDebt)}", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)
                        }
                    }
                }
                3 -> {
                    val relNews = state.news.filter { comp.id in it.affectedCompanyIds }.take(10)
                    item {
                        SurfaceCard {
                            if (relNews.isEmpty()) {
                                Text("Aktuell keine spezifischen Meldungen zu ${comp.ticker}.", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextMuted)
                            } else {
                                relNews.forEachIndexed { idx, art ->
                                    if (idx > 0) HorizontalDivider(color = GarColors.BorderHairline, modifier = Modifier.padding(vertical = 8.dp))
                                    Text(art.titleDe, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                                    Text("${art.dateFormatted} • ${art.aiEvaluationDe}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fixed Bottom Primary Buy / Sell Action Bar (48dp+ touch targets)
        Surface(color = GarColors.DeepNavy, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrimaryActionButton(
                    text = "Kaufen",
                    onClick = { navigator.navigate(AppRoute.OrderTicket(comp.id, OrderSide.BUY)) },
                    containerColor = GarColors.MarketGreen,
                    contentColor = GarColors.Obsidian,
                    modifier = Modifier.weight(1f)
                )
                PrimaryActionButton(
                    text = "Verkaufen",
                    onClick = { navigator.navigate(AppRoute.OrderTicket(comp.id, OrderSide.SELL)) },
                    containerColor = GarColors.MarketRed,
                    contentColor = GarColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Clean Trade-Republic-style Order Ticket with collapsible Advanced Options.
 */
@Composable
fun OrderTicketScreen(
    companyId: String,
    initialSide: OrderSide,
    state: SimulationState,
    vm: GameViewModel,
    navigator: AppNavigator
) {
    val comp = state.companies[companyId] ?: return
    var side by remember { mutableStateOf(initialSide) }
    var ownerType by remember { mutableStateOf(OrderOwnerType.PLAYER_PRIVATE) }
    var qtyText by remember { mutableStateOf("100") }
    var showAdvanced by remember { mutableStateOf(false) }
    var orderType by remember { mutableStateOf(OrderType.MARKET) }
    var limitText by remember { mutableStateOf("%.2f".format(comp.currentPrice)) }
    var triggerText by remember { mutableStateOf("%.2f".format(comp.currentPrice * 0.95)) }
    var isShort by remember { mutableStateOf(false) }
    var leverage by remember { mutableDoubleStateOf(1.0) }

    val qty = qtyText.toLongOrNull() ?: 0L
    val effPrice = if (orderType == OrderType.LIMIT) (limitText.toDoubleOrNull() ?: comp.currentPrice) else comp.currentPrice
    val gross = qty * effPrice
    val fee = gross * 0.001
    val requiredCash = (gross / leverage) + fee

    val availCash = if (ownerType == OrderOwnerType.PLAYER_PRIVATE) state.personal.cash else state.gar.treasuryCash
    val availShares = if (ownerType == OrderOwnerType.PLAYER_PRIVATE) {
        state.personal.holdings[comp.id]?.shares ?: 0L
    } else {
        state.gar.treasuryHoldings[comp.id]?.shares ?: 0L
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SurfaceCard {
                Text("${comp.ticker} • ${comp.name}", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("Aktueller Kurs: ${fmtPrice(comp.currentPrice)}", fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = GarColors.HoloBlue)
            }
        }

        // Buy / Sell Toggle
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = side == OrderSide.BUY,
                    onClick = { side = OrderSide.BUY; isShort = false },
                    label = { Text("Kaufen") },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                )
                FilterChip(
                    selected = side == OrderSide.SELL,
                    onClick = { side = OrderSide.SELL },
                    label = { Text("Verkaufen") },
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                )
            }
        }

        // Account Selector (Clear separation!)
        item {
            SurfaceCard {
                Text("Konto wählen", style = MaterialTheme.typography.titleSmall, color = GarColors.TextSecondary)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = ownerType == OrderOwnerType.PLAYER_PRIVATE,
                        onClick = { ownerType = OrderOwnerType.PLAYER_PRIVATE },
                        label = { Text("Privatdepot") },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    )
                    FilterChip(
                        selected = ownerType == OrderOwnerType.GAR_TREASURY,
                        onClick = { ownerType = OrderOwnerType.GAR_TREASURY },
                        label = { Text("GAR-Kasse") },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Verfügbares Geld: ${fmtCredits(availCash)} • Bestand: $availShares Stk.",
                    style = MaterialTheme.typography.bodySmall,
                    color = GarColors.HoloCyan
                )
            }
        }

        // Quantity + Quick Amounts
        item {
            SurfaceCard {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Stückzahl") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10L, 100L, 500L, 1_000L).forEach { preset ->
                        OutlinedButton(
                            onClick = { qtyText = preset.toString() },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("$preset", fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Cost Preview
        item {
            SurfaceCard(containerColor = GarColors.PanelBgElevated) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Orderwert", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)
                    Text(fmtCredits(gross), fontFamily = FontFamily.Monospace, color = GarColors.TextPrimary)
                }
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Gebühren (0,1 %)", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)
                    Text(fmtCredits(fee), fontFamily = FontFamily.Monospace, color = GarColors.TextSecondary)
                }
                HorizontalDivider(color = GarColors.BorderHairline, modifier = Modifier.padding(vertical = 8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Gesamtbetrag", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                    Text(fmtCredits(requiredCash), fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = GarColors.HoloBlue)
                }
            }
        }

        // Collapsible Advanced Order Options (Progressive Disclosure!)
        item {
            SurfaceCard(onClick = { showAdvanced = !showAdvanced }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Erweiterte Orderoptionen", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                        Text("Limit, Stop-Loss, Trailing-Stop, Hebel, Leerverkauf, OTC & Sparplan", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                    }
                    Icon(if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = GarColors.HoloBlue)
                }
                if (showAdvanced) {
                    Spacer(Modifier.height(12.dp))
                    Text("Ordertyp", style = MaterialTheme.typography.labelMedium, color = GarColors.TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    OrderType.entries.chunked(3).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { t ->
                                FilterChip(selected = orderType == t, onClick = { orderType = t }, label = { Text(t.labelDe, fontSize = 12.sp) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (orderType == OrderType.LIMIT) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = limitText, onValueChange = { limitText = it }, label = { Text("Limitpreis (Cr)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    if (orderType == OrderType.STOP_LOSS || orderType == OrderType.TAKE_PROFIT) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = triggerText, onValueChange = { triggerText = it }, label = { Text("Triggerpreis (Cr)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Hebel (Margin): ${leverage.toInt()}×", style = MaterialTheme.typography.labelMedium, color = GarColors.TextSecondary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1.0, 2.0, 3.0, 5.0).forEach { lev ->
                            FilterChip(selected = leverage == lev, onClick = { leverage = lev }, label = { Text("${lev.toInt()}×") }, modifier = Modifier.weight(1f))
                        }
                    }
                    if (side == OrderSide.SELL) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                            Checkbox(checked = isShort, onCheckedChange = { isShort = it })
                            Text("Als Leerverkauf (50 % Sicherheit)", style = MaterialTheme.typography.bodyMedium, color = GarColors.WarningAmber)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryActionButton("OTC-Block (2.500×)", onClick = { vm.executeOtcBlock(comp.id, ownerType, side, 2_500L); navigator.popBack() }, modifier = Modifier.weight(1f))
                        SecondaryActionButton("Sparplan (DCA)", onClick = { vm.addAutoStrategy(comp.id, AutoStrategyType.DCA, 250_000.0, 5); navigator.popBack() }, accent = GarColors.WarningAmber, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Primary Confirmation Button
        item {
            PrimaryActionButton(
                text = "${side.labelDe} bestätigen ($qty× ${comp.ticker})",
                onClick = {
                    vm.submitOrder(
                        companyId = comp.id,
                        ownerType = ownerType,
                        side = side,
                        type = orderType,
                        quantity = qty,
                        limitPrice = if (orderType == OrderType.LIMIT) limitText.toDoubleOrNull() else null,
                        triggerPrice = if (orderType == OrderType.STOP_LOSS || orderType == OrderType.TAKE_PROFIT) triggerText.toDoubleOrNull() else null,
                        trailingPercent = if (orderType == OrderType.TRAILING_STOP) 0.05 else null,
                        isShortSell = isShort,
                        leverage = leverage
                    )
                    navigator.popBack()
                },
                enabled = qty > 0L,
                containerColor = if (side == OrderSide.BUY) GarColors.MarketGreen else GarColors.MarketRed,
                contentColor = if (side == OrderSide.BUY) GarColors.Obsidian else GarColors.TextPrimary,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Dedicated Portfolio, Open Orders, Shorts & Margin screen.
 */
@Composable
fun PortfolioAndOrdersScreen(
    state: SimulationState,
    vm: GameViewModel,
    navigator: AppNavigator
) {
    val myOrders = state.openOrders.filter { it.ownerType == OrderOwnerType.PLAYER_PRIVATE || it.ownerType == OrderOwnerType.GAR_TREASURY }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Privates Bargeld", fmtCredits(state.personal.cash), valueColor = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                StatTile("Realisierter G/V", fmtCredits(state.personal.realizedPnl), subtitle = "Dividenden ${fmtCredits(state.personal.totalDividendsReceived)}", modifier = Modifier.weight(1f))
            }
        }

        item { SectionHeading("Privates Aktiendepot (${state.personal.holdings.size})") }
        if (state.personal.holdings.isEmpty()) {
            item {
                SurfaceCard {
                    Text("Noch keine Aktien im Privatdepot.", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)
                }
            }
        } else {
            items(state.personal.holdings.values.toList(), key = { it.companyId }) { h ->
                val comp = state.companies[h.companyId]
                val price = comp?.currentPrice ?: h.averageCostBasis
                val pnl = (price - h.averageCostBasis) * h.shares
                SurfaceCard(onClick = { navigator.navigate(AppRoute.StockDetail(h.companyId)) }) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${comp?.ticker ?: h.companyId} • ${comp?.name ?: ""}", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                            Text("${h.shares} Stk. • Ø ${fmtPrice(h.averageCostBasis)}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(fmtCredits(h.shares * price), fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = GarColors.TextPrimary)
                            Text(fmtCredits(pnl), fontSize = 13.sp, fontFamily = FontFamily.Monospace, color = if (pnl >= 0) GarColors.MarketGreen else GarColors.MarketRed)
                        }
                    }
                }
            }
        }

        item { SectionHeading("Offene Orders (${myOrders.size})") }
        if (myOrders.isEmpty()) {
            item {
                SurfaceCard {
                    Text("Keine offenen Limit- oder Stop-Orders.", style = MaterialTheme.typography.bodyMedium, color = GarColors.TextSecondary)
                }
            }
        } else {
            items(myOrders, key = { it.id }) { ord ->
                SurfaceCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ord.side.labelDe} ${ord.remainingQuantity}/${ord.quantity}× ${state.companies[ord.companyId]?.ticker}", style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                            Text("${ord.type.labelDe} • ${if (ord.ownerType == OrderOwnerType.GAR_TREASURY) "GAR-Kasse" else "Privat"}", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                        }
                        SecondaryActionButton("Storno", onClick = { vm.cancelOrder(ord.id) }, accent = GarColors.MarketRed)
                    }
                }
            }
        }
    }
}

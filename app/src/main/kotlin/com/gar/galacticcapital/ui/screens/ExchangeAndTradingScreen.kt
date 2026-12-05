package com.gar.galacticcapital.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.sim.engine.MatchingEngine
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.components.*
import com.gar.galacticcapital.ui.theme.*
import com.gar.galacticcapital.viewmodel.GameViewModel

@Composable
fun ExchangeAndTradingScreen(
    state: SimulationState,
    vm: GameViewModel
) {
    var selectedCompanyId by remember { mutableStateOf("gar") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedExchange by remember { mutableStateOf<ExchangeId?>(null) }
    var onlyWatchlist by remember { mutableStateOf(false) }

    // Order ticket state
    var ownerType by remember { mutableStateOf(OrderOwnerType.PLAYER_PRIVATE) }
    var orderSide by remember { mutableStateOf(OrderSide.BUY) }
    var orderType by remember { mutableStateOf(OrderType.MARKET) }
    var qtyText by remember { mutableStateOf("100") }
    var limitText by remember { mutableStateOf("") }
    var triggerText by remember { mutableStateOf("") }
    var isShort by remember { mutableStateOf(false) }
    var leverage by remember { mutableDoubleStateOf(1.0) }

    val selectedCompany = state.companies[selectedCompanyId] ?: state.companies.values.first()
    val filteredCompanies = remember(state.companies, searchQuery, selectedExchange, onlyWatchlist, state.personal.watchlistCompanyIds) {
        state.companies.values
            .filter { c ->
                (searchQuery.isBlank() || c.name.contains(searchQuery, true) || c.ticker.contains(searchQuery, true)) &&
                    (selectedExchange == null || c.exchangeId == selectedExchange) &&
                    (!onlyWatchlist || c.id in state.personal.watchlistCompanyIds)
            }
            .sortedByDescending { if (it.id == "gar") Double.MAX_VALUE else it.marketCap }
    }

    val indicators = remember(selectedCompany.candles) { MatchingEngine.computeTechnicalIndicators(selectedCompany.candles) }
    val orderBook = remember(state.openOrders, selectedCompany.id, selectedCompany.currentPrice) {
        MatchingEngine.getOrderBookSnapshot(state, selectedCompany.id)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Active Company Profile + Candlestick Chart
        item {
            val changeColor = if (selectedCompany.dayChangePercent >= 0) GarColors.MarketGreen else GarColors.MarketRed
            TerminalPanel(
                title = "${selectedCompany.ticker} • ${selectedCompany.name}",
                accentColor = changeColor,
                trailing = {
                    val inWl = selectedCompany.id in state.personal.watchlistCompanyIds
                    TerminalButton(if (inWl) "★ Watchlist" else "☆ Merken", onClick = { vm.toggleWatchlist(selectedCompany.id) })
                }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCell("Kurs", fmtPrice(selectedCompany.currentPrice), Modifier.weight(1f), subValue = fmtPct(selectedCompany.dayChangePercent), valueColor = changeColor)
                    MetricCell("Marktkap.", fmtCredits(selectedCompany.marketCap), Modifier.weight(1f), subValue = "KGV ${"%.1f".format(selectedCompany.peRatio)}")
                    MetricCell("Börse / Sektor", selectedCompany.exchangeId.code, Modifier.weight(1f), subValue = selectedCompany.sector.labelDe.take(14))
                }
                Spacer(Modifier.height(6.dp))
                Text(selectedCompany.descriptionDe, color = GarColors.TextSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                CandlestickChart(
                    candles = selectedCompany.candles,
                    indicators = indicators,
                    modifier = Modifier.fillMaxWidth().height(175.dp)
                )
                Spacer(Modifier.height(4.dp))
                val lastRsi = indicators.rsi14.lastOrNull { it != null }
                val lastMacd = indicators.macdLine.lastOrNull { it != null }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("RSI(14): ${lastRsi?.let { "%.1f".format(it) } ?: "–"}  |  MACD: ${lastMacd?.let { "%.2f".format(it) } ?: "–"}", color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    Text("Dividende: ${"%.1f".format(selectedCompany.dividendYieldAnnual * 100)}%  |  Rating: ${selectedCompany.creditRating}", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // Order Book + Trading Ticket
        item {
            TerminalPanel(title = "Orderbuch & Trading-Engine (${selectedCompany.ticker})") {
                OrderBookDepthView(orderBook, modifier = Modifier.fillMaxWidth())
                HorizontalDivider(color = GarColors.BorderHairline, modifier = Modifier.padding(vertical = 8.dp))

                // Account selector (Private vs GAR Treasury)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TerminalButton(
                        "Privatkonto (${fmtCredits(state.personal.cash)})",
                        onClick = { ownerType = OrderOwnerType.PLAYER_PRIVATE },
                        accent = if (ownerType == OrderOwnerType.PLAYER_PRIVATE) GarColors.HoloCyan else GarColors.TextMuted,
                        modifier = Modifier.weight(1f)
                    )
                    TerminalButton(
                        "GAR Treasury (${fmtCredits(state.gar.treasuryCash)})",
                        onClick = { ownerType = OrderOwnerType.GAR_TREASURY },
                        accent = if (ownerType == OrderOwnerType.GAR_TREASURY) GarColors.RepublicRed else GarColors.TextMuted,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))

                // Buy / Sell
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TerminalButton("KAUFEN", onClick = { orderSide = OrderSide.BUY; isShort = false }, accent = if (orderSide == OrderSide.BUY) GarColors.MarketGreen else GarColors.TextMuted, modifier = Modifier.weight(1f))
                    TerminalButton("VERKAUFEN", onClick = { orderSide = OrderSide.SELL; isShort = false }, accent = if (orderSide == OrderSide.SELL && !isShort) GarColors.MarketRed else GarColors.TextMuted, modifier = Modifier.weight(1f))
                    TerminalButton("LEERVERKAUF", onClick = { orderSide = OrderSide.SELL; isShort = true }, accent = if (isShort) GarColors.WarningAmber else GarColors.TextMuted, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))

                // Order Types
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OrderType.entries.forEach { t ->
                        TerminalButton(
                            t.labelDe,
                            onClick = { orderType = t },
                            accent = if (orderType == t) GarColors.HoloBlue else GarColors.TextMuted
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Stückzahl", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (orderType == OrderType.LIMIT) {
                        OutlinedTextField(
                            value = limitText,
                            onValueChange = { limitText = it },
                            label = { Text("Limit Cr", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    } else if (orderType == OrderType.STOP_LOSS || orderType == OrderType.TAKE_PROFIT) {
                        OutlinedTextField(
                            value = triggerText,
                            onValueChange = { triggerText = it },
                            label = { Text("Trigger Cr", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))

                // Leverage selector
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("HEBEL:", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    listOf(1.0, 2.0, 3.0, 5.0).forEach { lev ->
                        TerminalButton("${lev.toInt()}×", onClick = { leverage = lev }, accent = if (leverage == lev) GarColors.WarningAmber else GarColors.TextMuted)
                    }
                }
                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TerminalButton(
                        "ORDER AUSFÜHREN",
                        onClick = {
                            val qty = qtyText.toLongOrNull() ?: 0L
                            val lim = limitText.toDoubleOrNull() ?: selectedCompany.currentPrice
                            val trig = triggerText.toDoubleOrNull() ?: selectedCompany.currentPrice
                            vm.submitOrder(
                                companyId = selectedCompany.id,
                                ownerType = ownerType,
                                side = orderSide,
                                type = orderType,
                                quantity = qty,
                                limitPrice = if (orderType == OrderType.LIMIT) lim else null,
                                triggerPrice = if (orderType == OrderType.STOP_LOSS || orderType == OrderType.TAKE_PROFIT) trig else null,
                                trailingPercent = if (orderType == OrderType.TRAILING_STOP) 0.05 else null,
                                isShortSell = isShort,
                                leverage = leverage
                            )
                        },
                        accent = if (orderSide == OrderSide.BUY) GarColors.MarketGreen else GarColors.MarketRed,
                        modifier = Modifier.weight(1f)
                    )
                    TerminalButton(
                        "OTC-BLOCK (2.500×)",
                        onClick = { vm.executeOtcBlock(selectedCompany.id, ownerType, orderSide, 2_500L) },
                        accent = GarColors.HoloBlue
                    )
                    TerminalButton(
                        "AUTO-DCA",
                        onClick = { vm.addAutoStrategy(selectedCompany.id, AutoStrategyType.DCA, 250_000.0, 5) },
                        accent = GarColors.WarningAmber
                    )
                }
            }
        }

        // Open Orders & Recent Trades
        if (state.openOrders.any { it.ownerType == OrderOwnerType.PLAYER_PRIVATE || it.ownerType == OrderOwnerType.GAR_TREASURY }) {
            item {
                TerminalPanel(title = "Eigene offene Orders") {
                    state.openOrders.filter { it.ownerType == OrderOwnerType.PLAYER_PRIVATE || it.ownerType == OrderOwnerType.GAR_TREASURY }.forEach { ord ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${ord.side.labelDe} ${ord.remainingQuantity}/${ord.quantity}× ${state.companies[ord.companyId]?.ticker} (${ord.type.labelDe})", color = GarColors.TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            TerminalButton("Storno", onClick = { vm.cancelOrder(ord.id) }, accent = GarColors.MarketRed)
                        }
                    }
                }
            }
        }

        // Market Overview Table (106+ Companies)
        item {
            TerminalPanel(title = "Galaktische Börsenübersicht (${filteredCompanies.size} / ${state.companies.size} Unternehmen)") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Suche nach Name oder Ticker (z.B. GAR, KDY, IGBC)", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TerminalButton("Alle", onClick = { selectedExchange = null; onlyWatchlist = false }, accent = if (selectedExchange == null && !onlyWatchlist) GarColors.HoloBlue else GarColors.TextMuted)
                    TerminalButton("★ Watchlist", onClick = { onlyWatchlist = !onlyWatchlist }, accent = if (onlyWatchlist) GarColors.WarningAmber else GarColors.TextMuted)
                    ExchangeId.entries.forEach { ex ->
                        TerminalButton(ex.code, onClick = { selectedExchange = ex; onlyWatchlist = false }, accent = if (selectedExchange == ex) GarColors.HoloBlue else GarColors.TextMuted)
                    }
                }
            }
        }

        items(filteredCompanies, key = { it.id }) { comp ->
            val col = if (comp.dayChangePercent >= 0) GarColors.MarketGreen else GarColors.MarketRed
            val isSel = comp.id == selectedCompanyId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isSel) GarColors.PanelBgElevated else GarColors.PanelBg, RoundedCornerShape(2.dp))
                    .border(1.dp, if (isSel) GarColors.HoloBlue else GarColors.BorderHairline, RoundedCornerShape(2.dp))
                    .clickable { selectedCompanyId = comp.id }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    CompanyLogoBadge(comp.ticker, comp.factionId, comp.customLogoPrimaryHex)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(comp.name, color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            if (!comp.isListed) StatusBadge("Ab ${-comp.availableFromYear} VSY", GarColors.WarningAmber)
                        }
                        Text("${comp.exchangeId.code} • ${comp.sector.labelDe} • MCap ${fmtCredits(comp.marketCap)}", color = GarColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(fmtPrice(comp.currentPrice), color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    Text(fmtPct(comp.dayChangePercent), color = col, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

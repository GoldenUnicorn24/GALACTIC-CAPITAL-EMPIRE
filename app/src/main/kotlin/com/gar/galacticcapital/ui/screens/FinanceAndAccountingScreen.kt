package com.gar.galacticcapital.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.sim.engine.AccountingEngine
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.components.*
import com.gar.galacticcapital.ui.theme.*
import com.gar.galacticcapital.viewmodel.GameViewModel

@Composable
fun FinanceAndAccountingScreen(
    state: SimulationState,
    vm: GameViewModel
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Buchhaltung & GAR", "Privatdepot", "Anleihen & ETFs", "Derivate & FX", "Banken & Immobilien")
    val st = remember(state.gar, state.date.totalDaysElapsed) { AccountingEngine.computeStatements(state.gar, state.date.totalDaysElapsed) }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEachIndexed { idx, label ->
                TerminalButton(label, onClick = { tab = idx }, accent = if (tab == idx) GarColors.HoloBlue else GarColors.TextMuted)
            }
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (tab) {
                0 -> {
                    // Double-Entry Accounting: Bilanz, GuV, Cashflow, Divisions, Corporate Actions
                    item {
                        TerminalPanel(title = "Doppelte Buchführung • Bilanz & GuV (GAR Konzern)", accentColor = GarColors.HoloBlue) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetricCell("Aktiva Gesamt", fmtCredits(st.totalAssets), Modifier.weight(1f))
                                MetricCell("Verbindlichkeiten", fmtCredits(st.totalLiabilities), Modifier.weight(1f), valueColor = GarColors.WarningAmber)
                                MetricCell("Eigenkapital", fmtCredits(st.totalEquity), Modifier.weight(1f), valueColor = GarColors.MarketGreen)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetricCell("Umsatzerlöse", fmtCredits(st.totalRevenue), Modifier.weight(1f))
                                MetricCell("Aufwendungen", fmtCredits(st.totalExpenses), Modifier.weight(1f))
                                MetricCell("Periodenergebnis", fmtCredits(st.netIncome), Modifier.weight(1f), valueColor = if (st.netIncome >= 0) GarColors.MarketGreen else GarColors.MarketRed)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetricCell("Operativer CF", fmtCredits(st.operatingCashFlow), Modifier.weight(1f))
                                MetricCell("Investitions-CF", fmtCredits(st.investingCashFlow), Modifier.weight(1f))
                                MetricCell("Finanzierungs-CF", fmtCredits(st.financingCashFlow), Modifier.weight(1f))
                            }
                        }
                    }

                    item {
                        TerminalPanel(title = "GAR Kapitalmaßnahmen & Konzernsteuerung", accentColor = GarColors.RepublicRed) {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TerminalButton("Dividende 1,00 Cr", onClick = { vm.payGarDividend(1.0) }, accent = GarColors.MarketGreen)
                                TerminalButton("Aktiensplit 2:1", onClick = { vm.splitGarStock(2) })
                                TerminalButton("Kapitalerhöhung +100k", onClick = { vm.raiseGarCapital(100_000L, state.garCompany()?.currentPrice ?: 100.0) })
                                TerminalButton("Rückkauf 25k", onClick = { vm.buybackGarShares(25_000L) }, accent = GarColors.WarningAmber)
                                TerminalButton("Privat → GAR (+2 Mio.)", onClick = { vm.injectCapitalToGar(2_000_000.0) }, accent = GarColors.HoloCyan)
                            }
                            Spacer(Modifier.height(8.dp))
                            var subName by remember { mutableStateOf("GAR Orbital Logistics AG") }
                            var subTicker by remember { mutableStateOf("GARL") }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(value = subName, onValueChange = { subName = it }, label = { Text("Neue Tochtergesellschaft", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = subTicker, onValueChange = { subTicker = it }, label = { Text("Ticker", fontSize = 10.sp) }, singleLine = true, modifier = Modifier.width(86.dp))
                            }
                            Spacer(Modifier.height(4.dp))
                            TerminalButton(
                                "Tochter gründen & Börsengang (3 Mio. Cr)",
                                onClick = { vm.foundCompany(subName, subTicker, SectorType.LOGISTICS, ExchangeId.CORUSCANT_GALACTIC, 3_000_000.0, true, 0xFF38BDF8) },
                                accent = GarColors.HoloBlue
                            )
                        }
                    }

                    item {
                        TerminalPanel(title = "9 GAR-Geschäftsbereiche") {
                            state.gar.divisions.forEach { div ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(div.id.displayName, color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("${div.id.roleDe} • Personal: ${div.personnelCount}", color = GarColors.TextSecondary, fontSize = 10.sp)
                                    }
                                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                        Text("Budget ${fmtCredits(div.allocatedBudget)}", color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                        Text("Effizienz ${(div.efficiencyRating * 100).toInt()}%", color = GarColors.MarketGreen, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                                HorizontalDivider(color = GarColors.BorderHairline)
                            }
                        }
                    }

                    item {
                        TerminalPanel(title = "Buchungsjournal (Letzte 25 Buchungssätze)") {
                            state.gar.journalEntries.takeLast(25).reversed().forEach { je ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("[${je.dateFormatted}] ${je.descriptionDe}", color = if (je.isEditorIntervention) GarColors.WarningAmber else GarColors.TextPrimary, fontSize = 10.sp, modifier = Modifier.weight(1f))
                                    Text(fmtCredits(je.totalDebit), color = GarColors.HoloBlue, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        TerminalPanel(title = "Privates Aktiendepot & Vermögen (${state.personal.commanderName})", accentColor = GarColors.HoloCyan) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetricCell("Bargeld", fmtCredits(state.personal.cash), Modifier.weight(1f), valueColor = GarColors.MarketGreen)
                                MetricCell("Realisierter G/V", fmtCredits(state.personal.realizedPnl), Modifier.weight(1f))
                                MetricCell("Dividenden", fmtCredits(state.personal.totalDividendsReceived), Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            state.personal.holdings.values.forEach { h ->
                                val comp = state.companies[h.companyId]
                                val price = comp?.currentPrice ?: h.averageCostBasis
                                val valNow = h.shares * price
                                val pnl = (price - h.averageCostBasis) * h.shares
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("${comp?.ticker ?: h.companyId} • ${comp?.name ?: ""}", color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("${h.shares} Stk. @ Ø ${fmtPrice(h.averageCostBasis)}", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                                        Text(fmtCredits(valNow), color = GarColors.TextPrimary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        Text(fmtCredits(pnl), color = if (pnl >= 0) GarColors.MarketGreen else GarColors.MarketRed, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                                HorizontalDivider(color = GarColors.BorderHairline)
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        TerminalPanel(title = "Staats- & Unternehmensanleihen") {
                            state.bonds.values.forEach { b ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(b.nameDe, color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${b.type.labelDe} • Kupon ${"%.1f".format(b.couponRateAnnual * 100)}% • Rating ${b.rating} • Kurs ${fmtPrice(b.marketPrice)}", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TerminalButton("+100", onClick = { vm.buyBond(b.id, 100L) }, accent = GarColors.MarketGreen)
                                        TerminalButton("-100", onClick = { vm.sellBond(b.id, 100L) }, accent = GarColors.MarketRed)
                                    }
                                }
                                HorizontalDivider(color = GarColors.BorderHairline)
                            }
                        }
                    }
                    item {
                        TerminalPanel(title = "ETFs & Branchenfonds") {
                            state.etfs.values.forEach { etf ->
                                val held = state.personal.etfHoldings[etf.id] ?: 0L
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${etf.ticker} • ${etf.nameDe}", color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("NAV ${fmtPrice(etf.navPrice)} (${fmtPct(etf.changePercent)}) • Bestand: $held", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TerminalButton("+500", onClick = { vm.tradeEtf(etf.id, 500L, true) }, accent = GarColors.MarketGreen)
                                        TerminalButton("-500", onClick = { vm.tradeEtf(etf.id, 500L, false) }, accent = GarColors.MarketRed)
                                    }
                                }
                                HorizontalDivider(color = GarColors.BorderHairline)
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        TerminalPanel(title = "Optionen & Rohstoff-Futures") {
                            val garPrice = state.garCompany()?.currentPrice ?: 100.0
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TerminalButton("GAR Call +10 (30T)", onClick = { vm.buyOption("gar", OptionKind.CALL, garPrice * 1.02, 30L, 10L) }, accent = GarColors.MarketGreen, modifier = Modifier.weight(1f))
                                TerminalButton("GAR Put +10 (30T)", onClick = { vm.buyOption("gar", OptionKind.PUT, garPrice * 0.98, 30L, 10L) }, accent = GarColors.MarketRed, modifier = Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TerminalButton("Durastahl Future Long", onClick = { vm.openFuture(CommodityType.DURASTEEL, OrderSide.BUY, 500.0, 30L) }, modifier = Modifier.weight(1f))
                                TerminalButton("Tibanna Future Long", onClick = { vm.openFuture(CommodityType.TIBANNA_GAS, OrderSide.BUY, 300.0, 30L) }, modifier = Modifier.weight(1f))
                            }
                            if (state.personal.optionPositions.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                state.personal.optionPositions.forEach { opt ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${opt.kind.labelDe} ${state.companies[opt.companyId]?.ticker} Strike ${fmtPrice(opt.strikePrice)} (${opt.contracts} Kontr.)", color = GarColors.TextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                        TerminalButton("Ausüben", onClick = { vm.exerciseOption(opt.id) })
                                    }
                                }
                            }
                            if (state.personal.futurePositions.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                state.personal.futurePositions.forEach { fut ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Future ${fut.commodity.labelDe} ${fut.units.toInt()} @ ${fmtPrice(fut.entryPrice)}", color = GarColors.TextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                        TerminalButton("Schließen", onClick = { vm.closeFuture(fut.id) }, accent = GarColors.WarningAmber)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        TerminalPanel(title = "Galaktische Währungsmärkte (FX)") {
                            state.currencies.values.filter { it.code != "CRED" }.forEach { fx ->
                                val bal = state.personal.currencyBalances[fx.code] ?: 0.0
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${fx.code} • ${fx.nameDe}", color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Kurs: ${"%.4f".format(fx.rateToRepublicCredit)} Cr (${fmtPct(fx.changePercent)}) • Bestand: ${bal.toLong()}", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TerminalButton("+100k", onClick = { vm.tradeFx(fx.code, 100_000.0, true) }, accent = GarColors.MarketGreen)
                                        TerminalButton("-100k", onClick = { vm.tradeFx(fx.code, 100_000.0, false) }, accent = GarColors.MarketRed)
                                    }
                                }
                                HorizontalDivider(color = GarColors.BorderHairline)
                            }
                        }
                    }
                }

                4 -> {
                    item {
                        TerminalPanel(title = "Eigene Banken, Versicherungen & Kredite", accentColor = GarColors.WarningAmber) {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TerminalButton("GAR-Bank gründen (5 Mio.)", onClick = { vm.foundBank("GAR Republic Commercial Bank", 5_000_000.0, OrderOwnerType.GAR_TREASURY) })
                                TerminalButton("GAR-Versicherung (3 Mio.)", onClick = { vm.foundInsurer("GAR Fleet Assurance AG", 3_000_000.0, OrderOwnerType.GAR_TREASURY) })
                                TerminalButton("GAR-Kredit 10 Mio. (IGBC)", onClick = { vm.takeLoan("InterGalactic Banking Clan", 10_000_000.0, 360, OrderOwnerType.GAR_TREASURY, "GAR Flottenvermögen") }, accent = GarColors.WarningAmber)
                                TerminalButton("Private Equity (2 Mio.)", onClick = { vm.investPe("Corellia Hyperdrive Start-up", SectorType.ELECTRONICS, "corellia", 2_000_000.0) }, accent = GarColors.HoloCyan)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("Eigene Banken: ${state.banks.size} | Eigene Versicherer: ${state.insurers.size} | Aktive Kredite: ${state.loans.size} | Policen: ${state.insurancePolicies.count { it.isActive }}", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                    item {
                        TerminalPanel(title = "Immobilien, Handelstürme & Raumstationen") {
                            state.realEstate.values.forEach { re ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(re.name, color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text("${re.kind.labelDe} • Wert ${fmtCredits(re.marketValue)} • Miete/T ${fmtCredits(re.dailyRentIncome)}", color = GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    if (re.ownerType == null) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TerminalButton("Privat", onClick = { vm.buyRealEstate(re.id, OrderOwnerType.PLAYER_PRIVATE) }, accent = GarColors.HoloCyan)
                                            TerminalButton("GAR", onClick = { vm.buyRealEstate(re.id, OrderOwnerType.GAR_TREASURY) }, accent = GarColors.RepublicRed)
                                        }
                                    } else {
                                        StatusBadge(if (re.ownerType == OrderOwnerType.GAR_TREASURY) "GAR-BESITZ" else "PRIVAT", GarColors.MarketGreen)
                                    }
                                }
                                HorizontalDivider(color = GarColors.BorderHairline)
                            }
                        }
                    }
                }
            }
        }
    }
}

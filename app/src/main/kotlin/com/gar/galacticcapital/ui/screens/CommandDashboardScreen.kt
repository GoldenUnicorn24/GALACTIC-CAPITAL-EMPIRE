package com.gar.galacticcapital.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.R
import com.gar.galacticcapital.sim.engine.AccountingEngine
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.components.*
import com.gar.galacticcapital.ui.theme.*
import com.gar.galacticcapital.viewmodel.GameViewModel

@Composable
fun CommandDashboardScreen(
    state: SimulationState,
    vm: GameViewModel,
    onNavigateModule: (Int) -> Unit
) {
    val garComp = state.garCompany()
    val statements = AccountingEngine.computeStatements(state.gar, state.date.totalDaysElapsed)
    val activeShips = state.ships.values.count { it.isPlayerControlled && it.status == ShipStatus.ACTIVE }
    val damagedShips = state.ships.values.count { it.isPlayerControlled && it.status == ShipStatus.DAMAGED }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // High Command Header & Strict Wealth Separation
        item {
            TerminalPanel(
                title = "Oberkommando-Lagezentrum • ${state.date.formatGerman()}",
                accentColor = GarColors.RepublicRed,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(state.gameMode.labelDe, if (state.gameMode == GameMode.SANDBOX) GarColors.WarningAmber else GarColors.HoloBlue)
                        Image(painterResource(R.drawable.emblem_gar), contentDescription = "GAR", modifier = Modifier.size(22.dp))
                    }
                }
            ) {
                Text("PERSÖNLICHES VERMÖGEN (STRIKT GETRENNT)", color = GarColors.HoloCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCell("Privates Bargeld", fmtCredits(state.personal.cash), Modifier.weight(1f), valueColor = GarColors.MarketGreen)
                    MetricCell("Privates Depot", fmtCredits(state.privateStockPortfolioValue()), Modifier.weight(1f), subValue = "${state.personal.holdings.size} Positionen")
                    MetricCell("Pers. Gesamtvermögen", fmtCredits(state.personalTotalNetWorth()), Modifier.weight(1f), valueColor = GarColors.HoloCyan)
                }

                Spacer(Modifier.height(8.dp))
                Text("GAR-KONZERNKENNZAHLEN", color = GarColors.RepublicRed, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCell("GAR-Liquidität", fmtCredits(state.gar.treasuryCash), Modifier.weight(1f), valueColor = GarColors.HoloBlue)
                    MetricCell("GAR-Marktkap.", fmtCredits(state.garMarketCap()), Modifier.weight(1f), subValue = "Kurs ${fmtPrice(garComp?.currentPrice ?: 100.0)}")
                    MetricCell("GAR-Eigenkapital", fmtCredits(statements.totalEquity), Modifier.weight(1f), subValue = "Anteil ${"%.1f".format(state.playerOwnershipOfGarPercent())}%")
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCell("GAR-Vermögen", fmtCredits(state.garCorporateTotalAssets()), Modifier.weight(1f))
                    MetricCell("Tochtergesellschaften", fmtCredits(state.garSubsidiariesMarketValue()), Modifier.weight(1f), subValue = "${state.gar.subsidiaryCompanyIds.size} Töchter")
                    MetricCell("Bilanz-Check", if (AccountingEngine.verifyBalanceSheetInvariant(state.gar)) "AUSGEGLICHEN" else "FEHLER", Modifier.weight(1f), valueColor = GarColors.MarketGreen)
                }
            }
        }

        // Galactic Indices & Market Pulse
        item {
            TerminalPanel(
                title = "Galaktische Börsenindizes & Makrodaten",
                trailing = { TerminalButton("Zur Börse", onClick = { onNavigateModule(1) }) }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.sectorIndices.take(3).forEach { idx ->
                        val col = if (idx.changePercent >= 0) GarColors.MarketGreen else GarColors.MarketRed
                        MetricCell(idx.nameDe.take(16), "${"%.1f".format(idx.currentValue)}", Modifier.weight(1f), subValue = fmtPct(idx.changePercent), valueColor = col)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCell("Republik-Stabilität", "${(state.republicStability * 100).toInt()}%", Modifier.weight(1f), valueColor = GarColors.HoloBlue)
                    MetricCell("Senatszustimmung", "${(state.senateApprovalForGar * 100).toInt()}%", Modifier.weight(1f))
                    MetricCell("Leitzins / Inflation", "${"%.2f".format(state.baseCentralBankRate * 100)}% / ${"%.1f".format(state.galacticInflationAnnual * 100)}%", Modifier.weight(1f))
                }
            }
        }

        // Military & Industrial Readiness
        item {
            TerminalPanel(
                title = "Flotten- & Werftstatus",
                accentColor = GarColors.WarningAmber,
                trailing = { TerminalButton("Flotte & Werft", onClick = { onNavigateModule(3) }, accent = GarColors.WarningAmber) }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricCell("Aktive Schiffe", "$activeShips", Modifier.weight(1f), subValue = "$damagedShips beschädigt")
                    MetricCell("Im Bau", "${state.buildOrders.size}", Modifier.weight(1f), subValue = "${state.shipyards.values.count { it.isGarOwned }} GAR-Werften")
                    MetricCell("Handelsrouten", "${state.tradeRoutes.count { it.isActive }}", Modifier.weight(1f), subValue = "${state.battles.size} Schlachten")
                }
                if (state.buildOrders.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    state.buildOrders.take(3).forEach { bo ->
                        Text(
                            text = "• BAU: ${bo.customShipName} – noch ${bo.daysRemaining}/${bo.daysTotal} Tage${if (bo.isDelayed) " [VERZÖGERT]" else ""}",
                            color = if (bo.isDelayed) GarColors.WarningAmber else GarColors.TextPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Latest HoloNet News
        item {
            TerminalPanel(
                title = "Aktuelle HoloNet-Meldungen & Berichte",
                trailing = { TerminalButton("Nachrichten", onClick = { onNavigateModule(5) }) }
            ) {
                state.news.take(4).forEachIndexed { idx, article ->
                    if (idx > 0) HorizontalDivider(color = GarColors.BorderHairline, modifier = Modifier.padding(vertical = 4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(article.category.labelDe.uppercase(), color = GarColors.HoloBlue, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text(article.dateFormatted, color = GarColors.TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }
                    Text(article.titleDe, color = GarColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(article.aiEvaluationDe, color = GarColors.TextSecondary, fontSize = 10.sp)
                }
            }
        }

        // Chronicle
        item {
            TerminalPanel(title = "Galaktische Chronik (seit 22 VSY)") {
                state.chronicle.takeLast(6).reversed().forEach { ev ->
                    Text(
                        text = "[${ev.dateFormatted}] ${ev.headlineDe}",
                        color = GarColors.TextPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(ev.detailDe, color = GarColors.TextSecondary, fontSize = 10.sp)
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

package com.gar.galacticcapital.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gar.galacticcapital.R
import com.gar.galacticcapital.sim.engine.MatchingEngine
import com.gar.galacticcapital.sim.model.*
import com.gar.galacticcapital.ui.components.*
import com.gar.galacticcapital.ui.navigation.AppNavigator
import com.gar.galacticcapital.ui.navigation.AppRoute
import com.gar.galacticcapital.ui.theme.*

@Composable
fun StartScreen(
    state: SimulationState,
    showOnboarding: Boolean,
    onDismissOnboarding: () -> Unit,
    navigator: AppNavigator
) {
    val garComp = state.garCompany()
    val garPrice = garComp?.currentPrice ?: 100.0
    val garChangePct = garComp?.dayChangePercent ?: 0.0
    var chartRange by remember { mutableIntStateOf(30) } // 7, 30, 90, 180

    val garCandles = remember(garComp?.candles, chartRange) {
        (garComp?.candles ?: emptyList()).takeLast(chartRange)
    }
    val garIndicators = remember(garCandles) { MatchingEngine.computeTechnicalIndicators(garCandles) }
    val activeShips = state.ships.values.count { it.isPlayerControlled && it.status == ShipStatus.ACTIVE }
    val buildingShips = state.buildOrders.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showOnboarding) {
            item {
                OnboardingCard(onDismiss = onDismissOnboarding)
            }
        }

        // HERO: GAR-Aktie (Heart of the application!)
        item {
            SurfaceCard(onClick = { navigator.navigate(AppRoute.StockDetail("gar")) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Image(
                            painter = painterResource(R.drawable.art_logo_gar),
                            contentDescription = "GAR Emblem",
                            modifier = Modifier.size(36.dp)
                        )
                        Column {
                            Text("GAR • Hauptwert", style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                            Text("Grand Army of the Republic", style = MaterialTheme.typography.titleMedium, color = GarColors.TextPrimary)
                        }
                    }
                    TrendPill(garChangePct)
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = fmtPrice(garPrice),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = GarColors.TextPrimary
                )
                Text(
                    text = "Marktkap. ${fmtCredits(state.garMarketCap())} • Ihr Anteil ${"%.1f".format(state.playerOwnershipOfGarPercent())}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = GarColors.TextSecondary
                )

                Spacer(Modifier.height(12.dp))
                CandlestickChart(
                    candles = garCandles,
                    indicators = garIndicators,
                    modifier = Modifier.fillMaxWidth().height(165.dp)
                )

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(7 to "1W", 30 to "1M", 90 to "3M", 180 to "ALLE").forEach { (days, label) ->
                        val active = chartRange == days
                        FilterChip(
                            selected = active,
                            onClick = { chartRange = days },
                            label = { Text(label, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 40.dp)
                        )
                    }
                }
            }
        }

        // Strictly Separated Core KPIs (GAR vs Private vs Fleet)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "GAR-Kasse",
                    value = fmtCredits(state.gar.treasuryCash),
                    subtitle = "Konzernliquidität",
                    valueColor = GarColors.HoloBlue,
                    modifier = Modifier.weight(1f),
                    onClick = { navigator.navigate(AppRoute.GarAccounting) }
                )
                StatTile(
                    label = "Privatvermögen",
                    value = fmtCredits(state.personalTotalNetWorth()),
                    subtitle = "Bar ${fmtCredits(state.personal.cash)}",
                    valueColor = GarColors.MarketGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { navigator.navigate(AppRoute.PortfolioAndOrders) }
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Aktive Flotte",
                    value = "$activeShips Schiffe",
                    subtitle = if (buildingShips > 0) "$buildingShips im Bau" else "Keine Bauaufträge",
                    valueColor = GarColors.TextPrimary,
                    modifier = Modifier.weight(1f),
                    onClick = { navigator.selectTab(com.gar.galacticcapital.ui.navigation.AppTab.MILITAER) }
                )
                StatTile(
                    label = "Senat & Stabilität",
                    value = "${(state.republicStability * 100).toInt()}%",
                    subtitle = "GAR-Zustimmung ${(state.senateApprovalForGar * 100).toInt()}%",
                    valueColor = GarColors.HoloCyan,
                    modifier = Modifier.weight(1f),
                    onClick = { navigator.navigate(AppRoute.SenateAndResearch) }
                )
            }
        }

        // 3 Clear Quick Actions (48dp+ touch targets)
        item {
            SectionHeading("Schnellaktionen")
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryActionButton(
                        text = "Aktie handeln",
                        onClick = { navigator.navigate(AppRoute.OrderTicket("gar", OrderSide.BUY)) },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.ShowChart
                    )
                    SecondaryActionButton(
                        text = "Schiff bauen",
                        onClick = { navigator.navigate(AppRoute.ShipBuildWizard) },
                        modifier = Modifier.weight(1f),
                        accent = GarColors.WarningAmber,
                        icon = Icons.Default.RocketLaunch
                    )
                }
                SecondaryActionButton(
                    text = "Bericht oder Pressemitteilung erstellen",
                    onClick = { navigator.navigate(AppRoute.NewsAndReports) },
                    modifier = Modifier.fillMaxWidth(),
                    accent = GarColors.HoloCyan,
                    icon = Icons.Default.EditNote
                )
            }
        }

        // Top 3 Prioritized Alerts / HoloNet News
        item {
            SectionHeading(
                title = "Aktuelle Meldungen",
                actionLabel = "Alle anzeigen",
                onAction = { navigator.navigate(AppRoute.NewsAndReports) }
            )
            Spacer(Modifier.height(8.dp))
            SurfaceCard {
                state.news.take(3).forEachIndexed { idx, article ->
                    if (idx > 0) HorizontalDivider(color = GarColors.BorderHairline, modifier = Modifier.padding(vertical = 10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusPill(article.category.labelDe, GarColors.HoloBlue)
                        Text(article.dateFormatted, style = MaterialTheme.typography.bodySmall, color = GarColors.TextMuted)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(article.titleDe, style = MaterialTheme.typography.titleSmall, color = GarColors.TextPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(article.aiEvaluationDe, style = MaterialTheme.typography.bodySmall, color = GarColors.TextSecondary)
                }
            }
        }
    }
}

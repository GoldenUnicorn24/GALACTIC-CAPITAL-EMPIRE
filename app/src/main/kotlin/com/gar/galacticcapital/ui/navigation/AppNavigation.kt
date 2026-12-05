package com.gar.galacticcapital.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.gar.galacticcapital.sim.model.OrderSide

enum class AppTab(val labelDe: String, val icon: ImageVector) {
    START("Start", Icons.Default.Home),
    BOERSE("Börse", Icons.Default.ShowChart),
    MILITAER("Militär", Icons.Default.Shield),
    WIRTSCHAFT("Wirtschaft", Icons.Default.AccountBalance),
    MEHR("Mehr", Icons.Default.Menu)
}

sealed class AppRoute(val titleDe: String, val parentTab: AppTab) {
    // 5 Main Tabs
    data object TabStart : AppRoute("Start", AppTab.START)
    data object TabMarket : AppRoute("Börse", AppTab.BOERSE)
    data object TabMilitary : AppRoute("Militär", AppTab.MILITAER)
    data object TabEconomy : AppRoute("Wirtschaft", AppTab.WIRTSCHAFT)
    data object TabMore : AppRoute("Mehr", AppTab.MEHR)

    // Market Sub-Routes
    data class StockDetail(val companyId: String) : AppRoute("Aktiendetails", AppTab.BOERSE)
    data class OrderTicket(val companyId: String, val side: OrderSide) : AppRoute("Order aufgeben", AppTab.BOERSE)
    data object PortfolioAndOrders : AppRoute("Depot & Orders", AppTab.BOERSE)

    // Military Sub-Routes
    data class ShipDetail(val shipId: String) : AppRoute("Schiffsakte", AppTab.MILITAER)
    data object ShipBuildWizard : AppRoute("Schiff bauen", AppTab.MILITAER)
    data object Shipyards : AppRoute("Werften & Bau", AppTab.MILITAER)
    data object Battles : AppRoute("Schlachten & Radar", AppTab.MILITAER)
    data object ShipCatalogAndMarket : AppRoute("Schiffskatalog & Markt", AppTab.MILITAER)

    // Economy Sub-Routes
    data object GarAccounting : AppRoute("GAR-Finanzen & Bilanz", AppTab.WIRTSCHAFT)
    data object GalaxyAndTrade : AppRoute("Galaxis & Handelsrouten", AppTab.WIRTSCHAFT)
    data object Commodities : AppRoute("Rohstoffmärkte", AppTab.WIRTSCHAFT)
    data object AdditionalMarkets : AppRoute("Anleihen, ETFs & Derivate", AppTab.WIRTSCHAFT)
    data object BankingAndMa : AppRoute("Banken, Kredite & M&A", AppTab.WIRTSCHAFT)

    // More Sub-Routes
    data object NewsAndReports : AppRoute("Nachrichten & Berichte", AppTab.MEHR)
    data object CommandStaff : AppRoute("KI-Führungsstab", AppTab.MEHR)
    data object Shareholders : AppRoute("Aktionäre & Hauptversammlungen", AppTab.MEHR)
    data object SenateAndResearch : AppRoute("Senat & Forschung", AppTab.MEHR)
    data object Chronicle : AppRoute("Galaktische Chronik", AppTab.MEHR)
    data object SavesAndCampaign : AppRoute("Spielstände & Kampagne", AppTab.MEHR)
    data object WorldEditor : AppRoute("Welteditor & Sandbox", AppTab.MEHR)
    data object Settings : AppRoute("Einstellungen", AppTab.MEHR)
}

class AppNavigator(initialRoute: AppRoute = AppRoute.TabStart) {
    private val _backStack = mutableStateListOf(initialRoute)
    val currentRoute: AppRoute get() = _backStack.last()
    val canGoBack: Boolean get() = _backStack.size > 1
    val activeTab: AppTab get() = currentRoute.parentTab

    fun selectTab(tab: AppTab) {
        val root = when (tab) {
            AppTab.START -> AppRoute.TabStart
            AppTab.BOERSE -> AppRoute.TabMarket
            AppTab.MILITAER -> AppRoute.TabMilitary
            AppTab.WIRTSCHAFT -> AppRoute.TabEconomy
            AppTab.MEHR -> AppRoute.TabMore
        }
        _backStack.clear()
        _backStack.add(root)
    }

    fun navigate(route: AppRoute) {
        if (_backStack.lastOrNull() != route) {
            _backStack.add(route)
        }
    }

    fun popBack(): Boolean {
        return if (_backStack.size > 1) {
            _backStack.removeAt(_backStack.lastIndex)
            true
        } else false
    }
}

@Composable
fun rememberAppNavigator(): AppNavigator = remember { AppNavigator(AppRoute.TabStart) }

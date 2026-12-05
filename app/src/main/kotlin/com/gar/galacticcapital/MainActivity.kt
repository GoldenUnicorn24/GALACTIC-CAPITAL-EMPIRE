package com.gar.galacticcapital

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gar.galacticcapital.data.SaveSlotEntity
import com.gar.galacticcapital.sim.model.SimulationSpeed
import com.gar.galacticcapital.sim.model.SimulationState
import com.gar.galacticcapital.ui.components.TimeControlBottomSheet
import com.gar.galacticcapital.ui.navigation.*
import com.gar.galacticcapital.ui.screens.*
import com.gar.galacticcapital.ui.theme.GarColors
import com.gar.galacticcapital.ui.theme.GarTheme
import com.gar.galacticcapital.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {

    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GarTheme {
                GalacticCapitalApp(vm)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        vm.saveCurrentSlot()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GalacticCapitalApp(vm: GameViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val speed by vm.speed.collectAsStateWithLifecycle()
    val saveSlots by vm.saveSlots.collectAsStateWithLifecycle()
    val feedback by vm.feedback.collectAsStateWithLifecycle()
    val showOnboarding by vm.showOnboarding.collectAsStateWithLifecycle()
    val llmReply by vm.llmReply.collectAsStateWithLifecycle()
    val llmLoading by vm.llmLoading.collectAsStateWithLifecycle()

    val navigator = rememberAppNavigator()
    var showMainMenu by rememberSaveable { mutableStateOf(true) }
    if (showMainMenu) {
        Surface(modifier = Modifier.fillMaxSize(), color = GarColors.Obsidian) {
            Column(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().navigationBarsPadding()
                    .verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(32.dp))
                Text("Galactic Capital Empire", style = MaterialTheme.typography.headlineLarge, color = GarColors.TextPrimary)
                fun open(route: AppRoute) {
                    showMainMenu = false
                    navigator.navigate(route)
                }
                if (saveSlots.isNotEmpty()) {
                    Button(onClick = { showMainMenu = false }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Fortsetzen")
                    }
                }
                Button(onClick = { open(AppRoute.CareerWizard()) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Neue Karriere")
                }
                OutlinedButton(onClick = { open(AppRoute.SavesAndCampaign) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Spielstände")
                }
                OutlinedButton(onClick = { open(AppRoute.Settings) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Einstellungen")
                }
                OutlinedButton(onClick = { open(AppRoute.CareerWizard(sandbox = true)) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Sandbox")
                }
            }
        }
        return
    }
    var showTimeSheet by remember { mutableStateOf(false) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val creatingCareer = navigator.currentRoute is AppRoute.CareerWizard
    LaunchedEffect(creatingCareer) {
        if (creatingCareer) vm.setSpeed(SimulationSpeed.PAUSED)
    }

    BackHandler(enabled = navigator.canGoBack) {
        navigator.popBack()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        val fb = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = fb.message,
            duration = SnackbarDuration.Short
        )
        vm.clearFeedback()
    }

    Scaffold(
        containerColor = GarColors.Obsidian,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (feedback?.isError == true) GarColors.MarketRedSoft else GarColors.PanelBgElevated,
                    contentColor = GarColors.TextPrimary
                )
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GarColors.DeepNavy,
                    titleContentColor = GarColors.TextPrimary
                ),
                navigationIcon = {
                    if (navigator.canGoBack) {
                        IconButton(onClick = { navigator.popBack() }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück", tint = GarColors.TextPrimary)
                        }
                    }
                },
                title = {
                    Text(
                        text = navigator.currentRoute.titleDe,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    if (!creatingCareer) Row(
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .defaultMinSize(minHeight = 42.dp)
                            .background(GarColors.PanelBgElevated, RoundedCornerShape(10.dp))
                            .clickable { showTimeSheet = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = state.date.formatGerman(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = GarColors.TextPrimary
                        )
                        Icon(
                            imageVector = if (speed == SimulationSpeed.PAUSED) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Zeitsteuerung",
                            tint = if (speed == SimulationSpeed.PAUSED) GarColors.WarningAmber else GarColors.MarketGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (!isLandscape && !creatingCareer) {
                NavigationBar(
                    containerColor = GarColors.DeepNavy,
                    tonalElevation = 0.dp
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = navigator.activeTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigator.selectTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = tab.labelDe) },
                            label = { Text(tab.labelDe, fontSize = 11.sp, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = GarColors.HoloBlue,
                                selectedTextColor = GarColors.HoloBlue,
                                unselectedIconColor = GarColors.TextSecondary,
                                unselectedTextColor = GarColors.TextSecondary,
                                indicatorColor = GarColors.HoloBlue.copy(alpha = 0.14f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isLandscape && !creatingCareer) {
                NavigationRail(containerColor = GarColors.DeepNavy) {
                    AppTab.entries.forEach { tab ->
                        val selected = navigator.activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigator.selectTab(tab) },
                            icon = { Icon(tab.icon, contentDescription = tab.labelDe) },
                            label = { Text(tab.labelDe, fontSize = 11.sp) }
                        )
                    }
                }
            }
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                RouteContentHost(
                    route = navigator.currentRoute,
                    state = state,
                    saveSlots = saveSlots,
                    showOnboarding = showOnboarding,
                    llmReply = llmReply,
                    llmLoading = llmLoading,
                    vm = vm,
                    navigator = navigator
                )
            }
        }
    }

    if (showTimeSheet) {
        TimeControlBottomSheet(
            dateLabel = state.date.formatGerman(),
            currentSpeed = speed,
            onSelectSpeed = { vm.setSpeed(it) },
            onStepDays = { vm.stepDays(it) },
            onSaveNow = { vm.saveCurrentSlot() },
            onDismiss = { showTimeSheet = false }
        )
    }
}

@Composable
private fun RouteContentHost(
    route: AppRoute,
    state: SimulationState,
    saveSlots: List<SaveSlotEntity>,
    showOnboarding: Boolean,
    llmReply: String?,
    llmLoading: Boolean,
    vm: GameViewModel,
    navigator: AppNavigator
) {
    when (route) {
        AppRoute.TabStart -> StartScreen(state, showOnboarding, vm::dismissOnboarding, navigator)
        AppRoute.TabMarket -> MarketOverviewScreen(state, navigator)
        is AppRoute.StockDetail -> StockDetailScreen(route.companyId, state, vm, navigator)
        is AppRoute.OrderTicket -> OrderTicketScreen(route.companyId, route.side, state, vm, navigator)
        AppRoute.PortfolioAndOrders -> PortfolioAndOrdersScreen(state, vm, navigator)

        AppRoute.TabMilitary -> MilitaryHubScreen(state, navigator)
        is AppRoute.ShipDetail -> ShipDetailScreen(route.shipId, state, vm, navigator)
        AppRoute.ShipBuildWizard -> ShipBuildWizardScreen(state, vm, navigator)
        AppRoute.Shipyards -> ShipyardsScreen(state, vm, navigator)
        AppRoute.Battles -> BattlesScreen(state, vm)
        AppRoute.ShipCatalogAndMarket -> ShipCatalogAndMarketScreen(state, vm)

        AppRoute.TabEconomy -> EconomyHubScreen(state, navigator)
        AppRoute.GarAccounting -> GarAccountingSubScreen(state, vm)
        AppRoute.GalaxyAndTrade -> GalaxyAndTradeSubScreen(state, vm)
        AppRoute.Commodities -> CommoditiesSubScreen(state, vm)
        AppRoute.AdditionalMarkets -> AdditionalMarketsSubScreen(state, vm)
        AppRoute.BankingAndMa -> BankingAndMaSubScreen(state, vm)

        AppRoute.TabMore -> MoreHubScreen(state, saveSlots, navigator)
        AppRoute.NewsAndReports -> NewsAndReportsSubScreen(state, vm)
        AppRoute.CommandStaff -> CommandStaffSubScreen(state, llmReply, llmLoading, vm)
        AppRoute.Shareholders -> ShareholdersSubScreen(state, vm)
        AppRoute.SenateAndResearch -> SenateAndResearchSubScreen(state, vm)
        AppRoute.Chronicle -> ChronicleSubScreen(state)
        AppRoute.SavesAndCampaign -> SavesAndCampaignSubScreen(state, saveSlots, vm, navigator)
        is AppRoute.CareerWizard -> CareerWizard(state, route.sandbox, vm) {
            navigator.resetToStart()
        }
        AppRoute.CareerProfile -> CareerProfileScreen(state, vm)
        AppRoute.WorldEditor -> WorldEditorSubScreen(state, vm)
        AppRoute.Settings -> SettingsSubScreen(state, vm)
    }
}

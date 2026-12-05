package com.gar.galacticcapital

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gar.galacticcapital.sim.model.SimulationSpeed
import com.gar.galacticcapital.ui.screens.*
import com.gar.galacticcapital.ui.theme.*
import com.gar.galacticcapital.viewmodel.GameViewModel

private data class NavModule(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {

    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GarTheme {
                GalacticCapitalRoot(vm)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        vm.saveCurrentSlot()
    }
}

@Composable
private fun GalacticCapitalRoot(vm: GameViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val speed by vm.speed.collectAsStateWithLifecycle()
    val saveSlots by vm.saveSlots.collectAsStateWithLifecycle()
    val banner by vm.statusBanner.collectAsStateWithLifecycle()

    var selectedModule by remember { mutableIntStateOf(0) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val modules = remember {
        listOf(
            NavModule("Zentrale", Icons.Default.Dashboard),
            NavModule("Börse", Icons.Default.CandlestickChart),
            NavModule("Finanzen", Icons.Default.AccountBalance),
            NavModule("Flotte", Icons.Default.RocketLaunch),
            NavModule("Galaxis", Icons.Default.Public),
            NavModule("Politik & KI", Icons.Default.Gavel),
            NavModule("Editor & Save", Icons.Default.Tune)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GarColors.Obsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Persistent High-Command Top Telemetry & Simulation Speed Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(GarColors.DeepNavy)
                .border(1.dp, GarColors.BorderHairline)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("GAR • GALACTIC CAPITAL EMPIRE", color = GarColors.HoloBlue, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace)
                Text("${state.date.formatGerman()}  |  GAR ${fmtPrice(state.garCompany()?.currentPrice ?: 100.0)}  |  Privat ${fmtCredits(state.personal.cash)}", color = GarColors.TextPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(SimulationSpeed.PAUSED, SimulationSpeed.X1, SimulationSpeed.X5, SimulationSpeed.X20, SimulationSpeed.X100).forEach { sp ->
                    val active = speed == sp
                    Box(
                        modifier = Modifier
                            .background(if (active) GarColors.HoloBlue else GarColors.PanelBg, RoundedCornerShape(2.dp))
                            .border(1.dp, if (active) GarColors.HoloCyan else GarColors.BorderHairline, RoundedCornerShape(2.dp))
                            .clickable { vm.setSpeed(sp) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (sp == SimulationSpeed.PAUSED) "⏸" else sp.labelDe,
                            color = if (active) GarColors.Obsidian else GarColors.TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .background(GarColors.PanelBgElevated, RoundedCornerShape(2.dp))
                        .border(1.dp, GarColors.RepublicRed, RoundedCornerShape(2.dp))
                        .clickable { vm.stepOneDay() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text("+1T", color = GarColors.RepublicRed, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                }
            }
        }

        // Optional status notification banner
        if (banner != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GarColors.HoloBlue.copy(alpha = 0.16f))
                    .clickable { vm.clearBanner() }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(banner!!, color = GarColors.HoloCyan, fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f))
                Text("✕", color = GarColors.TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }

        // Adaptive Layout: Landscape uses NavigationRail, Portrait uses bottom Command Bar
        if (isLandscape) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .width(96.dp)
                        .fillMaxHeight()
                        .background(GarColors.DeepNavy)
                        .border(1.dp, GarColors.BorderHairline)
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    modules.forEachIndexed { idx, mod ->
                        val active = selectedModule == idx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (active) GarColors.HoloBlue.copy(alpha = 0.2f) else GarColors.DeepNavy)
                                .clickable { selectedModule = idx }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(mod.icon, contentDescription = mod.label, tint = if (active) GarColors.HoloBlue else GarColors.TextSecondary, modifier = Modifier.size(16.dp))
                            Text(mod.label, color = if (active) GarColors.HoloCyan else GarColors.TextSecondary, fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    ModuleHost(selectedModule, state, saveSlots, vm) { selectedModule = it }
                }
            }
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                ModuleHost(selectedModule, state, saveSlots, vm) { selectedModule = it }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GarColors.DeepNavy)
                    .border(1.dp, GarColors.BorderHairline)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                modules.forEachIndexed { idx, mod ->
                    val active = selectedModule == idx
                    Column(
                        modifier = Modifier
                            .background(if (active) GarColors.HoloBlue.copy(alpha = 0.18f) else GarColors.PanelBg, RoundedCornerShape(2.dp))
                            .border(1.dp, if (active) GarColors.HoloBlue else GarColors.BorderHairline, RoundedCornerShape(2.dp))
                            .clickable { selectedModule = idx }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(mod.icon, contentDescription = mod.label, tint = if (active) GarColors.HoloCyan else GarColors.TextSecondary, modifier = Modifier.size(16.dp))
                        Text(mod.label, color = if (active) GarColors.HoloCyan else GarColors.TextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleHost(
    moduleIndex: Int,
    state: com.gar.galacticcapital.sim.model.SimulationState,
    saveSlots: List<com.gar.galacticcapital.data.SaveSlotEntity>,
    vm: GameViewModel,
    onNavigate: (Int) -> Unit
) {
    when (moduleIndex) {
        0 -> CommandDashboardScreen(state, vm, onNavigate)
        1 -> ExchangeAndTradingScreen(state, vm)
        2 -> FinanceAndAccountingScreen(state, vm)
        3 -> FleetAndBattlesScreen(state, vm)
        4 -> GalaxyAndTradeScreen(state, vm)
        5 -> PoliticsNewsStaffScreen(state, vm)
        6 -> EditorAndSavesScreen(state, saveSlots, vm)
    }
}

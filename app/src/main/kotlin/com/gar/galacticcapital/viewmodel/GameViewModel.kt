package com.gar.galacticcapital.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.gar.galacticcapital.data.GameDatabase
import com.gar.galacticcapital.data.GameRepository
import com.gar.galacticcapital.data.OfflineSimulationWorker
import com.gar.galacticcapital.data.SaveSlotEntity
import com.gar.galacticcapital.sim.engine.*
import com.gar.galacticcapital.sim.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GameRepository(GameDatabase.getInstance(application).saveSlotDao())

    private val _state = MutableStateFlow(SimulationEngine.newGame())
    val state: StateFlow<SimulationState> = _state.asStateFlow()

    private val _speed = MutableStateFlow(SimulationSpeed.PAUSED)
    val speed: StateFlow<SimulationSpeed> = _speed.asStateFlow()

    private val _activeSlotId = MutableStateFlow("slot_default")
    val activeSlotId: StateFlow<String> = _activeSlotId.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val saveSlots: StateFlow<List<SaveSlotEntity>> = repo.observeSaveSlots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var simLoopJob: Job? = null
    private var ticksSinceAutoSave = 0

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = repo.getAllSlots()
            if (existing.isNotEmpty()) {
                val latest = existing.first()
                val loaded = repo.loadState(latest.slotId)
                if (loaded != null) {
                    val elapsed = System.currentTimeMillis() - loaded.lastSavedEpochMs
                    val progressed = if (loaded.allowOfflineProgression && elapsed > 60_000L) {
                        SimulationEngine.applyOfflineElapsedTime(loaded, elapsed, SimulationSpeed.X1)
                    } else loaded
                    _activeSlotId.value = latest.slotId
                    _state.value = progressed
                    return@launch
                }
            }
            repo.saveState(_activeSlotId.value, _state.value)
        }
        startSimulationLoop()
    }

    private fun startSimulationLoop() {
        simLoopJob?.cancel()
        simLoopJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                val curSpeed = _speed.value
                if (curSpeed == SimulationSpeed.PAUSED) {
                    delay(200L)
                    continue
                }
                val delayMs = (1000.0 / curSpeed.daysPerSecond).toLong().coerceAtLeast(25L)
                delay(delayMs)
                _state.update { SimulationEngine.stepDay(it) }
                ticksSinceAutoSave++
                if (ticksSinceAutoSave >= 10) {
                    ticksSinceAutoSave = 0
                    withContext(Dispatchers.IO) {
                        repo.saveState(_activeSlotId.value, _state.value)
                    }
                }
            }
        }
    }

    fun setSpeed(newSpeed: SimulationSpeed) {
        _speed.value = newSpeed
    }

    fun stepOneDay() {
        viewModelScope.launch(Dispatchers.Default) {
            _state.update { SimulationEngine.stepDay(it) }
        }
    }

    fun stepDays(days: Int) {
        viewModelScope.launch(Dispatchers.Default) {
            _state.update { SimulationEngine.stepDays(it, days) }
            saveCurrentSlot()
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    private fun notify(msg: String) {
        _statusBanner.value = msg
    }

    fun updateState(message: String? = null, transform: (SimulationState) -> SimulationState) {
        viewModelScope.launch(Dispatchers.Default) {
            _state.update(transform)
            if (message != null) notify(message)
        }
    }

    // === SAVE / LOAD / IMPORT / EXPORT ===
    fun saveCurrentSlot() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.saveState(_activeSlotId.value, _state.value)
            notify("Spielstand gespeichert: ${_state.value.saveSlotName} (${_state.value.date.formatGerman()})")
        }
    }

    fun createNewCampaign(config: StartConfiguration, slotName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _speed.value = SimulationSpeed.PAUSED
            val newId = "slot_${System.currentTimeMillis()}"
            val fresh = SimulationEngine.newGame(config, slotName.ifBlank { "Kampagne 22 VSY" })
            _activeSlotId.value = newId
            _state.value = fresh
            repo.saveState(newId, fresh)
            configureOfflineWorker(config.allowOfflineProgression)
            notify("Neue Kampagne gestartet: ${fresh.saveSlotName}")
        }
    }

    fun loadSlot(slotId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _speed.value = SimulationSpeed.PAUSED
            val loaded = repo.loadState(slotId)
            if (loaded != null) {
                _activeSlotId.value = slotId
                _state.value = loaded
                notify("Spielstand geladen: ${loaded.saveSlotName}")
            }
        }
    }

    fun deleteSlot(slotId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteSlot(slotId)
            notify("Spielstand gelöscht.")
        }
    }

    fun exportSaveJson(): String = SimulationEngine.exportToJson(_state.value)

    fun importSaveJson(rawJson: String, slotName: String = "Importierter Spielstand") {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val restored = SimulationEngine.importFromJson(rawJson).copy(saveSlotName = slotName)
                val newId = "slot_imp_${System.currentTimeMillis()}"
                _activeSlotId.value = newId
                _state.value = restored
                repo.saveState(newId, restored)
                notify("Spielstand erfolgreich importiert (${restored.date.formatGerman()}).")
            }.onFailure {
                notify("Import fehlgeschlagen: Ungültiges JSON-Format.")
            }
        }
    }

    fun toggleOfflineProgression() {
        val next = !_state.value.allowOfflineProgression
        _state.update { it.copy(allowOfflineProgression = next) }
        configureOfflineWorker(next)
        saveCurrentSlot()
        notify(if (next) "Offline-Fortschritt bei geschlossener App aktiviert." else "Offline-Fortschritt deaktiviert.")
    }

    private fun configureOfflineWorker(enabled: Boolean) {
        val wm = WorkManager.getInstance(getApplication())
        if (enabled) {
            val req = PeriodicWorkRequestBuilder<OfflineSimulationWorker>(30, TimeUnit.MINUTES).build()
            wm.enqueueUniquePeriodicWork("gar_offline_sim", ExistingPeriodicWorkPolicy.UPDATE, req)
        } else {
            wm.cancelUniqueWork("gar_offline_sim")
        }
    }

    // === TRADING & CORPORATE ACTIONS ===
    fun submitOrder(
        companyId: String,
        ownerType: OrderOwnerType,
        side: OrderSide,
        type: OrderType,
        quantity: Long,
        limitPrice: Double? = null,
        triggerPrice: Double? = null,
        trailingPercent: Double? = null,
        isShortSell: Boolean = false,
        leverage: Double = 1.0
    ) = updateState("Order übermittelt: ${side.labelDe} $quantity× (${type.labelDe})") {
        MatchingEngine.submitOrder(
            it, companyId, "player", ownerType, side, type, quantity,
            limitPrice, triggerPrice, trailingPercent, isShortSell, leverage
        )
    }

    fun cancelOrder(orderId: String) = updateState("Order storniert.") {
        MatchingEngine.cancelOrder(it, orderId)
    }

    fun toggleWatchlist(companyId: String) = updateState { s ->
        val cur = s.personal.watchlistCompanyIds
        val next = if (companyId in cur) cur - companyId else cur + companyId
        s.copy(personal = s.personal.copy(watchlistCompanyIds = next))
    }

    fun executeOtcBlock(companyId: String, ownerType: OrderOwnerType, side: OrderSide, qty: Long) =
        updateState("OTC-Großtransaktion ausgeführt ($qty Stück)") {
            MatchingEngine.executeOtcBlockTrade(it, companyId, ownerType, side, qty)
        }

    fun addAutoStrategy(companyId: String, type: AutoStrategyType, budget: Double, intervalDays: Int) =
        updateState("Handelsstrategie aktiviert: ${type.labelDe}") { s ->
            val (id, nextC) = s.nextId("strat")
            val strat = AutoTradingStrategy(id, companyId, OrderOwnerType.PLAYER_PRIVATE, type, budget, intervalDays)
            s.copy(nextIdCounter = nextC, autoStrategies = s.autoStrategies + strat)
        }

    fun injectCapitalToGar(amount: Double) = updateState("Kapitaleinlage an GAR verbucht.") {
        MatchingEngine.injectPrivateCapitalIntoGar(it, amount)
    }

    fun payGarDividend(perShare: Double) = updateState("GAR-Dividende ausgeschüttet.") {
        MatchingEngine.executeGarDividend(it, perShare)
    }

    fun splitGarStock(ratio: Int) = updateState("GAR-Aktiensplit $ratio:1 durchgeführt.") {
        MatchingEngine.executeGarStockSplit(it, ratio)
    }

    fun raiseGarCapital(newShares: Long, issuePrice: Double) = updateState("GAR-Kapitalerhöhung durchgeführt.") {
        MatchingEngine.executeGarCapitalIncrease(it, newShares, issuePrice)
    }

    fun buybackGarShares(shares: Long) = updateState("GAR-Aktienrückkauf durchgeführt.") {
        MatchingEngine.executeGarShareBuyback(it, shares)
    }

    fun foundCompany(name: String, ticker: String, sector: SectorType, exchangeId: ExchangeId, capital: Double, isGarSub: Boolean, colorHex: Long) =
        updateState("Unternehmen gegründet: $name ($ticker)") {
            PoliticsNewsEngine.foundNewCompany(it, name, ticker, sector, exchangeId, capital, isGarSub, colorHex)
        }

    // === ADDITIONAL FINANCIAL MARKETS ===
    fun buyBond(bondId: String, qty: Long) = updateState("Anleihe erworben.") { FinancialMarketsEngine.buyBond(it, bondId, qty) }
    fun sellBond(bondId: String, qty: Long) = updateState("Anleihe verkauft.") { FinancialMarketsEngine.sellBond(it, bondId, qty) }
    fun tradeCommodity(type: CommodityType, units: Double, isBuy: Boolean, owner: OrderOwnerType) =
        updateState("${type.labelDe} ${if (isBuy) "gekauft" else "verkauft"}.") {
            FinancialMarketsEngine.tradeCommodity(it, type, units, isBuy, owner)
        }
    fun buyOption(companyId: String, kind: OptionKind, strike: Double, days: Long, contracts: Long) =
        updateState("Option erworben (${kind.labelDe}).") { FinancialMarketsEngine.buyOption(it, companyId, kind, strike, days, contracts) }
    fun exerciseOption(optId: String) = updateState("Option ausgeübt.") { FinancialMarketsEngine.exerciseOption(it, optId) }
    fun openFuture(commodity: CommodityType, side: OrderSide, units: Double, days: Long) =
        updateState("Future eröffnet.") { FinancialMarketsEngine.openFuture(it, commodity, side, units, days) }
    fun closeFuture(futId: String) = updateState("Future geschlossen.") { FinancialMarketsEngine.closeFuture(it, futId) }
    fun tradeEtf(etfId: String, units: Long, isBuy: Boolean) = updateState("ETF gehandelt.") { FinancialMarketsEngine.tradeEtf(it, etfId, units, isBuy) }
    fun tradeFx(code: String, amount: Double, isBuy: Boolean) = updateState("Währung gehandelt ($code).") { FinancialMarketsEngine.tradeCurrency(it, code, amount, isBuy) }
    fun buyRealEstate(id: String, owner: OrderOwnerType) = updateState("Immobilie/Station erworben.") { FinancialMarketsEngine.buyRealEstate(it, id, owner) }
    fun investPe(name: String, sector: SectorType, planetId: String, capital: Double) =
        updateState("Private-Equity-Beteiligung abgeschlossen.") { FinancialMarketsEngine.investPrivateEquity(it, name, sector, planetId, capital) }
    fun foundBank(name: String, capital: Double, owner: OrderOwnerType) = updateState("Bank gegründet: $name") { FinancialMarketsEngine.foundBank(it, name, capital, owner) }
    fun foundInsurer(name: String, capital: Double, owner: OrderOwnerType) = updateState("Versicherung gegründet: $name") { FinancialMarketsEngine.foundInsuranceCompany(it, name, capital, owner) }
    fun takeLoan(lender: String, principal: Double, termDays: Int, owner: OrderOwnerType, collateral: String) =
        updateState("Kredit aufgenommen.") { FinancialMarketsEngine.takeLoan(it, lender, principal, termDays, owner, collateral) }
    fun insureShip(shipId: String) = updateState("Schiffsversicherung abgeschlossen.") { FinancialMarketsEngine.insureShip(it, shipId) }

    // === FLEET, SHIPYARDS & BATTLES ===
    fun commissionShip(yardId: String, classId: String, name: String) =
        updateState("Schiffbauauftrag vergeben: $name") { FleetIndustryEngine.commissionShip(it, yardId, classId, name) }
    fun buildShipyard(planetId: String, name: String) = updateState("Neue GAR-Werft errichtet.") { FleetIndustryEngine.buildNewGarShipyard(it, planetId, name) }
    fun expandShipyard(yardId: String) = updateState("Werft erweitert.") { FleetIndustryEngine.expandShipyard(it, yardId) }
    fun acquireShipyard(yardId: String) = updateState("Werft übernommen.") { FleetIndustryEngine.acquireShipyard(it, yardId) }
    fun repairShip(shipId: String) = updateState("Schiff repariert.") { FleetIndustryEngine.repairShip(it, shipId) }
    fun modernizeShip(shipId: String) = updateState("Schiff modernisiert.") { FleetIndustryEngine.modernizeShip(it, shipId) }
    fun toggleLeaseShip(shipId: String) = updateState("Leasingstatus aktualisiert.") { FleetIndustryEngine.toggleLeaseShip(it, shipId) }
    fun toggleMothballShip(shipId: String) = updateState("Flottenstatus aktualisiert.") { FleetIndustryEngine.toggleMothballShip(it, shipId) }
    fun scrapShip(shipId: String) = updateState("Schiff verschrottet.") { FleetIndustryEngine.scrapShip(it, shipId) }
    fun buyAuctionShip(aucId: String) = updateState("Schiff auf Auktionsmarkt erworben.") { FleetIndustryEngine.buyAuctionShip(it, aucId) }
    fun resolveBattle(name: String, planetId: String, domain: BattleDomain, attFleetId: String, defFleetId: String?, manualOutcome: BattleOutcome? = null) =
        updateState("Schlacht ausgewertet: $name") {
            BattleEngine.resolveBattle(it, name, planetId, domain, attFleetId, defFleetId, manualOutcome)
        }

    // === TRADE, POLITICS, NEWS, STAFF, INVESTORS & EDITOR ===
    fun createTradeRoute(origin: String, dest: String, commodity: CommodityType, volume: Double, escortFleetId: String?) =
        updateState("Handelsroute eingerichtet.") { TradeLogisticsEngine.createTradeRoute(it, origin, dest, commodity, volume, escortFleetId) }
    fun buildWarehouse(planetId: String) = updateState("Lagerhaus errichtet.") { TradeLogisticsEngine.buildWarehouse(it, planetId) }
    fun proposeBill(title: String, desc: String, cat: String, warCredit: Double, taxDelta: Double) =
        updateState("Gesetzesentwurf im Senat eingereicht.") { PoliticsNewsEngine.proposeSenateBill(it, title, desc, cat, warCredit, taxDelta) }
    fun lobbySenate(budget: Double) = updateState("Senatskonsultation durchgeführt.") { PoliticsNewsEngine.lobbySenate(it, budget) }
    fun startResearch(projectId: String) = updateState("Forschungsprojekt gestartet.") { PoliticsNewsEngine.startResearchProject(it, projectId) }
    fun publishReport(title: String, body: String, category: NewsCategory, visibility: VisibilityLevel, affected: List<String>) =
        updateState("Bericht veröffentlicht (${category.labelDe}).") {
            PoliticsNewsEngine.publishPlayerReport(it, title, body, category, visibility, affected)
        }
    fun voteMeeting(meetingId: String, voteFor: Boolean) = updateState("Stimme in Hauptversammlung abgegeben.") {
        InvestorAiEngine.voteOnShareholderMeeting(it, meetingId, voteFor)
    }
    fun executeStaffRec(recId: String) = updateState("Stabsempfehlung ausgeführt.") { CommandStaffEngine.executeRecommendation(it, recId) }
    fun toggleStaffDelegation(role: StaffRole) = updateState("Handlungsvollmacht aktualisiert.") { CommandStaffEngine.toggleAdvisorDelegation(it, role) }

    // === WORLD EDITOR / HIGH COMMAND ===
    fun toggleSandbox() = updateState("Spielmodus umgeschaltet.") { WorldEditorEngine.toggleSandboxMode(it) }
    fun editorSetCompany(companyId: String, price: Double, shares: Long?) =
        updateState("[EDITOR] Unternehmensdaten angepasst.") { WorldEditorEngine.setCompanyPriceAndShares(it, companyId, price, shares) }
    fun editorAdjustGarCash(delta: Double) = updateState("[EDITOR] GAR-Liquidität angepasst.") { WorldEditorEngine.adjustGarTreasuryCash(it, delta) }
    fun editorAdjustPrivateCash(delta: Double) = updateState("[EDITOR] Privates Bargeld angepasst.") { WorldEditorEngine.adjustPrivateCash(it, delta) }
    fun editorSpawnShip(classId: String, name: String) = updateState("[EDITOR] Schiff in Dienst gestellt.") { WorldEditorEngine.spawnShip(it, classId, name) }
    fun editorSetPlanetFaction(planetId: String, faction: FactionId) = updateState("[EDITOR] Planetenfraktion geändert.") { WorldEditorEngine.setPlanetFaction(it, planetId, faction) }
    fun editorTriggerCrisis(title: String, severity: Double) = updateState("[EDITOR] Wirtschaftskrise ausgelöst.") { WorldEditorEngine.triggerEconomicCrisis(it, title, severity) }
    fun editorAdvanceDays(days: Int) = updateState("[EDITOR] Zeit vorgestellt.") { WorldEditorEngine.advanceTimeByEditor(it, days) }
}

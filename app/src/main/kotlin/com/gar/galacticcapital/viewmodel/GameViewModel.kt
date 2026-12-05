package com.gar.galacticcapital.viewmodel

import android.app.Application
import android.net.Uri
import java.io.ByteArrayOutputStream
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.gar.galacticcapital.data.GameDatabase
import com.gar.galacticcapital.data.GameRepository
import com.gar.galacticcapital.data.LlmAdvisorClient
import com.gar.galacticcapital.data.AdvisorSecretStore
import com.gar.galacticcapital.data.SaveSlotEntity
import com.gar.galacticcapital.sim.engine.*
import com.gar.galacticcapital.sim.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class UiFeedback(
    val message: String,
    val isError: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GameRepository(GameDatabase.getInstance(application).saveSlotDao(), application)
    private val stateMutex = Mutex()
    private val advisorSecrets = AdvisorSecretStore(application)

    private val _state = MutableStateFlow(SimulationEngine.newGame())
    val state: StateFlow<SimulationState> = _state.asStateFlow()

    private val _speed = MutableStateFlow(SimulationSpeed.PAUSED)
    val speed: StateFlow<SimulationSpeed> = _speed.asStateFlow()

    private val _activeSlotId = MutableStateFlow("slot_default")
    val activeSlotId: StateFlow<String> = _activeSlotId.asStateFlow()

    private val _feedback = MutableStateFlow<UiFeedback?>(null)
    val feedback: StateFlow<UiFeedback?> = _feedback.asStateFlow()

    private val _showOnboarding = MutableStateFlow(true)
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    private val _llmReply = MutableStateFlow<String?>(null)
    val llmReply: StateFlow<String?> = _llmReply.asStateFlow()

    private val _llmLoading = MutableStateFlow(false)
    val llmLoading: StateFlow<Boolean> = _llmLoading.asStateFlow()

    val saveSlots: StateFlow<List<SaveSlotEntity>> = repo.observeSaveSlots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var simLoopJob: Job? = null
    private var ticksSinceAutoSave = 0
    private var hasActiveSlot = false

    init {
        WorkManager.getInstance(application).cancelUniqueWork("gar_offline_sim")
        viewModelScope.launch(Dispatchers.IO) {
            stateMutex.withLock {
                val existing = repo.getAllSlots()
                if (existing.isNotEmpty()) {
                    val latest = existing.first()
                    val loaded = repo.loadState(latest.slotId)
                    if (loaded != null) {
                        val elapsed = System.currentTimeMillis() - loaded.lastSavedEpochMs
                        val progressed = withContext(Dispatchers.Default) {
                            SimulationEngine.applyOfflineElapsedTime(loaded, elapsed, loaded.savedSpeed)
                        }
                        if (progressed !== loaded) repo.saveState(latest.slotId, progressed.copy(savedSpeed = SimulationSpeed.PAUSED))
                        hasActiveSlot = true
                        _activeSlotId.value = latest.slotId
                        _state.value = progressed
                        if (progressed.date.totalDaysElapsed > 0L) {
                            _showOnboarding.value = false
                        }
                        return@launch
                    }
                    notify("Der letzte Spielstand konnte nicht geladen werden.", isError = true)
                    _activeSlotId.value = "slot_${java.util.UUID.randomUUID()}"
                }
            }
        }
        startSimulationLoop()
    }

    private fun startSimulationLoop() {
        simLoopJob?.cancel()
        simLoopJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                val curSpeed = _speed.value
                if (curSpeed == SimulationSpeed.PAUSED) {
                    delay(180L)
                    continue
                }
                val delayMs = (1000.0 / curSpeed.daysPerSecond).toLong().coerceAtLeast(30L)
                delay(delayMs)
                stateMutex.withLock {
                    if (!hasActiveSlot || _speed.value == SimulationSpeed.PAUSED) return@withLock
                    _state.value = SimulationEngine.stepDay(_state.value)
                    ticksSinceAutoSave++
                    if (ticksSinceAutoSave >= 10) {
                        ticksSinceAutoSave = 0
                        withContext(Dispatchers.IO) {
                            repo.saveState(_activeSlotId.value, _state.value.copy(savedSpeed = _speed.value))
                        }
                    }
                }
            }
        }
    }

    fun dismissOnboarding() {
        _showOnboarding.value = false
    }

    fun setSpeed(newSpeed: SimulationSpeed) {
        _speed.value = newSpeed
    }

    fun stepOneDay() {
        viewModelScope.launch(Dispatchers.Default) {
            stateMutex.withLock {
                _state.value = SimulationEngine.stepDay(_state.value)
            }
        }
    }

    fun stepDays(days: Int) {
        viewModelScope.launch(Dispatchers.Default) {
            stateMutex.withLock {
                _state.value = SimulationEngine.stepDays(_state.value, days)
            }
            saveCurrentSlot()
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    private fun notify(msg: String, isError: Boolean = false) {
        _feedback.value = UiFeedback(msg, isError)
    }

    private fun updateAtomic(
        successMsg: String? = null,
        unchangedErrorMsg: String? = null,
        transform: (SimulationState) -> SimulationState
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            stateMutex.withLock {
                val before = _state.value
                val isolated = before.copy(rng = before.rng.copy())
                val result = transform(isolated)
                val after = if (result === isolated && isolated.rng == before.rng) before else result
                _state.value = after
                if (after === before && unchangedErrorMsg != null) {
                    notify(unchangedErrorMsg, isError = true)
                } else if (after !== before && successMsg != null) {
                    notify(successMsg, isError = false)
                }
            }
        }
    }

    // === SAVE / LOAD / IMPORT / EXPORT ===
    fun saveCurrentSlot() {
        viewModelScope.launch(Dispatchers.IO) {
            val snapshot = stateMutex.withLock {
                if (!hasActiveSlot) return@launch
                val captured = _state.value.copy(savedSpeed = _speed.value)
                repo.saveState(_activeSlotId.value, captured)
                captured
            }
            notify("Gespeichert: ${snapshot.saveSlotName} (${snapshot.date.formatGerman()})")
        }
    }

    suspend fun activateCareer(campaign: SimulationState): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            stateMutex.withLock {
                val newId = "slot_${java.util.UUID.randomUUID()}"
                repo.saveState(newId, campaign)
                _speed.value = SimulationSpeed.PAUSED
                hasActiveSlot = true
                _activeSlotId.value = newId
                _state.value = campaign
                _showOnboarding.value = false
            }
        }
    }

    suspend fun incorporate(charter: Incorporation): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            stateMutex.withLock {
                val updated = CareerEngine.incorporate(_state.value, charter)
                repo.saveState(_activeSlotId.value, updated)
                _state.value = updated
            }
        }
    }

    suspend fun applyProductAction(transform: (SimulationState) -> SimulationState): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                stateMutex.withLock {
                    val updated = transform(_state.value)
                    repo.saveState(_activeSlotId.value, updated)
                    _state.value = updated
                }
            }
        }

    fun converseWith(contactId: String, aboutWork: Boolean) {
        viewModelScope.launch {
            applyProductAction { CareerEngine.converse(it, contactId, aboutWork) }.onFailure {
                notify(it.message ?: "Gespräch konnte nicht gespeichert werden.", true)
            }
        }
    }

    fun selectCorporation(id: String) = updateAtomic {
        val career = it.career
        if (career == null || career.companies.none { company -> company.id == id }) it
        else it.copy(career = career.copy(activeCompanyId = id))
    }

    fun loadSlot(slotId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            stateMutex.withLock {
                val loaded = repo.loadState(slotId)
                if (loaded != null) {
                    _speed.value = SimulationSpeed.PAUSED
                    ticksSinceAutoSave = 0
                    hasActiveSlot = true
                    _activeSlotId.value = slotId
                    _state.value = loaded
                    _showOnboarding.value = false
                    notify("Spielstand geladen: ${loaded.saveSlotName}")
                } else {
                    notify("Spielstand konnte nicht geladen werden.", isError = true)
                }
            }
        }
    }

    fun deleteSlot(slotId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteSlot(slotId)
            notify("Spielstand gelöscht.")
        }
    }

    fun exportSaveFile(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val snapshot = stateMutex.withLock { _state.value }
                val career = snapshot.career?.let { profile ->
                    profile.copy(player = profile.player.copy(portraitFile = null), contacts = profile.contacts.map {
                        it.copy(profile = it.profile.copy(portraitFile = null))
                    })
                }
                val export = SimulationEngine.exportToJson(snapshot.copy(career = career,
                    llmConfig = snapshot.llmConfig.copy(enabled = false)))
                val resolver = getApplication<Application>().contentResolver
                requireNotNull(resolver.openOutputStream(uri, "wt")).bufferedWriter(Charsets.UTF_8).use { it.write(export) }
            }.onSuccess { notify("Spielstand exportiert.") }.onFailure { notify("Die Datei konnte nicht exportiert werden.", true) }
        }
    }

    fun importSaveFile(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val resolver = getApplication<Application>().contentResolver
                val raw = requireNotNull(resolver.openInputStream(uri)).use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(16_384)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        require(output.size() + count <= 32 * 1024 * 1024) { "Die Spielstanddatei übersteigt 32 MiB." }
                        output.write(buffer, 0, count)
                    }
                    output.toString("UTF-8")
                }
                val imported = SimulationEngine.importFromJson(raw)
                require(imported.planets.isNotEmpty() && imported.companies.isNotEmpty()) { "Der Spielstand enthält keine Spielwelt." }
                val career = imported.career?.let { profile ->
                    profile.copy(player = profile.player.copy(portraitFile = null), contacts = profile.contacts.map {
                        it.copy(profile = it.profile.copy(portraitFile = null))
                    })
                }
                val restored = imported.copy(career = career, savedSpeed = SimulationSpeed.PAUSED,
                    llmConfig = imported.llmConfig.copy(enabled = false))
                val newId = "slot_imp_${java.util.UUID.randomUUID()}"
                stateMutex.withLock {
                    repo.saveState(newId, restored)
                    _speed.value = SimulationSpeed.PAUSED
                    hasActiveSlot = true
                    _activeSlotId.value = newId
                    _state.value = restored
                    _showOnboarding.value = false
                }
                notify("Spielstand importiert (${restored.date.formatGerman()}).")
            }.onFailure { failure ->
                notify(failure.message?.takeIf { it == "Die Spielstanddatei übersteigt 32 MiB." || it == "Der Spielstand enthält keine Spielwelt." }
                    ?: "Die Datei konnte nicht als Spielstand geladen werden.", true)
            }
        }
    }

    fun toggleOfflineProgression() {
        viewModelScope.launch(Dispatchers.Default) {
            val next = stateMutex.withLock {
                val enabled = !_state.value.allowOfflineProgression
                _state.value = _state.value.copy(allowOfflineProgression = enabled)
                enabled
            }
            saveCurrentSlot()
            notify(if (next) "Offline-Fortschritt aktiviert." else "Offline-Fortschritt deaktiviert.")
        }
    }

    // === LLM CONFIG & QUERY ===
    fun updateLlmConfig(enabled: Boolean, baseUrl: String, modelName: String, apiKey: String, localHttp: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val config = LlmEndpointConfig(enabled, baseUrl.trim(), modelName.trim(), localHttp)
            if (enabled && !LlmAdvisorClient.validEndpoint(config)) {
                notify("Für diesen Endpunkt ist HTTPS oder eine explizite lokale Freigabe erforderlich.", true)
                return@launch
            }
            runCatching {
                stateMutex.withLock {
                    if (enabled && apiKey.isNotBlank()) advisorSecrets.write(_activeSlotId.value, config.baseUrl, apiKey.trim())
                    val updated = _state.value.copy(llmConfig = config)
                    repo.saveState(_activeSlotId.value, updated)
                    _state.value = updated
                }
            }.onSuccess { notify("LLM-Einstellungen gespeichert.") }
                .onFailure { notify("LLM-Einstellungen konnten nicht gespeichert werden.", true) }
        }
    }

    fun askLlmAdvisor(role: StaffRole, question: String) {
        if (question.isBlank()) return
        viewModelScope.launch {
            _llmLoading.value = true
            val (slotId, snapshot) = stateMutex.withLock { _activeSlotId.value to _state.value }
            val prompt = CommandStaffEngine.buildLlmPromptForAdvisor(snapshot, role, question)
            val result = if (snapshot.llmConfig.enabled) {
                val secret = withContext(Dispatchers.IO) {
                    runCatching { advisorSecrets.read(slotId, snapshot.llmConfig.baseUrl) }
                }
                secret.fold(
                    onSuccess = { LlmAdvisorClient.queryAdvisor(snapshot.llmConfig, prompt, question, it) },
                    onFailure = { LlmAdvisorClient.LlmResult.Error("Der lokale API-Key konnte nicht gelesen werden.") }
                )
            } else {
                val offlineAdvisor = snapshot.staff.find { it.role == role }
                LlmAdvisorClient.LlmResult.Success(
                    "[Offline-KI • ${role.titleDe}]\n${offlineAdvisor?.lastBriefingDe ?: "Lage stabil."}\n\nHinweis: Für freie KI-Gespräche kann unter Mehr → Einstellungen ein lokaler oder OpenAI-kompatibler Endpunkt aktiviert werden."
                )
            }
            _llmReply.value = when (result) {
                is LlmAdvisorClient.LlmResult.Success -> result.replyText
                is LlmAdvisorClient.LlmResult.Error -> result.messageDe
            }
            _llmLoading.value = false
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
    ) = updateAtomic(
        successMsg = "Order ausgeführt/platziert: ${side.labelDe} $quantity× (${type.labelDe})",
        unchangedErrorMsg = "Order abgelehnt: Unzureichende Mittel, freie Aktien oder ungültige Menge."
    ) {
        MatchingEngine.submitOrder(
            it, companyId, "player", ownerType, side, type, quantity,
            limitPrice, triggerPrice, trailingPercent, isShortSell, leverage
        )
    }

    fun cancelOrder(orderId: String) = updateAtomic("Order storniert.") { MatchingEngine.cancelOrder(it, orderId) }

    fun toggleWatchlist(companyId: String) = updateAtomic { s ->
        val cur = s.personal.watchlistCompanyIds
        val next = if (companyId in cur) cur - companyId else cur + companyId
        s.copy(personal = s.personal.copy(watchlistCompanyIds = next))
    }

    fun executeOtcBlock(companyId: String, ownerType: OrderOwnerType, side: OrderSide, qty: Long) =
        updateAtomic("OTC-Blocktrade ausgeführt ($qty Stk.).", "OTC-Blocktrade fehlgeschlagen (Mittel/Bestand prüfen).") {
            MatchingEngine.executeOtcBlockTrade(it, companyId, ownerType, side, qty)
        }

    fun addAutoStrategy(companyId: String, type: AutoStrategyType, budget: Double, intervalDays: Int) =
        updateAtomic("Handelsstrategie aktiviert: ${type.labelDe}") { s ->
            val (id, nextC) = s.nextId("strat")
            val strat = AutoTradingStrategy(id, companyId, OrderOwnerType.PLAYER_PRIVATE, type, budget, intervalDays)
            s.copy(nextIdCounter = nextC, autoStrategies = s.autoStrategies + strat)
        }

    fun injectCapitalToGar(amount: Double) =
        updateAtomic("Kapitaleinlage an GAR verbucht.", "Nicht genügend privates Bargeld.") {
            MatchingEngine.injectPrivateCapitalIntoGar(it, amount)
        }

    fun payGarDividend(perShare: Double) =
        updateAtomic("GAR-Dividende ausgeschüttet.", "GAR-Kasse für Dividende nicht ausreichend.") {
            MatchingEngine.executeGarDividend(it, perShare)
        }

    fun splitGarStock(ratio: Int) = updateAtomic("GAR-Aktiensplit $ratio:1 durchgeführt.") { MatchingEngine.executeGarStockSplit(it, ratio) }
    fun raiseGarCapital(newShares: Long, issuePrice: Double) = updateAtomic("GAR-Kapitalerhöhung durchgeführt.") { MatchingEngine.executeGarCapitalIncrease(it, newShares, issuePrice) }
    fun buybackGarShares(shares: Long) = updateAtomic("GAR-Aktienrückkauf durchgeführt.", "Rückkauf nicht möglich (Kasse/Free Float prüfen).") { MatchingEngine.executeGarShareBuyback(it, shares) }

    fun foundCompany(name: String, ticker: String, sector: SectorType, exchangeId: ExchangeId, capital: Double, isGarSub: Boolean, colorHex: Long) =
        updateAtomic("Unternehmen gegründet: $name ($ticker)", "Gründung fehlgeschlagen (Kapital/Name prüfen).") {
            PoliticsNewsEngine.foundNewCompany(it, name, ticker, sector, exchangeId, capital, isGarSub, colorHex)
        }

    fun launchTakeoverOffer(targetCompanyId: String, premiumPercent: Double = 15.0) =
        updateAtomic("Übernahmeangebot erfolgreich angenommen!", "Übernahme nicht möglich (GAR-Kasse oder Zielstatus prüfen).") {
            InvestorAiEngine.launchTakeoverOffer(it, targetCompanyId, premiumPercent)
        }

    // === ADDITIONAL FINANCIAL MARKETS ===
    fun buyBond(bondId: String, qty: Long) = updateAtomic("Anleihe erworben.", "Privatkapital nicht ausreichend.") { FinancialMarketsEngine.buyBond(it, bondId, qty) }
    fun sellBond(bondId: String, qty: Long) = updateAtomic("Anleihe verkauft.", "Kein ausreichender Bestand.") { FinancialMarketsEngine.sellBond(it, bondId, qty) }
    fun tradeCommodity(type: CommodityType, units: Double, isBuy: Boolean, owner: OrderOwnerType) =
        updateAtomic("${type.labelDe} ${if (isBuy) "gekauft" else "verkauft"}.", "Handel nicht möglich (Mittel/Lager prüfen).") {
            FinancialMarketsEngine.tradeCommodity(it, type, units, isBuy, owner)
        }
    fun buyOption(companyId: String, kind: OptionKind, strike: Double, days: Long, contracts: Long) =
        updateAtomic("Option erworben.", "Privatkapital nicht ausreichend.") { FinancialMarketsEngine.buyOption(it, companyId, kind, strike, days, contracts) }
    fun exerciseOption(optId: String) = updateAtomic("Option ausgeübt.") { FinancialMarketsEngine.exerciseOption(it, optId) }
    fun openFuture(commodity: CommodityType, side: OrderSide, units: Double, days: Long) =
        updateAtomic("Future eröffnet.", "Margin nicht ausreichend.") { FinancialMarketsEngine.openFuture(it, commodity, side, units, days) }
    fun closeFuture(futId: String) = updateAtomic("Future geschlossen.") { FinancialMarketsEngine.closeFuture(it, futId) }
    fun tradeEtf(etfId: String, units: Long, isBuy: Boolean) = updateAtomic("ETF gehandelt.", "Mittel/Bestand nicht ausreichend.") { FinancialMarketsEngine.tradeEtf(it, etfId, units, isBuy) }
    fun tradeFx(code: String, amount: Double, isBuy: Boolean) = updateAtomic("Währung gehandelt ($code).", "Mittel/Bestand nicht ausreichend.") { FinancialMarketsEngine.tradeCurrency(it, code, amount, isBuy) }
    fun buyRealEstate(id: String, owner: OrderOwnerType) = updateAtomic("Immobilie/Station erworben.", "Mittel nicht ausreichend.") { FinancialMarketsEngine.buyRealEstate(it, id, owner) }
    fun investPe(name: String, sector: SectorType, planetId: String, capital: Double) =
        updateAtomic("Private-Equity-Beteiligung abgeschlossen.", "Privatkapital nicht ausreichend.") { FinancialMarketsEngine.investPrivateEquity(it, name, sector, planetId, capital) }
    fun foundBank(name: String, capital: Double, owner: OrderOwnerType) = updateAtomic("Bank gegründet: $name", "Kapital nicht ausreichend (min. 2 Mio.).") { FinancialMarketsEngine.foundBank(it, name, capital, owner) }
    fun foundInsurer(name: String, capital: Double, owner: OrderOwnerType) = updateAtomic("Versicherung gegründet: $name", "Kapital nicht ausreichend (min. 1,5 Mio.).") { FinancialMarketsEngine.foundInsuranceCompany(it, name, capital, owner) }
    fun takeLoan(lender: String, principal: Double, termDays: Int, owner: OrderOwnerType, collateral: String) =
        updateAtomic("Kredit aufgenommen.") { FinancialMarketsEngine.takeLoan(it, lender, principal, termDays, owner, collateral) }
    fun insureShip(shipId: String) = updateAtomic("Schiffsversicherung abgeschlossen.", "Schiff ist bereits versichert.") { FinancialMarketsEngine.insureShip(it, shipId) }

    // === FLEET, SHIPYARDS & BATTLES ===
    fun commissionShip(yardId: String, classId: String, name: String) =
        updateAtomic(
            "Schiffbauauftrag vergeben: $name",
            "Bauauftrag abgelehnt: Kasse, freie Werftdocks, Rohstoffe (Eigenbau) oder historisches Baujahr prüfen."
        ) { FleetIndustryEngine.commissionShip(it, yardId, classId, name) }

    fun cancelBuildOrder(buildOrderId: String) = updateAtomic("Bauauftrag storniert (70% Rückerstattung).") { FleetIndustryEngine.cancelBuildOrder(it, buildOrderId) }
    fun createFleet(name: String, commander: String, planetId: String) = updateAtomic("Flotte erstellt: $name") { FleetIndustryEngine.createFleet(it, name, commander, planetId) }
    fun deployDeliveredProduct(productId: String, fleetId: String) =
        updateAtomic("Einheit zugewiesen.", "Zuweisung abgelehnt. Bestand, Flotte und Kommando prüfen.") {
            FleetIndustryEngine.deployDeliveredProduct(it, productId, fleetId)
        }
    fun dispatchFleet(fleetId: String, destination: String) =
        updateAtomic("Flotte auf dem Weg.", "Reise abgelehnt. Flotte, Hyperraumroute und Treibstoff prüfen.") {
            FleetIndustryEngine.dispatchFleet(it, fleetId, destination)
        }
    fun assignShipToFleet(shipId: String, fleetId: String) = updateAtomic("Schiff der Flotte zugewiesen.") { FleetIndustryEngine.assignShipToFleet(it, shipId, fleetId) }
    fun buildShipyard(planetId: String, name: String) = updateAtomic("Neue GAR-Werft errichtet.", "GAR-Kasse (15 Mio. Cr) nicht ausreichend.") { FleetIndustryEngine.buildNewGarShipyard(it, planetId, name) }
    fun expandShipyard(yardId: String) = updateAtomic("Werft erweitert.", "GAR-Kasse (6,5 Mio. Cr) nicht ausreichend.") { FleetIndustryEngine.expandShipyard(it, yardId) }
    fun acquireShipyard(yardId: String) = updateAtomic("Werft übernommen.", "GAR-Kasse nicht ausreichend.") { FleetIndustryEngine.acquireShipyard(it, yardId) }
    fun repairShip(shipId: String) = updateAtomic("Schiff vollständig repariert.", "Reparatur nicht möglich oder nicht erforderlich.") { FleetIndustryEngine.repairShip(it, shipId) }
    fun modernizeShip(shipId: String) = updateAtomic("Schiff modernisiert.", "Modernisierung nicht möglich (Kasse/Max-Stufe).") { FleetIndustryEngine.modernizeShip(it, shipId) }
    fun toggleLeaseShip(shipId: String) = updateAtomic("Leasingstatus aktualisiert.") { FleetIndustryEngine.toggleLeaseShip(it, shipId) }
    fun toggleMothballShip(shipId: String) = updateAtomic("Flottenstatus aktualisiert.") { FleetIndustryEngine.toggleMothballShip(it, shipId) }
    fun scrapShip(shipId: String) = updateAtomic("Schiff verschrottet & Erlös verbucht.") { FleetIndustryEngine.scrapShip(it, shipId) }
    fun buyAuctionShip(aucId: String) = updateAtomic("Schiff auf Schiffsmarkt erworben.", "GAR-Kasse nicht ausreichend.") { FleetIndustryEngine.buyAuctionShip(it, aucId) }
    fun resolveBattle(name: String, planetId: String, domain: BattleDomain, attFleetId: String, defFleetId: String?, manualOutcome: BattleOutcome? = null) =
        updateAtomic("Schlacht ausgewertet: $name") {
            BattleEngine.resolveBattle(it, name, planetId, domain, attFleetId, defFleetId, manualOutcome)
        }

    // === TRADE, POLITICS, NEWS, STAFF, INVESTORS & EDITOR ===
    fun createTradeRoute(origin: String, dest: String, commodity: CommodityType, volume: Double, escortFleetId: String?) =
        updateAtomic("Handelsroute eingerichtet.", "Handelsroute abgelehnt. Ziel, Embargo, Strecke und Frachtkapazität prüfen.") { TradeLogisticsEngine.createTradeRoute(it, origin, dest, commodity, volume, escortFleetId) }
    fun buildWarehouse(planetId: String) = updateAtomic("Lagerhaus errichtet.", "GAR-Kasse (2,4 Mio. Cr) nicht ausreichend.") { TradeLogisticsEngine.buildWarehouse(it, planetId) }
    fun proposeBill(title: String, desc: String, cat: String, warCredit: Double, taxDelta: Double) =
        updateAtomic("Gesetzesentwurf im Senat eingereicht.") { PoliticsNewsEngine.proposeSenateBill(it, title, desc, cat, warCredit, taxDelta) }
    fun lobbySenate(budget: Double) = updateAtomic("Senatskonsultation durchgeführt.", "GAR-Kasse nicht ausreichend.") { PoliticsNewsEngine.lobbySenate(it, budget) }
    fun startResearch(projectId: String) = updateAtomic("Forschungsprojekt gestartet.", "GAR-Kasse nicht ausreichend.") { PoliticsNewsEngine.startResearchProject(it, projectId) }
    fun publishReport(title: String, body: String, category: NewsCategory, visibility: VisibilityLevel, affected: List<String>) =
        updateAtomic("Bericht veröffentlicht (${category.labelDe}).") {
            PoliticsNewsEngine.publishPlayerReport(it, title, body, category, visibility, affected)
        }
    fun voteMeeting(meetingId: String, voteFor: Boolean) = updateAtomic("Stimme in Hauptversammlung abgegeben.") {
        InvestorAiEngine.voteOnShareholderMeeting(it, meetingId, voteFor)
    }
    fun executeStaffRec(recId: String) = updateAtomic("Stabsempfehlung ausgeführt.") { CommandStaffEngine.executeRecommendation(it, recId) }
    fun toggleStaffDelegation(role: StaffRole) = updateAtomic("Handlungsvollmacht aktualisiert.") { CommandStaffEngine.toggleAdvisorDelegation(it, role) }

    // === WORLD EDITOR / HIGH COMMAND ===
    fun toggleSandbox() = updateAtomic("Spielmodus umgeschaltet.") { WorldEditorEngine.toggleSandboxMode(it) }
    fun editorSetCompany(companyId: String, price: Double, shares: Long?) =
        updateAtomic("[EDITOR] Unternehmensdaten angepasst.") { WorldEditorEngine.setCompanyPriceAndShares(it, companyId, price, shares) }
    fun editorAdjustGarCash(delta: Double) = updateAtomic("[EDITOR] GAR-Liquidität angepasst.") { WorldEditorEngine.adjustGarTreasuryCash(it, delta) }
    fun editorAdjustPrivateCash(delta: Double) = updateAtomic("[EDITOR] Privates Bargeld angepasst.") { WorldEditorEngine.adjustPrivateCash(it, delta) }
    fun editorSpawnShip(classId: String, name: String) = updateAtomic("[EDITOR] Schiff in Dienst gestellt.") { WorldEditorEngine.spawnShip(it, classId, name) }
    fun editorSetPlanetFaction(planetId: String, faction: FactionId) = updateAtomic("[EDITOR] Planetenfraktion geändert.") { WorldEditorEngine.setPlanetFaction(it, planetId, faction) }
    fun editorTriggerCrisis(title: String, severity: Double) = updateAtomic("[EDITOR] Wirtschaftskrise ausgelöst.") { WorldEditorEngine.triggerEconomicCrisis(it, title, severity) }
    fun editorAdvanceDays(days: Int) = updateAtomic("[EDITOR] Zeit vorgestellt.") { WorldEditorEngine.advanceTimeByEditor(it, days) }
}

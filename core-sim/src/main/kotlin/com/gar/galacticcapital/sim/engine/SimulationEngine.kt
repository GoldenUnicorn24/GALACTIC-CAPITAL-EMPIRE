package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.data.SeedWorldBuilder
import com.gar.galacticcapital.sim.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Master Deterministic Simulation Engine for GAR – GALACTIC CAPITAL EMPIRE.
 * Pure Kotlin, thread-safe immutable state transitions, zero Android dependencies,
 * designed to run off the UI thread and be 100% unit-testable.
 */
object SimulationEngine {

    val json: Json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun newGame(config: StartConfiguration = StartConfiguration(), slotName: String = "Kampagne 22 VSY"): SimulationState {
        return MatchingEngine.initializeExchange(SeedWorldBuilder.createNewWorld(config, slotName))
    }

    /**
     * Advances the entire galaxy by 1 deterministic standard day.
     */
    fun stepDay(state: SimulationState): SimulationState {
        var s = state.copy(date = state.date.advanceDays(1), rng = state.rng.copy())
        val day = s.date.totalDaysElapsed

        // 1. Automated Trading Strategies & Conditional Orders
        s = MatchingEngine.runAutoStrategies(s)
        s = MatchingEngine.processConditionalOrders(s)

        // 2. AI Investors & Retail Pool place real orders into the Matching Engine
        s = InvestorAiEngine.tickAiInvestors(s)

        // 3. Check margin liquidations & finalize daily OHLCV candles + indices
        s = MatchingEngine.checkMarginLiquidations(s)
        s = MatchingEngine.finalizeTradingDay(s)

        // 4. Additional Financial Markets (Bonds, Commodities, Options, Futures, ETFs, FX, Banks, Loans, Insurance)
        s = FinancialMarketsEngine.tickDailyMarkets(s)

        // 5. Fleet, Shipyards, Build Queues, Defense Contracts & Auctions
        s = FleetIndustryEngine.tickDailyFleetAndIndustry(s)
        s = ProductEngine.tick(s)

        // 6. Trade Routes, Logistics & Warehouses
        s = TradeLogisticsEngine.tickDailyTrade(s)

        // 7. Politics, Galactic Senate & Research Projects
        s = PoliticsNewsEngine.tickDailyPoliticsAndResearch(s)

        // 8. Refresh Command Staff Briefings every 5 days
        if (day % 5L == 0L) {
            s = CommandStaffEngine.refreshStaffBriefings(s)
        }

        // 9. Quarterly Accounting Close (Depreciation, Tax, Statement Snapshot) every 90 days
        if (day > 0L && day % 90L == 0L) {
            s = AccountingEngine.runQuarterlyClose(s)
        }

        return s
    }

    fun stepDays(state: SimulationState, days: Int): SimulationState {
        var s = state
        val safe = days.coerceIn(0, 3650)
        repeat(safe) {
            s = stepDay(s)
        }
        return s
    }

    /**
     * Optional offline progression when the app was closed.
     * Caps catch-up to 60 simulated days per resume to keep resume snappy.
     */
    fun applyOfflineElapsedTime(state: SimulationState, elapsedMs: Long, speed: SimulationSpeed): SimulationState {
        if (!state.allowOfflineProgression || speed == SimulationSpeed.PAUSED || elapsedMs < 30_000L) return state
        val elapsedMinutes = elapsedMs / 60_000.0
        val daysToAdvance = (elapsedMinutes * 0.5).toInt().coerceIn(1, 60)
        return stepDays(state, daysToAdvance)
    }

    fun migrateIfNeeded(state: SimulationState): SimulationState {
        val mergedAccounts = AccountingEngine.defaultChartOfAccounts().toMutableMap()
        state.gar.ledgerAccounts.forEach { (k, v) -> mergedAccounts[k] = v }
        val ships = if (state.schemaVersion >= 3) state.ships else state.ships.mapValues { (_, ship) ->
            val spec = state.shipClasses[ship.classId]
            if (ship.isPlayerControlled && spec != null && spec.factionOrigin != FactionId.INDEPENDENT &&
                ProcurementPolicy.bloc(spec.factionOrigin) != ProcurementPolicy.bloc(ship.ownerFaction)) {
                ship.copy(legacyPossession = true)
            } else ship
        }
        return MatchingEngine.initializeExchange(state.copy(
            schemaVersion = 3,
            ships = ships,
            gar = state.gar.copy(ledgerAccounts = mergedAccounts)
        ))
    }

    fun exportToJson(state: SimulationState): String = json.encodeToString(state)

    fun importFromJson(payload: String): SimulationState {
        val source = json.parseToJsonElement(payload).let { it as kotlinx.serialization.json.JsonObject }
        val version = (source["schemaVersion"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toIntOrNull() ?: 1
        require(version in 1..3) { "Unbekannte Spielstandversion." }
        val result = json.decodeFromString<SimulationState>(payload).copy(schemaVersion = version)
        return migrateIfNeeded(if (version < 3) result.copy(llmConfig = result.llmConfig.copy(enabled = false)) else result)
    }
}

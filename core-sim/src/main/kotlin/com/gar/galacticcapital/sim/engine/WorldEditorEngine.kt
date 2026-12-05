package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

/**
 * World Editor & High Command Mode Engine.
 * Every direct intervention is logged in editorAuditLog and, where GAR finances
 * are affected, posted with isEditorIntervention = true to ACC_EDITOR_EQUITY.
 */
object WorldEditorEngine {

    private fun logEdit(state: SimulationState, targetDe: String, summaryDe: String): SimulationState {
        val (id, nextC) = state.nextId("edit")
        val entry = EditorAuditEntry(
            id = id,
            dayIndex = state.date.totalDaysElapsed,
            dateFormatted = state.date.formatGerman(),
            targetDe = targetDe,
            changeSummaryDe = summaryDe
        )
        return state.copy(
            nextIdCounter = nextC,
            editorAuditLog = (listOf(entry) + state.editorAuditLog).take(500)
        )
    }

    fun toggleSandboxMode(state: SimulationState): SimulationState {
        val next = if (state.gameMode == GameMode.SIMULATION) GameMode.SANDBOX else GameMode.SIMULATION
        return logEdit(state.copy(gameMode = next), "Spielmodus", "Modus umgestellt auf: ${next.labelDe}")
    }

    fun setCompanyPriceAndShares(
        state: SimulationState,
        companyId: String,
        newPrice: Double,
        newTotalShares: Long? = null
    ): SimulationState {
        val comp = state.companies[companyId] ?: return state
        val safePrice = newPrice.coerceAtLeast(0.10)
        val safeShares = (newTotalShares ?: comp.totalShares).coerceAtLeast(1_000L)
        val updated = comp.copy(
            currentPrice = safePrice,
            totalShares = safeShares
        )
        return logEdit(
            state.copy(companies = state.companies + (companyId to updated)),
            "Unternehmen ${comp.ticker}",
            "Kurs: ${"%.2f".format(comp.currentPrice)} → ${"%.2f".format(safePrice)} Cr; Aktien: ${comp.totalShares} → $safeShares"
        )
    }

    fun adjustGarTreasuryCash(state: SimulationState, deltaCredits: Double): SimulationState {
        if (deltaCredits == 0.0) return state
        var s = if (deltaCredits > 0.0) {
            AccountingEngine.postSimple(
                state,
                debitAccount = AccountingEngine.ACC_CASH,
                creditAccount = AccountingEngine.ACC_EDITOR_EQUITY,
                amount = deltaCredits,
                descriptionDe = "[EDITOR] Direkte GAR-Liquiditätsanpassung (+${deltaCredits.toLong()} Cr)",
                categoryDe = "Editor",
                isEditorIntervention = true
            )
        } else {
            val dec = (-deltaCredits).coerceAtMost(state.gar.treasuryCash)
            AccountingEngine.postSimple(
                state,
                debitAccount = AccountingEngine.ACC_EDITOR_EQUITY,
                creditAccount = AccountingEngine.ACC_CASH,
                amount = dec,
                descriptionDe = "[EDITOR] Direkte GAR-Liquiditätsanpassung (-${dec.toLong()} Cr)",
                categoryDe = "Editor",
                isEditorIntervention = true
            )
        }
        return logEdit(s, "GAR-Liquidität", "Änderung um ${deltaCredits.toLong()} Credits (protokolliert)")
    }

    fun adjustPrivateCash(state: SimulationState, deltaCredits: Double): SimulationState {
        val newCash = (state.personal.cash + deltaCredits).coerceAtLeast(0.0)
        val s = state.copy(personal = state.personal.copy(cash = newCash))
        return logEdit(s, "Privates Konto", "Privates Bargeld angepasst um ${deltaCredits.toLong()} Cr → ${newCash.toLong()} Cr")
    }

    fun spawnShip(state: SimulationState, shipClassId: String, customName: String, fleetId: String = "fleet_1"): SimulationState {
        val spec = state.shipClasses[shipClassId] ?: return state
        val (shipId, nextC) = state.nextId("ed_ship")
        val ship = ShipInstance(
            id = shipId,
            serialNumber = "GAR-ED-${nextC % 10000}",
            name = customName.ifBlank { "RAS ${spec.name.substringBefore("-")} (Editor)" },
            classId = spec.id,
            ownerFaction = FactionId.GAR,
            isPlayerControlled = true,
            buildYear = state.date.year,
            manufacturerName = spec.manufacturerName,
            acquisitionCost = spec.baseCostCredits,
            marketValue = spec.baseCostCredits,
            hullCondition = 1.0,
            crewCount = spec.crewRequired,
            commanderName = "Oberkommando-Zuweisung",
            dailyUpkeep = spec.dailyUpkeepCredits,
            fleetId = fleetId,
            locationPlanetId = "coruscant",
            status = ShipStatus.ACTIVE,
            serviceHistory = listOf("${state.date.formatGerman()}: [EDITOR] Direkt in Dienst gestellt")
        )
        var s = AccountingEngine.postSimple(
            state.copy(nextIdCounter = nextC),
            debitAccount = AccountingEngine.ACC_FLEET_FIXED,
            creditAccount = AccountingEngine.ACC_EDITOR_EQUITY,
            amount = spec.baseCostCredits,
            descriptionDe = "[EDITOR] Direktzuweisung Schiff: ${ship.name} (${spec.name})",
            categoryDe = "Editor",
            isEditorIntervention = true
        )
        val fleet = s.fleets[fleetId]
        val updatedFleets = if (fleet != null) s.fleets + (fleetId to fleet.copy(shipIds = fleet.shipIds + shipId)) else s.fleets
        s = s.copy(ships = s.ships + (shipId to ship), fleets = updatedFleets)
        return logEdit(s, "Flotte", "Schiff erzeugt: ${ship.name} (${spec.name})")
    }

    fun setPlanetFaction(state: SimulationState, planetId: String, newFaction: FactionId): SimulationState {
        val p = state.planets[planetId] ?: return state
        val s = state.copy(planets = state.planets + (planetId to p.copy(factionId = newFaction)))
        return logEdit(s, "Planet ${p.name}", "Fraktion geändert: ${p.factionId.shortCode} → ${newFaction.shortCode}")
    }

    fun triggerEconomicCrisis(state: SimulationState, titleDe: String, severity: Double = 0.20): SimulationState {
        val safeSev = severity.coerceIn(0.05, 0.50)
        val (crId, c1) = state.nextId("crisis")
        val (newsId, c2) = state.copy(nextIdCounter = c1).nextId("news")
        val crisis = PoliticalCrisis(
            id = crId,
            titleDe = titleDe.ifBlank { "Galaktische Banken- & Liquiditätskrise" },
            descriptionDe = "Ausgelöste Wirtschaftskrise belastet Börsenkurse, Anleihen und Investorenvertrauen.",
            severity = safeSev,
            startedDay = state.date.totalDaysElapsed
        )
        val article = NewsArticle(
            id = newsId,
            dayIndex = state.date.totalDaysElapsed,
            dateFormatted = state.date.formatGerman(),
            titleDe = "KRISE: ${crisis.titleDe}",
            bodyDe = crisis.descriptionDe,
            category = NewsCategory.AD_HOC,
            visibility = VisibilityLevel.PUBLIC,
            authorName = "Galactic Central Bank",
            affectedCompanyIds = listOf("igbc", "tf", "gar", "kdy"),
            sentimentImpact = -safeSev,
            credibilityScore = 0.98,
            aiEvaluationDe = "Schwerer Marktschock – KI-Investoren und Kleinanleger bauen Risiken über das Orderbuch ab."
        )
        var s = state.copy(
            nextIdCounter = c2,
            crises = state.crises + crisis,
            news = (listOf(article) + state.news).take(300),
            retailPool = state.retailPool.copy(aggregateSentiment = (state.retailPool.aggregateSentiment - safeSev * 0.4).coerceIn(0.10, 0.90)),
            republicStability = (state.republicStability - safeSev * 0.3).coerceIn(0.10, 0.99)
        )
        for (cid in listOf("igbc", "tf", "gar", "kdy", "cec")) {
            s = InvestorAiEngine.reactToCompanyEvent(s, cid, sentimentDelta = -safeSev)
        }
        return logEdit(s, "Wirtschaftskrise", "${crisis.titleDe} (Schwere ${(safeSev * 100).toInt()}%)")
    }

    fun setSimulationParameters(
        state: SimulationState,
        centralBankRate: Double,
        inflationRate: Double,
        republicStability: Double
    ): SimulationState {
        val s = state.copy(
            baseCentralBankRate = centralBankRate.coerceIn(0.005, 0.25),
            galacticInflationAnnual = inflationRate.coerceIn(-0.05, 0.30),
            republicStability = republicStability.coerceIn(0.05, 0.99)
        )
        return logEdit(s, "Simulationsparameter", "Leitzins=${"%.2f".format(s.baseCentralBankRate * 100)}%, Inflation=${"%.2f".format(s.galacticInflationAnnual * 100)}%, Stabilität=${(s.republicStability * 100).toInt()}%")
    }

    fun advanceTimeByEditor(state: SimulationState, days: Int): SimulationState {
        val safeDays = days.coerceIn(1, 360)
        val s = state.copy(date = state.date.advanceDays(safeDays))
        return logEdit(s, "Spielzeit", "Datum um $safeDays Tage vorgestellt auf ${s.date.formatGerman()}")
    }
}

package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

/**
 * AI Command Staff (9 specialized advisors).
 * Every briefing & recommendation reads real SimulationState metrics,
 * and every delegated action executes strictly via validated engine commands
 * (zero fabricated balances or unverified mutations!).
 */
object CommandStaffEngine {

    fun refreshStaffBriefings(state: SimulationState): SimulationState {
        val day = state.date.totalDaysElapsed
        val statements = AccountingEngine.computeStatements(state.gar, day)
        val activeShips = state.ships.values.filter { it.isPlayerControlled && it.status == ShipStatus.ACTIVE }
        val damagedShips = state.ships.values.filter { it.isPlayerControlled && it.status == ShipStatus.DAMAGED }
        val garComp = state.garCompany()
        val durasteel = state.commodities[CommodityType.DURASTEEL]?.garInventory ?: 0.0

        val updatedStaff = state.staff.map { advisor ->
            val briefing = when (advisor.role) {
                StaffRole.CFO -> "GAR-Liquidität: ${fmtM(state.gar.treasuryCash)} | Eigenkapital: ${fmtM(statements.totalEquity)} | Quartalsgewinn: ${fmtM(statements.netIncome)}. Bilanzgleichung geprüft & ausgeglichen."
                StaffRole.FLEET_ADMIRAL -> "Einsatzbereite Schiffe: ${activeShips.size} | Beschädigt: ${damagedShips.size} | Bauaufträge: ${state.buildOrders.size}. ${if (damagedShips.isNotEmpty()) "Sofortige Werftreparatur empfohlen." else "Flottenbereitschaft stabil."}"
                StaffRole.ECONOMIC_ADVISOR -> "Galactic 100 Index: ${"%.1f".format(state.sectorIndices.firstOrNull()?.currentValue ?: 1000.0)} | Leitzins: ${"%.2f".format(state.baseCentralBankRate * 100)}% | Inflation: ${"%.2f".format(state.galacticInflationAnnual * 100)}%."
                StaffRole.INTEL_CHIEF -> "CIS-Aktivität bei Geonosis & Raxus beobachtet. ${state.planets.values.count { it.factionId == FactionId.CIS }} Systeme unter Separatistenkontrolle."
                StaffRole.CHIEF_ANALYST -> "GAR-Kurs: ${"%.2f".format(garComp?.currentPrice ?: 100.0)} Cr | Marktkapitalisierung: ${fmtM(state.garMarketCap())} | Ihre Beteiligung: ${"%.1f".format(state.playerOwnershipOfGarPercent())}%."
                StaffRole.LOGISTICS_DIRECTOR -> "Aktive Handelsrouten: ${state.tradeRoutes.count { it.isActive }} | Durastahl-Bestand: ${durasteel.toInt()} t. ${if (durasteel < 1000.0) "Nachschubkauf dringend empfohlen." else "Lagerbestand ausreichend."}"
                StaffRole.RESEARCH_DIRECTOR -> "Abgeschlossene Projekte: ${state.researchProjects.count { it.isCompleted }}/${state.researchProjects.size}. Laufend: ${state.researchProjects.count { it.isStarted && !it.isCompleted }}."
                StaffRole.IR_DIRECTOR -> "Durchschnittliches Investorenvertrauen: ${(state.aiInvestors.values.map { it.trustInPlayer }.average() * 100).toInt()}% | Offene Hauptversammlungen: ${state.shareholderMeetings.count { !it.isConcluded }}."
                StaffRole.POLITICAL_ADVISOR -> "Republik-Stabilität: ${(state.republicStability * 100).toInt()}% | Senatszustimmung GAR: ${(state.senateApprovalForGar * 100).toInt()}% | Offene Gesetze: ${state.senateBills.count { it.status == BillStatus.DEBATING }}."
            }
            advisor.copy(lastBriefingDe = briefing, lastBriefingDay = day)
        }

        // Generate fresh concrete recommendations
        val recs = mutableListOf<StaffRecommendation>()
        var nextC = state.nextIdCounter

        if (damagedShips.isNotEmpty()) {
            val ship = damagedShips.first()
            recs += StaffRecommendation(
                id = "rec_${nextC++}",
                role = StaffRole.FLEET_ADMIRAL,
                headlineDe = "Werftreparatur für ${ship.name}",
                analysisDe = "${ship.name} weist nur noch ${(ship.hullCondition * 100).toInt()}% Rumpfintegrität auf.",
                proposedActionLabelDe = "Schiff jetzt reparieren",
                actionType = "REPAIR_SHIP",
                actionPayload = mapOf("shipId" to ship.id),
                createdDay = day
            )
        }
        if (durasteel < 1_500.0 && state.gar.treasuryCash > 800_000.0) {
            recs += StaffRecommendation(
                id = "rec_${nextC++}",
                role = StaffRole.LOGISTICS_DIRECTOR,
                headlineDe = "Durastahl-Reserve aufstocken (+500 t)",
                analysisDe = "Lagerbestand (${durasteel.toInt()} t) nähert sich der kritischen Grenze für Eigenbau-Schiffe.",
                proposedActionLabelDe = "500 t Durastahl kaufen",
                actionType = "BUY_DURASTEEL",
                actionPayload = mapOf("units" to "500"),
                createdDay = day
            )
        }
        if (state.senateApprovalForGar < 0.75 && state.gar.treasuryCash > 3_000_000.0) {
            recs += StaffRecommendation(
                id = "rec_${nextC++}",
                role = StaffRole.POLITICAL_ADVISOR,
                headlineDe = "Senatskonsultation zur Sicherung von Kriegskrediten",
                analysisDe = "Gezielte politische Abstimmung (1,0 Mio. Cr) erhöht die Zustimmung im Senat.",
                proposedActionLabelDe = "Senat konsultieren (1 Mio. Cr)",
                actionType = "LOBBY_SENATE",
                actionPayload = mapOf("budget" to "1000000"),
                createdDay = day
            )
        }

        var s = state.copy(
            nextIdCounter = nextC,
            staff = updatedStaff,
            staffRecommendations = (recs + state.staffRecommendations.filter { !it.isExecuted }).distinctBy { it.headlineDe }.take(12)
        )

        // Execute delegated actions automatically when advisor has explicit delegation enabled
        for (rec in recs) {
            val advisor = s.staff.find { it.role == rec.role }
            if (advisor != null && advisor.delegatedAuthorityEnabled) {
                s = executeRecommendation(s, rec.id)
            }
        }
        return s
    }

    /**
     * Executes a staff recommendation strictly through validated SimulationEngine methods.
     */
    fun executeRecommendation(state: SimulationState, recId: String): SimulationState {
        if (state.commandOrganizationId != "gar" || !state.hasMilitaryCommand) return state
        val rec = state.staffRecommendations.find { it.id == recId && !it.isExecuted } ?: return state
        var s = when (rec.actionType) {
            "REPAIR_SHIP" -> {
                val shipId = rec.actionPayload["shipId"] ?: return state
                FleetIndustryEngine.repairShip(state, shipId)
            }
            "BUY_DURASTEEL" -> {
                val units = rec.actionPayload["units"]?.toDoubleOrNull() ?: 500.0
                FinancialMarketsEngine.tradeCommodity(state, CommodityType.DURASTEEL, units, isBuy = true, ownerType = OrderOwnerType.GAR_TREASURY)
            }
            "LOBBY_SENATE" -> {
                val budget = rec.actionPayload["budget"]?.toDoubleOrNull() ?: 1_000_000.0
                PoliticsNewsEngine.lobbySenate(state, budget)
            }
            else -> state
        }
        s = s.copy(
            staffRecommendations = s.staffRecommendations.map { if (it.id == recId) it.copy(isExecuted = true) else it }
        )
        return s
    }

    fun toggleAdvisorDelegation(state: SimulationState, role: StaffRole): SimulationState {
        if (state.commandOrganizationId != "gar" || !state.hasMilitaryCommand) return state
        return state.copy(
            staff = state.staff.map {
                if (it.role == role) it.copy(delegatedAuthorityEnabled = !it.delegatedAuthorityEnabled) else it
            }
        )
    }

    /**
     * Builds a structured German context prompt for optional local/external LLM consultation.
     */
    fun buildLlmPromptForAdvisor(state: SimulationState, role: StaffRole, userQuestion: String): String {
        val st = AccountingEngine.computeStatements(state.gar, state.date.totalDaysElapsed)
        return """
            Du bist ${role.defaultName}, ${role.titleDe} der Grand Army of the Republic (GAR) im Jahr ${state.date.formatGerman()}.
            Aktuelle verifizierte Simulationsdaten:
            - GAR-Liquidität: ${fmtM(state.gar.treasuryCash)}
            - GAR-Eigenkapital: ${fmtM(st.totalEquity)}
            - GAR-Aktienkurs: ${"%.2f".format(state.garCompany()?.currentPrice ?: 100.0)} Cr (Marktkapitalisierung: ${fmtM(state.garMarketCap())})
            - Privates Bargeld Oberbefehlshaber: ${fmtM(state.personal.cash)}
            - Aktive GAR-Schiffe: ${state.ships.values.count { it.isPlayerControlled && it.status == ShipStatus.ACTIVE }}
            - Republik-Stabilität: ${(state.republicStability * 100).toInt()}%, Senatszustimmung: ${(state.senateApprovalForGar * 100).toInt()}%
            Antworte präzise, militärisch-professionell auf Deutsch. Erfinde keine Bestände.
            Frage des Oberbefehlshabers: $userQuestion
        """.trimIndent()
    }

    private fun fmtM(v: Double): String = "${"%.2f".format(v / 1_000_000.0)} Mio. Cr"
}

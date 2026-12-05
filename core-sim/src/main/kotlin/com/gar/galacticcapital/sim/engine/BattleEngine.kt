package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

object BattleEngine {

    /**
     * Simulates a space, ground, or combined battle (automatically or with manual outcome override).
     * Applies real ship damage/losses, insurance payouts, planetary conquest, war spoils,
     * news publication, and market/investor confidence ripple effects.
     */
    fun resolveBattle(
        state: SimulationState,
        battleNameDe: String,
        planetId: String,
        domain: BattleDomain,
        attackerFleetId: String,
        defenderFleetId: String?,
        manualOutcome: BattleOutcome? = null,
        manualAttackerLosses: Int? = null,
        manualDefenderLosses: Int? = null
    ): SimulationState {
        val planet = state.planets[planetId] ?: return state
        val attFleet = state.fleets[attackerFleetId] ?: return state
        val defFleet = defenderFleetId?.let { state.fleets[it] }

        if (!state.hasMilitaryCommand || attFleet.organizationId != state.commandOrganizationId ||
            (defenderFleetId != null && defFleet == null)) return state
        val sandboxManual = state.gameMode == GameMode.SANDBOX && manualOutcome != null
        if (!sandboxManual && (manualOutcome != null || manualAttackerLosses != null || manualDefenderLosses != null)) return state
        if (!sandboxManual && (attFleet.locationPlanetId != planetId || attFleet.travelDestinationId != null ||
                defFleet?.let { it.locationPlanetId != planetId || it.travelDestinationId != null } == true)) return state
        if (ProcurementPolicy.bloc(attFleet.factionId) == ProcurementPolicy.bloc(defFleet?.factionId ?: planet.factionId)) return state
        if (state.battles.any { it.dayIndex == state.date.totalDaysElapsed && attackerFleetId in it.attacker.fleetIds }) return state
        val rng = state.rng.copy()

        val attShips = attFleet.shipIds.mapNotNull { state.ships[it] }.filter { it.status == ShipStatus.ACTIVE || it.status == ShipStatus.DAMAGED }
        val defShips = defFleet?.shipIds?.mapNotNull { state.ships[it] }?.filter { it.status == ShipStatus.ACTIVE || it.status == ShipStatus.DAMAGED } ?: emptyList()

        if (attShips.isEmpty() && (domain == BattleDomain.SPACE || (attFleet.groundTroopRegiments <= 0 && attFleet.groundProducts.isEmpty()))) return state

        fun groundPower(fleet: Fleet?): Double {
            if (domain == BattleDomain.SPACE || fleet == null) return 0.0
            return fleet.groundProducts.entries.sumOf { (id, quantity) ->
                val design = state.blueprints[id]?.design ?: return@sumOf 0.0
                quantity * (design.firepower * 3.0 + design.armor * 2.0 + design.mobility)
            }
        }
        val attPower = attShips.sumOf { ship ->
            val sp = state.shipClasses[ship.classId]
            val base = (sp?.firepower ?: 20.0) + (sp?.shielding ?: 20.0) * 0.7 + (sp?.armor ?: 20.0) * 0.5
            base * ship.hullCondition * (1.0 + ship.modernizationLevel * 0.12)
        } + attFleet.groundTroopRegiments * (if (domain == BattleDomain.GROUND) 18.0 else 4.0) + groundPower(attFleet)

        val defPower = defShips.sumOf { ship ->
            val sp = state.shipClasses[ship.classId]
            val base = (sp?.firepower ?: 20.0) + (sp?.shielding ?: 20.0) * 0.7 + (sp?.armor ?: 20.0) * 0.5
            base * ship.hullCondition
        } + (defFleet?.groundTroopRegiments ?: 10) * (if (domain == BattleDomain.GROUND) 18.0 else 4.0) + planet.planetaryDefense * 3.5 + groundPower(defFleet)

        val ratio = (attPower / defPower.coerceAtLeast(10.0)) * (0.85 + rng.nextDouble() * 0.30)
        val outcome = manualOutcome ?: when {
            ratio >= 1.15 -> BattleOutcome.ATTACKER_VICTORY
            ratio <= 0.85 -> BattleOutcome.DEFENDER_VICTORY
            else -> BattleOutcome.TACTICAL_RETREAT
        }

        var s = state.copy(rng = rng)
        val updatedShips = s.ships.toMutableMap()
        var attLost = 0
        var attDamaged = 0
        var defLost = 0
        var defDamaged = 0
        var repairEstimate = 0.0
        var insurancePayoutTotal = 0.0

        // Apply losses/damage to attacker ships
        var destroyedBookValue = 0.0
        var defenderDestroyedBookValue = 0.0
        val targetAttLosses = manualAttackerLosses ?: when (outcome) {
            BattleOutcome.ATTACKER_VICTORY -> if (attShips.size > 3 && ratio < 1.5) 1 else 0
            BattleOutcome.DEFENDER_VICTORY -> (attShips.size * 0.35).toInt().coerceAtLeast(if (attShips.isNotEmpty()) 1 else 0)
            else -> (attShips.size * 0.15).toInt()
        }
        attShips.forEachIndexed { idx, ship ->
            if (idx < targetAttLosses) {
                if (s.organizationAccount(ship.ownerOrganizationId) != null) {
                    destroyedBookValue += ship.marketValue
                }
                updatedShips[ship.id] = ship.copy(
                    hullCondition = 0.0,
                    status = ShipStatus.DESTROYED,
                    fleetId = null,
                    marketValue = 0.0,
                    serviceHistory = ship.serviceHistory + "${s.date.formatGerman()}: Zerstört in $battleNameDe bei ${planet.name}"
                )
                attLost++
                // Check insurance claim!
                val pol = s.insurancePolicies.find { it.insuredAssetId == ship.id && it.isActive }
                if (pol != null) {
                    insurancePayoutTotal += pol.coverageAmount
                    s = s.copy(insurancePolicies = s.insurancePolicies.map { if (it.id == pol.id) it.copy(isActive = false) else it })
                }
            } else {
                val dmg = (0.08 + s.rng.nextDouble() * (if (outcome == BattleOutcome.DEFENDER_VICTORY) 0.40 else 0.22)).coerceIn(0.05, 0.70)
                val newHull = (ship.hullCondition - dmg).coerceAtLeast(0.15)
                updatedShips[ship.id] = ship.copy(
                    hullCondition = newHull,
                    status = if (newHull < 0.75) ShipStatus.DAMAGED else ShipStatus.ACTIVE,
                    serviceHistory = ship.serviceHistory + "${s.date.formatGerman()}: Gefechtseinsatz in $battleNameDe (${(newHull * 100).toInt()}% Rumpf)"
                )
                attDamaged++
                repairEstimate += ship.acquisitionCost * dmg * 0.45
            }
        }

        // Apply losses/damage to defender ships
        val targetDefLosses = manualDefenderLosses ?: when (outcome) {
            BattleOutcome.ATTACKER_VICTORY -> (defShips.size * 0.45).toInt().coerceAtLeast(if (defShips.isNotEmpty()) 1 else 0)
            BattleOutcome.DEFENDER_VICTORY -> if (defShips.size > 3) 1 else 0
            else -> (defShips.size * 0.15).toInt()
        }
        defShips.forEachIndexed { idx, ship ->
            if (idx < targetDefLosses) {
                if (s.organizationAccount(ship.ownerOrganizationId) != null) defenderDestroyedBookValue += ship.marketValue
                updatedShips[ship.id] = ship.copy(hullCondition = 0.0, status = ShipStatus.DESTROYED, fleetId = null, marketValue = 0.0)
                defLost++
            } else {
                val dmg = (0.10 + s.rng.nextDouble() * 0.30).coerceIn(0.05, 0.65)
                val newHull = (ship.hullCondition - dmg).coerceAtLeast(0.15)
                updatedShips[ship.id] = ship.copy(hullCondition = newHull, status = ShipStatus.DAMAGED)
                defDamaged++
            }
        }
        s = s.copy(ships = updatedShips)

        // Write off destroyed player ship book value in double-entry accounting
        if (destroyedBookValue > 0.0) {
            s = FleetIndustryEngine.postOrganizationEntry(
                s,
                organizationId = attFleet.organizationId,
                debitAccount = AccountingEngine.ACC_EXP_FLEET,
                creditAccount = AccountingEngine.ACC_FLEET_FIXED,
                amount = destroyedBookValue,
                descriptionDe = "Abschreibung Totalverlust Schiffe in $battleNameDe",
                categoryDe = "Militär"
            )
        }

        if (defFleet != null && defenderDestroyedBookValue > 0) {
            s = FleetIndustryEngine.postOrganizationEntry(s, AccountingEngine.ACC_EXP_FLEET,
                AccountingEngine.ACC_FLEET_FIXED, defenderDestroyedBookValue, "Abschreibung Totalverlust · $battleNameDe",
                "Militär", defFleet.organizationId)
        }

        // Clean destroyed ship IDs from fleets
        s = s.copy(
            fleets = s.fleets.mapValues { (_, fl) ->
                fl.copy(shipIds = fl.shipIds.filter { updatedShips[it]?.status != ShipStatus.DESTROYED })
            }
        )

        // Insurance payout accounting
        if (insurancePayoutTotal > 0.0) {
            s = FleetIndustryEngine.postOrganizationEntry(
                s,
                organizationId = attFleet.organizationId,
                debitAccount = AccountingEngine.ACC_CASH,
                creditAccount = AccountingEngine.ACC_REV_FINANCE,
                amount = insurancePayoutTotal,
                descriptionDe = "Flotten-Versicherungsentschädigung nach $battleNameDe",
                categoryDe = "Finanzen"
            )
        }

        // Planetary conquest & war spoils
        val conquered = outcome == BattleOutcome.ATTACKER_VICTORY && planet.factionId != attFleet.factionId
        val warSpoils = 0.0
        if (conquered) {
            s = s.copy(planets = s.planets + (planetId to planet.copy(factionId = attFleet.factionId)))
        }

        // Market & Investor sentiment impact (strictly via AI investor orders & MatchingEngine!)
        val garWon = (outcome == BattleOutcome.ATTACKER_VICTORY && (attFleet.factionId == FactionId.GAR || attFleet.factionId == FactionId.REPUBLIC)) ||
            (outcome == BattleOutcome.DEFENDER_VICTORY && (defFleet?.factionId == FactionId.GAR || defFleet?.factionId == FactionId.REPUBLIC))
        val sentimentImpact = if (garWon) 0.14 else -0.16

        val affectedIds = listOf("gar", "kdy", "rothana", "blastech", "baktoid", "hoersch_kessel")
        s = s.copy(
            aiInvestors = s.aiInvestors.mapValues { (_, inv) ->
                val delta = if (garWon) 0.025 else -0.035
                inv.copy(trustInPlayer = (inv.trustInPlayer + delta).coerceIn(0.05, 0.99))
            },
            senateApprovalForGar = (s.senateApprovalForGar + if (garWon) 0.04 else -0.05).coerceIn(0.10, 0.99)
        )
        s = InvestorAiEngine.reactToCompanyEvent(s, "gar", sentimentDelta = sentimentImpact)
        if (attLost > 0) {
            s = InvestorAiEngine.reactToCompanyEvent(s, "kdy", sentimentDelta = 0.06)
        }

        val (batId, c1) = s.nextId("bat")
        val (newsId, c2) = s.copy(nextIdCounter = c1).nextId("news")
        val (chrId, c3) = s.copy(nextIdCounter = c2).nextId("chr")

        val summary = buildString {
            append("${domain.labelDe} bei ${planet.name}: ${outcome.labelDe}. ")
            append("Verluste Angreifer: $attLost zerstört / $attDamaged beschädigt. ")
            append("Verluste Verteidiger: $defLost zerstört / $defDamaged beschädigt. ")
            if (conquered) append("${planet.name} wurde erfolgreich erobert! ")
            if (warSpoils > 0.0) append("Kriegsbeute: ${(warSpoils / 1_000_000.0).let { "%.2f".format(it) }} Mio. Cr. ")
            if (insurancePayoutTotal > 0.0) append("Versicherungszahlung: ${(insurancePayoutTotal / 1_000_000.0).let { "%.2f".format(it) }} Mio. Cr.")
        }

        val record = BattleRecord(
            id = batId,
            nameDe = battleNameDe.ifBlank { "Schlacht von ${planet.name}" },
            planetId = planetId,
            planetName = planet.name,
            domain = domain,
            dayIndex = s.date.totalDaysElapsed,
            dateFormatted = s.date.formatGerman(),
            attacker = BattleParticipant(attFleet.factionId, attFleet.commanderName, listOf(attFleet.id), attPower, attPower * 0.6, attFleet.groundTroopRegiments),
            defender = BattleParticipant(defFleet?.factionId ?: planet.factionId, defFleet?.commanderName ?: "Planetare Garnison", listOfNotNull(defFleet?.id), defPower, defPower * 0.6, defFleet?.groundTroopRegiments ?: 10),
            outcome = outcome,
            isManualResult = manualOutcome != null,
            attackerShipsLost = attLost,
            attackerShipsDamaged = attDamaged,
            defenderShipsLost = defLost,
            defenderShipsDamaged = defDamaged,
            estimatedRepairCost = repairEstimate,
            warSpoilsCredits = warSpoils,
            planetConquered = conquered,
            marketSentimentImpact = sentimentImpact,
            summaryDe = summary
        )

        val battleNews = NewsArticle(
            id = newsId,
            dayIndex = s.date.totalDaysElapsed,
            dateFormatted = s.date.formatGerman(),
            titleDe = "EILMELDUNG: ${record.nameDe} – ${outcome.labelDe}",
            bodyDe = summary,
            category = NewsCategory.BATTLE_REPORT,
            visibility = VisibilityLevel.PUBLIC,
            authorName = "${attFleet.factionId.shortCode} / HoloNet",
            affectedCompanyIds = affectedIds,
            sentimentImpact = sentimentImpact,
            credibilityScore = 0.96,
            aiEvaluationDe = if (garWon) "Stärkt GAR-Aktie und Anlegervertrauen spürbar." else "Erhöhte Volatilität bei Rüstungswerten; Ersatzbedarf stützt Werften."
        )

        val chr = ChronicleEvent(
            id = chrId,
            dayIndex = s.date.totalDaysElapsed,
            dateFormatted = s.date.formatGerman(),
            categoryDe = "Schlacht",
            headlineDe = "${record.nameDe} (${outcome.labelDe})",
            detailDe = summary
        )

        return s.copy(
            nextIdCounter = c3,
            battles = s.battles + record,
            news = (listOf(battleNews) + s.news).take(300),
            chronicle = s.chronicle + chr
        )
    }
}

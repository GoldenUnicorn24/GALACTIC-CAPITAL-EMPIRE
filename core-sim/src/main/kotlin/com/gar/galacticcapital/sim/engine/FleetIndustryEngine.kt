package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

object FleetIndustryEngine {

    /**
     * Commissions a new ship at a GAR-owned shipyard (consuming resources & funds)
     * or outsources construction to an external manufacturer (boosting their revenue & stock!).
     */
    fun commissionShip(
        state: SimulationState,
        shipyardId: String,
        shipClassId: String,
        customName: String
    ): SimulationState {
        val yard = state.shipyards[shipyardId] ?: return state
        val spec = state.shipClasses[shipClassId] ?: return state
        if (ProcurementPolicy.constructionBlock(state, spec, yard) != null) return state
        val account = state.organizationAccount() ?: return state
        val ownYard = state.commandOrganizationId == "gar" && yard.isGarOwned

        // Check active slipway capacity
        val activeAtYard = state.buildOrders.count { it.shipyardId == shipyardId }
        if (activeAtYard >= yard.slipways) return state

        var s = state
        val contractPrice = if (ownYard) spec.baseCostCredits * 0.85 else spec.baseCostCredits * 1.08
        if (!contractPrice.isFinite() || contractPrice <= 0.0 || account.treasuryCash < contractPrice) return state

        // If GAR-owned shipyard, verify & consume raw materials from GAR inventory
        if (ownYard) {
            val steel = s.commodities[CommodityType.DURASTEEL] ?: return state
            val reactors = s.commodities[CommodityType.REACTOR_COMPONENTS] ?: return state
            val elec = s.commodities[CommodityType.ELECTRONICS] ?: return state
            val metals = s.commodities[CommodityType.RARE_METALS] ?: return state
            if (steel.garInventory < spec.durasteelRequired ||
                reactors.garInventory < spec.reactorComponentsRequired ||
                elec.garInventory < spec.electronicsRequired ||
                metals.garInventory < spec.rareMetalsRequired
            ) {
                return state
            }
            s = s.copy(
                commodities = s.commodities + mapOf(
                    CommodityType.DURASTEEL to steel.copy(garInventory = steel.garInventory - spec.durasteelRequired),
                    CommodityType.REACTOR_COMPONENTS to reactors.copy(garInventory = reactors.garInventory - spec.reactorComponentsRequired),
                    CommodityType.ELECTRONICS to elec.copy(garInventory = elec.garInventory - spec.electronicsRequired),
                    CommodityType.RARE_METALS to metals.copy(garInventory = metals.garInventory - spec.rareMetalsRequired)
                )
            )
        }

        // Book payment in double-entry accounting as Work-in-Progress (Unfertige Anlagen)
        s = postOrganizationEntry(
            s,
            debitAccount = AccountingEngine.ACC_WIP_SHIPBUILDING,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = contractPrice,
            descriptionDe = "Werftanzahlung (Unfertige Anlage): ${customName.ifBlank { spec.name }} bei ${yard.name}",
            categoryDe = "Schiffbau"
        )

        // If outsourced to external company, boost their fundamentals & let AI investors trade organically!
        if (!ownYard) {
            val contractor = s.companies[yard.ownerCompanyId]
            if (contractor != null) {
                val updatedContractor = contractor.copy(
                    cash = contractor.cash + contractPrice,
                    contractBacklog = contractor.contractBacklog + contractPrice
                )
                s = s.copy(companies = s.companies + (contractor.id to updatedContractor))
                val impact = (contractPrice / contractor.marketCap.coerceAtLeast(10_000_000.0)).coerceIn(0.03, 0.25)
                s = InvestorAiEngine.reactToCompanyEvent(s, contractor.id, sentimentDelta = impact)
            }
        }

        // Research speed bonus
        val speedBonus = s.researchProjects.filter { s.commandOrganizationId == "gar" && it.isCompleted && it.domainDe == "Schiffbau" }.sumOf { it.efficiencyBonus }
        val totalDays = (spec.buildTimeDays / (yard.buildSpeedMultiplier + speedBonus)).toInt().coerceAtLeast(2)

        val (boId, nextC) = s.nextId("build")
        val order = ShipBuildOrder(
            id = boId,
            shipyardId = yard.id,
            contractorCompanyId = yard.ownerCompanyId,
            shipClassId = spec.id,
            customShipName = customName.trim().take(80).ifBlank { "${s.commandFaction.shortCode} ${spec.name.substringBefore("-")} #$nextC" },
            totalContractPrice = contractPrice,
            daysTotal = totalDays,
            daysRemaining = totalDays,
            qualityGrade = yard.qualityRating,
            startedDay = s.date.totalDaysElapsed,
            organizationId = s.commandOrganizationId,
            ownerFaction = s.commandFaction,
            destinationFleetId = s.fleets.values.firstOrNull { it.organizationId == s.commandOrganizationId && it.locationPlanetId == yard.planetId }?.id
        )
        return s.copy(nextIdCounter = nextC, buildOrders = s.buildOrders + order)
    }

    fun buildNewGarShipyard(state: SimulationState, planetId: String, name: String): SimulationState {
        if (state.commandOrganizationId != "gar" || !state.hasMilitaryCommand) return state
        val planet = state.planets[planetId] ?: return state
        val cost = 15_000_000.0
        if (state.gar.treasuryCash < cost) return state
        var s = AccountingEngine.postSimple(
            state,
            debitAccount = AccountingEngine.ACC_FLEET_FIXED,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = cost,
            descriptionDe = "Bau neuer GAR-Werft auf ${planet.name}: $name",
            categoryDe = "Werft"
        )
        val (syId, nextC) = s.nextId("sy")
        val yard = Shipyard(
            id = syId,
            name = name.ifBlank { "GAR Sektorwerft ${planet.name}" },
            planetId = planetId,
            ownerCompanyId = "gar",
            isGarOwned = true,
            slipways = 2,
            maxShipLengthMeters = 1500.0,
            buildSpeedMultiplier = 1.0,
            qualityRating = 0.90,
            marketValue = cost,
            dailyOperatingCost = 20_000.0
        )
        return s.copy(
            nextIdCounter = nextC,
            shipyards = s.shipyards + (syId to yard),
            planets = s.planets + (planetId to planet.copy(hasShipyard = true))
        )
    }

    fun expandShipyard(state: SimulationState, shipyardId: String): SimulationState {
        if (state.commandOrganizationId != "gar" || !state.hasMilitaryCommand) return state
        val yard = state.shipyards[shipyardId] ?: return state
        if (!yard.isGarOwned) return state
        val cost = 6_500_000.0
        if (state.gar.treasuryCash < cost) return state
        var s = AccountingEngine.postSimple(
            state,
            debitAccount = AccountingEngine.ACC_FLEET_FIXED,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = cost,
            descriptionDe = "Werfterweiterung ${yard.name} (+1 Dockplatz, +600m Kapazität)",
            categoryDe = "Werft"
        )
        val expanded = yard.copy(
            slipways = yard.slipways + 1,
            maxShipLengthMeters = yard.maxShipLengthMeters + 600.0,
            marketValue = yard.marketValue + cost
        )
        return s.copy(shipyards = s.shipyards + (shipyardId to expanded))
    }

    fun acquireShipyard(state: SimulationState, shipyardId: String): SimulationState {
        if (state.commandOrganizationId != "gar" || !state.hasMilitaryCommand) return state
        val yard = state.shipyards[shipyardId] ?: return state
        if (yard.isGarOwned) return state
        val price = yard.marketValue * 1.15
        if (state.gar.treasuryCash < price) return state
        var s = AccountingEngine.postSimple(
            state,
            debitAccount = AccountingEngine.ACC_FLEET_FIXED,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = price,
            descriptionDe = "Übernahme der Werft ${yard.name}",
            categoryDe = "Werft"
        )
        return s.copy(
            shipyards = s.shipyards + (shipyardId to yard.copy(isGarOwned = true, ownerCompanyId = "gar"))
        )
    }

    fun repairShip(state: SimulationState, shipId: String): SimulationState {
        val ship = state.ships[shipId] ?: return state
        if (!ship.isPlayerControlled || ship.ownerOrganizationId != state.commandOrganizationId) return state
        if (ship.status == ShipStatus.IN_BATTLE || ship.hullCondition >= 0.99 || ship.status == ShipStatus.DESTROYED || ship.status == ShipStatus.SCRAPPED) return state
        val damage = 1.0 - ship.hullCondition
        val cost = ship.acquisitionCost * damage * 0.45
        if ((state.organizationAccount()?.treasuryCash ?: 0.0) < cost) return state
        var s = postOrganizationEntry(
            state,
            debitAccount = AccountingEngine.ACC_EXP_FLEET,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = cost,
            descriptionDe = "Reparatur ${ship.name} (${(damage * 100).toInt()}% Rumpfschaden)",
            categoryDe = "Betrieb"
        )
        val repaired = ship.copy(
            hullCondition = 1.0,
            status = ShipStatus.ACTIVE,
            serviceHistory = ship.serviceHistory + "${s.date.formatGerman()}: Vollständige Werftreparatur (${cost.toLong()} Cr)"
        )
        return s.copy(ships = s.ships + (shipId to repaired))
    }

    fun modernizeShip(state: SimulationState, shipId: String): SimulationState {
        val ship = state.ships[shipId] ?: return state
        if (!ship.isPlayerControlled || ship.ownerOrganizationId != state.commandOrganizationId) return state
        if (ship.modernizationLevel >= 3 || ship.status != ShipStatus.ACTIVE) return state
        val cost = ship.acquisitionCost * 0.18
        if ((state.organizationAccount()?.treasuryCash ?: 0.0) < cost) return state
        var s = postOrganizationEntry(
            state,
            debitAccount = AccountingEngine.ACC_FLEET_FIXED,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = cost,
            descriptionDe = "Modernisierung ${ship.name} auf Stufe ${ship.modernizationLevel + 1}",
            categoryDe = "Investition"
        )
        val upgraded = ship.copy(
            modernizationLevel = ship.modernizationLevel + 1,
            shieldEfficiency = ship.shieldEfficiency + 0.12,
            marketValue = ship.marketValue + cost * 0.75,
            serviceHistory = ship.serviceHistory + "${s.date.formatGerman()}: Modernisierung Stufe ${ship.modernizationLevel + 1}"
        )
        return s.copy(ships = s.ships + (shipId to upgraded))
    }

    fun toggleLeaseShip(state: SimulationState, shipId: String): SimulationState {
        val ship = state.ships[shipId] ?: return state
        if (!ship.isPlayerControlled || ship.ownerOrganizationId != state.commandOrganizationId) return state
        val updated = if (ship.status == ShipStatus.LEASED_OUT) {
            ship.copy(status = ShipStatus.ACTIVE, leasedToCompanyId = null, dailyLeaseIncome = 0.0)
        } else if (ship.status == ShipStatus.ACTIVE) {
            ship.copy(
                status = ShipStatus.LEASED_OUT,
                leasedToCompanyId = "corellia_ship_lease",
                dailyLeaseIncome = ship.dailyUpkeep * 1.9
            )
        } else ship
        return state.copy(ships = state.ships + (shipId to updated))
    }

    fun toggleMothballShip(state: SimulationState, shipId: String): SimulationState {
        val ship = state.ships[shipId] ?: return state
        if (!ship.isPlayerControlled || ship.ownerOrganizationId != state.commandOrganizationId) return state
        val updated = when (ship.status) {
            ShipStatus.ACTIVE -> ship.copy(status = ShipStatus.MOTHBALLED)
            ShipStatus.MOTHBALLED -> ship.copy(status = ShipStatus.ACTIVE)
            else -> ship
        }
        return state.copy(ships = state.ships + (shipId to updated))
    }

    fun scrapShip(state: SimulationState, shipId: String): SimulationState {
        val ship = state.ships[shipId] ?: return state
        if (!ship.isPlayerControlled || ship.ownerOrganizationId != state.commandOrganizationId) return state
        if (ship.status == ShipStatus.DESTROYED || ship.status == ShipStatus.SCRAPPED) return state
        val scrapValue = ship.marketValue * 0.35 * ship.hullCondition
        var s = postOrganizationEntry(
            state,
            debitAccount = AccountingEngine.ACC_CASH,
            creditAccount = AccountingEngine.ACC_FLEET_FIXED,
            amount = scrapValue,
            descriptionDe = "Verschrottung ${ship.name} (${ship.serialNumber})",
            categoryDe = "Investition"
        )
        val scrapped = ship.copy(
            status = ShipStatus.SCRAPPED,
            fleetId = null,
            marketValue = 0.0,
            serviceHistory = ship.serviceHistory + "${s.date.formatGerman()}: Außerdienststellung & Verschrottung"
        )
        return s.copy(ships = s.ships + (shipId to scrapped))
    }

    fun buyAuctionShip(state: SimulationState, auctionId: String): SimulationState {
        val listing = state.shipAuctions.find { it.id == auctionId } ?: return state
        val spec = state.shipClasses[listing.shipClassId] ?: return state
        if (ProcurementPolicy.auctionBlock(state, listing) != null) return state
        val account = state.organizationAccount() ?: return state
        if (account.treasuryCash < listing.askingPrice) return state
        var s = postOrganizationEntry(
            state,
            debitAccount = AccountingEngine.ACC_FLEET_FIXED,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = listing.askingPrice,
            descriptionDe = "Schiffskauf: ${listing.shipName} (${listing.sellerName})",
            categoryDe = "Schiffbau"
        )
        listing.sellerCompanyId?.let { sellerId ->
            val seller = s.companies[sellerId] ?: return state
            s = s.copy(companies = s.companies + (sellerId to seller.copy(cash = seller.cash + listing.askingPrice)))
        }
        val destination = s.fleets.values.firstOrNull {
            it.organizationId == s.commandOrganizationId && it.locationPlanetId == s.commandHomePlanetId
        }
        val (shipId, nextC) = s.nextId("ship")
        val instance = ShipInstance(
            id = shipId,
            serialNumber = "${s.commandFaction.shortCode}-AUC-$nextC",
            name = listing.shipName,
            classId = spec.id,
            ownerFaction = s.commandFaction,
            ownerOrganizationId = s.commandOrganizationId,
            isPlayerControlled = true,
            buildYear = maxOf(spec.availableFromYear, s.date.year - 2),
            manufacturerName = spec.manufacturerName,
            acquisitionCost = listing.askingPrice,
            marketValue = listing.askingPrice,
            hullCondition = listing.condition,
            crewCount = spec.crewRequired,
            commanderName = "Neu zugewiesen",
            dailyUpkeep = spec.dailyUpkeepCredits,
            fleetId = destination?.id,
            locationPlanetId = s.commandHomePlanetId,
            status = if (listing.condition < 0.85) ShipStatus.DAMAGED else ShipStatus.ACTIVE,
            serviceHistory = listOf("${s.date.formatGerman()}: Auf dem Schiffsmarkt erworben (${listing.sellerName})")
        )
        val updatedFleets = addToFleet(s, destination, shipId)
        return s.copy(
            nextIdCounter = nextC,
            ships = s.ships + (shipId to instance),
            fleets = updatedFleets,
            shipAuctions = s.shipAuctions.filterNot { it.id == auctionId }
        )
    }

    /**
     * Daily tick for shipyards, build queues, fleet upkeep, lease income, and ship auction market.
     */
    fun tickDailyFleetAndIndustry(state: SimulationState): SimulationState {
        var s = completeFleetTravel(state.copy(rng = state.rng.copy()))
        val day = s.date.totalDaysElapsed

        // 1. Progress build orders
        val remainingOrders = mutableListOf<ShipBuildOrder>()
        for (bo in s.buildOrders) {
            // Small chance of supply bottleneck delay (2%)
            val delayedToday = !bo.isDelayed && s.rng.nextDouble() < 0.015
            if (delayedToday) {
                remainingOrders += bo.copy(daysRemaining = bo.daysRemaining + 2, isDelayed = true, delayReasonDe = "Lieferengpass bei Reaktorkomponenten (+2 Tage)")
                continue
            }
            val nextRem = bo.daysRemaining - 1
            if (nextRem <= 0) {
                val spec = s.shipClasses[bo.shipClassId]
                val yard = s.shipyards[bo.shipyardId]
                if (spec != null && yard != null && s.organizationAccount(bo.organizationId) != null) {
                    val destination = s.fleets[bo.destinationFleetId]?.takeIf {
                        it.organizationId == bo.organizationId && it.locationPlanetId == yard.planetId
                    }
                    val (shipId, nextC) = s.nextId("ship")
                    val instance = ShipInstance(
                        id = shipId,
                        serialNumber = "${bo.ownerFaction.shortCode}-${spec.id.take(3).uppercase()}-$nextC",
                        name = bo.customShipName,
                        classId = spec.id,
                        ownerFaction = bo.ownerFaction,
                        ownerOrganizationId = bo.organizationId,
                        isPlayerControlled = bo.organizationId == s.commandOrganizationId,
                        buildYear = s.date.year,
                        manufacturerName = spec.manufacturerName,
                        acquisitionCost = bo.totalContractPrice,
                        marketValue = spec.baseCostCredits * bo.qualityGrade,
                        hullCondition = 1.0,
                        crewCount = spec.crewRequired,
                        commanderName = "Flottenoffizier",
                        dailyUpkeep = spec.dailyUpkeepCredits,
                        fleetId = destination?.id,
                        locationPlanetId = yard.planetId,
                        status = ShipStatus.ACTIVE,
                        serviceHistory = listOf("${s.date.formatGerman()}: Stapellauf auf ${yard.name}")
                    )
                    val updatedFleets = addToFleet(s, destination, shipId)
                    val (chrId, nextC2) = s.copy(nextIdCounter = nextC).nextId("chr")
                    val event = ChronicleEvent(
                        id = chrId,
                        dayIndex = day,
                        dateFormatted = s.date.formatGerman(),
                        categoryDe = "Flotte",
                        headlineDe = "Stapellauf: ${instance.name} (${spec.name})",
                        detailDe = "Neues Schiff erfolgreich auf ${yard.name} in Dienst gestellt."
                    )
                    // Reclassify completed ship from WIP (1550) to Fleet Fixed Assets (1500)
                    s = postOrganizationEntry(
                        s,
                        organizationId = bo.organizationId,
                        debitAccount = AccountingEngine.ACC_FLEET_FIXED,
                        creditAccount = AccountingEngine.ACC_WIP_SHIPBUILDING,
                        amount = bo.totalContractPrice,
                        descriptionDe = "Aktivierung fertiggestelltes Schiff: ${instance.name} (${spec.name})",
                        categoryDe = "Schiffbau"
                    )
                    if (bo.contractorCompanyId != bo.organizationId) {
                        val contractor = s.companies[bo.contractorCompanyId]
                        if (contractor != null) {
                            s = s.copy(companies = s.companies + (contractor.id to contractor.copy(
                                quarterlyRevenue = contractor.quarterlyRevenue + bo.totalContractPrice,
                                quarterlyNetIncome = contractor.quarterlyNetIncome + bo.totalContractPrice,
                                contractBacklog = (contractor.contractBacklog - bo.totalContractPrice).coerceAtLeast(0.0)
                            )))
                        }
                    }
                    s = s.copy(
                        nextIdCounter = nextC2,
                        ships = s.ships + (shipId to instance),
                        fleets = updatedFleets,
                        chronicle = s.chronicle + event
                    )
                }
            } else {
                remainingOrders += bo.copy(daysRemaining = nextRem, isDelayed = false, delayReasonDe = null)
            }
        }
        s = s.copy(buildOrders = remainingOrders)

        // 2. Daily fleet upkeep, shipyard operating costs & lease income
        var totalUpkeep = 0.0
        var totalLeaseIncome = 0.0
        s.ships.values.filter { it.ownerOrganizationId == "gar" }.forEach { ship ->
            when (ship.status) {
                ShipStatus.ACTIVE, ShipStatus.IN_BATTLE, ShipStatus.DAMAGED -> totalUpkeep += ship.dailyUpkeep
                ShipStatus.MOTHBALLED -> totalUpkeep += ship.dailyUpkeep * 0.15
                ShipStatus.LEASED_OUT -> totalLeaseIncome += ship.dailyLeaseIncome
                else -> Unit
            }
        }
        val shipyardOpCost = s.shipyards.values.filter { it.isGarOwned }.sumOf { it.dailyOperatingCost }
        val totalDailyExpense = totalUpkeep + shipyardOpCost

        // Regular Republic Defense Contract revenue (keeps economy balanced and playable!)
        val activeFleetPower = s.ships.values.filter { it.ownerOrganizationId == "gar" && it.status == ShipStatus.ACTIVE }.size
        val dailyContractRev = 165_000.0 + activeFleetPower * 18_500.0 + (s.senateApprovalForGar * 90_000.0)
        s = AccountingEngine.postSimple(
            s,
            debitAccount = AccountingEngine.ACC_CASH,
            creditAccount = AccountingEngine.ACC_REV_MILITARY,
            amount = dailyContractRev,
            descriptionDe = "Tägliche Verteidigungsvergütung der Galaktischen Republik",
            categoryDe = "Militär"
        )
        if (totalLeaseIncome > 0.0) {
            s = AccountingEngine.postSimple(
                s,
                debitAccount = AccountingEngine.ACC_CASH,
                creditAccount = AccountingEngine.ACC_REV_TRADE,
                amount = totalLeaseIncome,
                descriptionDe = "Leasingeinnahmen vermieteter GAR-Schiffe",
                categoryDe = "Handel"
            )
        }
        if (totalDailyExpense > 0.0) {
            s = AccountingEngine.postSimple(
                s,
                debitAccount = AccountingEngine.ACC_EXP_FLEET,
                creditAccount = if (s.gar.treasuryCash >= totalDailyExpense) AccountingEngine.ACC_CASH else AccountingEngine.ACC_PAYABLES,
                amount = totalDailyExpense,
                descriptionDe = "Täglicher Flotten- & Werftunterhalt",
                categoryDe = "Betrieb"
            )
        }

        for ((organizationId, account) in s.organizationAccounts) {
            val expense = s.ships.values.filter {
                it.ownerOrganizationId == organizationId &&
                    it.status in setOf(ShipStatus.ACTIVE, ShipStatus.DAMAGED, ShipStatus.IN_BATTLE, ShipStatus.MOTHBALLED)
            }.sumOf { if (it.status == ShipStatus.MOTHBALLED) it.dailyUpkeep * 0.15 else it.dailyUpkeep }
            s = postOrganizationEntry(
                s, AccountingEngine.ACC_EXP_FLEET,
                if (account.treasuryCash >= expense) AccountingEngine.ACC_CASH else AccountingEngine.ACC_PAYABLES,
                expense, "Flottenunterhalt", "Betrieb", organizationId
            )
        }

        // 3. Refresh Ship Auction Market every 7 days
        if (day % 7L == 0L || s.shipAuctions.isEmpty()) {
            val pool = listOf("arquitens_light", "cr90_corvette", "consular_c70", "gozanti_cruiser", "action_vi", "gr_75", "yt_1300", "dreadnaught_heavy", "acclamator_1", "pelta_command")
            val active = s.shipAuctions.filter { it.expiresDay > day }.toMutableList()
            while (active.size < 4) {
                val cid = pool[s.rng.nextInt(pool.size)]
                val spec = s.shipClasses[cid] ?: break
                val cond = (0.65 + s.rng.nextDouble() * 0.30).coerceIn(0.60, 0.96)
                val (aucId, nextC) = s.nextId("auc")
                s = s.copy(nextIdCounter = nextC)
                active += ShipAuctionListing(
                    id = aucId,
                    shipClassId = cid,
                    shipName = "MS ${spec.name.substringBefore(" ")}-${nextC % 900}",
                    sellerName = s.companies["cec"]?.name ?: "Corellian Shipbrokers",
                    sellerCompanyId = "cec",
                    sellerFaction = s.companies["cec"]?.factionId,
                    condition = cond,
                    askingPrice = spec.baseCostCredits * cond * 0.88,
                    expiresDay = day + 14L
                )
            }
            s = s.copy(shipAuctions = active)
        }

        return s
    }

    fun cancelBuildOrder(state: SimulationState, buildOrderId: String): SimulationState {
        val bo = state.buildOrders.find { it.id == buildOrderId } ?: return state
        if (bo.organizationId != state.commandOrganizationId) return state
        val account = state.organizationAccount(bo.organizationId) ?: return state
        val refund = bo.totalContractPrice * 0.70
        val contractor = state.companies[bo.contractorCompanyId].takeUnless { bo.contractorCompanyId == bo.organizationId }
        if (contractor != null && contractor.cash < refund) return state
        val penalty = bo.totalContractPrice - refund
        val (jeId, nextC) = state.nextId("je")
        val entry = JournalEntry(
            id = jeId,
            dayIndex = state.date.totalDaysElapsed,
            dateFormatted = state.date.formatGerman(),
            descriptionDe = "Stornierung Bauauftrag ${bo.customShipName} (70% Rückerstattung)",
            categoryDe = "Schiffbau",
            lines = listOf(
                JournalLine(AccountingEngine.ACC_CASH, debit = refund),
                JournalLine(AccountingEngine.ACC_EXP_SHIPYARD, debit = penalty),
                JournalLine(AccountingEngine.ACC_WIP_SHIPBUILDING, credit = bo.totalContractPrice)
            )
        )
        return state.copy(
            nextIdCounter = nextC,
            companies = if (contractor == null) state.companies else state.companies +
                (contractor.id to contractor.copy(cash = contractor.cash - refund,
                    contractBacklog = (contractor.contractBacklog - bo.totalContractPrice).coerceAtLeast(0.0))),
            buildOrders = state.buildOrders.filterNot { it.id == buildOrderId }
        ).withOrganizationAccount(bo.organizationId, AccountingEngine.postJournalEntry(account, entry))
    }

    fun createFleet(state: SimulationState, name: String, commanderName: String, planetId: String): SimulationState {
        if (name.isBlank() || state.planets[planetId] == null || state.organizationAccount() == null) return state
        val (flId, nextC) = state.nextId("fleet")
        val fleet = Fleet(
            id = flId,
            name = name.trim(),
            factionId = state.commandFaction,
            organizationId = state.commandOrganizationId,
            commanderName = commanderName.ifBlank { "Flottenkommandant" },
            locationPlanetId = planetId,
            shipIds = emptyList(),
            groundTroopRegiments = 0,
            missionDe = "Bereitschaft"
        )
        return state.copy(nextIdCounter = nextC, fleets = state.fleets + (flId to fleet))
    }

    fun assignShipToFleet(state: SimulationState, shipId: String, targetFleetId: String): SimulationState {
        val ship = state.ships[shipId] ?: return state
        if (!ship.isPlayerControlled || ship.ownerOrganizationId != state.commandOrganizationId ||
            ship.status !in setOf(ShipStatus.ACTIVE, ShipStatus.DAMAGED)) return state
        val targetFleet = state.fleets[targetFleetId] ?: return state
        if (targetFleet.travelDestinationId != null || state.fleets[ship.fleetId]?.travelDestinationId != null ||
            targetFleet.organizationId != state.commandOrganizationId ||
            targetFleet.locationPlanetId != ship.locationPlanetId) return state
        val cleanedFleets = state.fleets.mapValues { (id, fl) ->
            val without = fl.shipIds.filterNot { it == shipId }
            if (id == targetFleetId) fl.copy(shipIds = without + shipId) else fl.copy(shipIds = without)
        }
        return state.copy(
            ships = state.ships + (shipId to ship.copy(fleetId = targetFleetId, locationPlanetId = targetFleet.locationPlanetId)),
            fleets = cleanedFleets
        )
    }
    fun deployDeliveredProduct(state: SimulationState, productId: String, fleetId: String): SimulationState {
        val fleet = state.fleets[fleetId] ?: return state
        val owner = state.commandOrganizationId
        if (fleet.organizationId != owner || fleet.travelDestinationId != null) return state
        val delivered = state.deliveredProducts[owner] ?: return state
        val available = delivered[productId] ?: return state
        val product = state.blueprints[productId] ?: return state
        val design = product.design
        if (available <= 0 || (design.isMilitary && !state.hasMilitaryCommand)) return state
        val category = design.chassis.shipCategory
        val inventory = state.deliveredProducts + (owner to (delivered + (productId to available - 1)))
        if (category == null) {
            if (design.chassis !in setOf(ProductChassis.WALKER, ProductChassis.REPULSOR, ProductChassis.DROID)) return state
            val updated = fleet.copy(groundProducts = fleet.groundProducts + (productId to ((fleet.groundProducts[productId] ?: 0) + 1)))
            return state.copy(deliveredProducts = inventory, fleets = state.fleets + (fleetId to updated))
        }
        val firm = state.career?.companies?.find { it.id == product.companyId } ?: return state
        val spec = state.shipClasses[product.id] ?: ShipClassSpec(
            id = product.id, name = design.name, category = category, manufacturerCompanyId = firm.id,
            manufacturerName = firm.charter.name, factionOrigin = firm.charter.faction, availableFromYear = state.date.year, isAltTimeline = true,
            lengthMeters = when (category) {
                ShipCategory.STARFIGHTER -> 10.0
                ShipCategory.FRIGATE -> 260.0
                else -> 45.0
            } + design.cargo * 5, baseCostCredits = design.unitCost.toDouble(),
            dailyUpkeepCredits = design.unitCost * (0.008 - design.reliability * 0.0005), buildTimeDays = design.chassis.buildDays,
            crewRequired = if (category == ShipCategory.STARFIGHTER) 1 else 4 + design.cargo * 2,
            cargoCapacityTons = design.cargo * 65.0, firepower = design.firepower * 8.0, shielding = design.shield * 10.0,
            armor = design.armor * 8.0, speed = 25.0 + design.mobility * 8.0, durasteelRequired = 0.0, reactorComponentsRequired = 0.0,
            electronicsRequired = 0.0, rareMetalsRequired = 0.0, assetVisualKey = "unknown", descriptionDe = design.description
        )
        val (id, counter) = state.nextId("ship")
        val ship = ShipInstance(
            id = id, serialNumber = "${state.commandFaction.shortCode}-$counter", name = "${design.name} #$counter",
            classId = spec.id, ownerFaction = state.commandFaction, ownerOrganizationId = owner, buildYear = state.date.year,
            manufacturerName = spec.manufacturerName, acquisitionCost = spec.baseCostCredits, marketValue = spec.baseCostCredits,
            crewCount = spec.crewRequired, dailyUpkeep = spec.dailyUpkeepCredits, fleetId = fleetId, locationPlanetId = fleet.locationPlanetId
        )
        return state.copy(nextIdCounter = counter, deliveredProducts = inventory, shipClasses = state.shipClasses + (spec.id to spec),
            ships = state.ships + (id to ship), fleets = addToFleet(state, fleet, id))
    }

    fun dispatchFleet(state: SimulationState, fleetId: String, destinationId: String): SimulationState {
        val fleet = state.fleets[fleetId] ?: return state
        if (fleet.organizationId != state.commandOrganizationId || fleet.travelDestinationId != null ||
            destinationId == fleet.locationPlanetId || destinationId !in state.planets) return state
        val ships = fleet.shipIds.mapNotNull(state.ships::get)
        if (ships.isEmpty() || ships.any { it.status !in setOf(ShipStatus.ACTIVE, ShipStatus.DAMAGED) ||
                it.ownerOrganizationId != fleet.organizationId || it.locationPlanetId != fleet.locationPlanetId }) return state
        if (state.tradeRoutes.any { it.isActive && it.assignedFreighterIds.any(fleet.shipIds::contains) }) return state
        val days = TradeLogisticsEngine.routeDistance(state, fleet.locationPlanetId, destinationId)?.first ?: return state
        val fuel = days * 0.015
        if (ships.any { it.fuelLevel < fuel }) return state
        val traveling = fleet.copy(travelDestinationId = destinationId, travelArrivalDay = state.date.totalDaysElapsed + days,
            missionDe = "Im Hyperraum")
        return state.copy(
            fleets = state.fleets + (fleet.id to traveling),
            ships = state.ships + ships.associate { it.id to it.copy(fuelLevel = it.fuelLevel - fuel) }
        )
    }

    private fun completeFleetTravel(state: SimulationState): SimulationState {
        var result = state
        val day = state.date.totalDaysElapsed
        for (fleet in state.fleets.values) {
            val destination = fleet.travelDestinationId ?: continue
            if ((fleet.travelArrivalDay ?: Long.MAX_VALUE) > day) continue
            val arrived = fleet.copy(locationPlanetId = destination, travelDestinationId = null, travelArrivalDay = null,
                missionDe = "Bereitschaft")
            result = result.copy(
                fleets = result.fleets + (fleet.id to arrived),
                ships = result.ships + fleet.shipIds.mapNotNull { id ->
                    result.ships[id]?.let { id to it.copy(locationPlanetId = destination) }
                }
            )
        }
        return result
    }

    private fun addToFleet(state: SimulationState, fleet: Fleet?, shipId: String): Map<String, Fleet> =
        if (fleet == null) state.fleets else state.fleets + (fleet.id to fleet.copy(shipIds = fleet.shipIds + shipId))

    internal fun postOrganizationEntry(
        state: SimulationState,
        debitAccount: String,
        creditAccount: String,
        amount: Double,
        descriptionDe: String,
        categoryDe: String,
        organizationId: String = state.commandOrganizationId
    ): SimulationState {
        val account = state.organizationAccount(organizationId) ?: return state
        if (!amount.isFinite() || amount <= 0.0) return state
        val (id, counter) = state.nextId("je")
        val entry = JournalEntry(
            id, state.date.totalDaysElapsed, state.date.formatGerman(), descriptionDe, categoryDe,
            listOf(JournalLine(debitAccount, debit = amount), JournalLine(creditAccount, credit = amount))
        )
        return state.copy(nextIdCounter = counter).withOrganizationAccount(
            organizationId, AccountingEngine.postJournalEntry(account, entry)
        )
    }

}

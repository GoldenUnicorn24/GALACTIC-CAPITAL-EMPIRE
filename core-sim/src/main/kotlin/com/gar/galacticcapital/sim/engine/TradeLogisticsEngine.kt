package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

object TradeLogisticsEngine {

    fun createTradeRoute(
        state: SimulationState,
        originPlanetId: String,
        destinationPlanetId: String,
        commodity: CommodityType,
        volumePerTrip: Double,
        escortFleetId: String? = null
    ): SimulationState {
        val origin = state.planets[originPlanetId] ?: return state
        val dest = state.planets[destinationPlanetId] ?: return state
        if (originPlanetId == destinationPlanetId || volumePerTrip <= 0.0) return state

        if (!volumePerTrip.isFinite() || state.commodities[commodity] == null) return state
        val owner = state.career?.activeCompanyId ?: state.commandOrganizationId
        if (state.organizationAccount(owner) == null) return state
        val faction = ownerFaction(state, owner)
        if (ProcurementPolicy.hostile(faction, origin.factionId) || ProcurementPolicy.hostile(faction, dest.factionId)) return state
        val journey = routeDistance(state, originPlanetId, destinationPlanetId) ?: return state
        val inUse = state.tradeRoutes.filter { it.isActive }.flatMap { it.assignedFreighterIds }.toSet()
        val freighter = state.ships.values.firstOrNull {
            it.ownerOrganizationId == owner && it.locationPlanetId == originPlanetId && it.status == ShipStatus.ACTIVE &&
                it.id !in inUse && (state.shipClasses[it.classId]?.cargoCapacityTons ?: 0.0) >= volumePerTrip &&
                state.shipClasses[it.classId]?.category == ShipCategory.FREIGHTER
        }
        val charter = freighter == null && volumePerTrip <= 500.0
        if (freighter == null && !charter) return state
        if (escortFleetId != null && state.fleets[escortFleetId]?.organizationId != owner) return state
        val (trId, nextC) = state.nextId("tr")
        val route = TradeRoute(
            id = trId,
            nameDe = "${origin.name} → ${dest.name} (${commodity.labelDe})",
            originPlanetId = originPlanetId,
            destinationPlanetId = destinationPlanetId,
            commodity = commodity,
            volumePerTrip = volumePerTrip,
            assignedFreighterIds = listOfNotNull(freighter?.id),
            escortFleetId = escortFleetId,
            cycleDays = journey.first,
            daysUntilDelivery = 0,
            organizationId = owner,
            chartered = charter,
            isActive = true
        )
        return state.copy(nextIdCounter = nextC, tradeRoutes = state.tradeRoutes + route)
    }

    fun buildWarehouse(state: SimulationState, planetId: String, capacityTons: Double = 30_000.0): SimulationState {
        val planet = state.planets[planetId] ?: return state
        val cost = 2_400_000.0
        if (state.commandOrganizationId != "gar" || !capacityTons.isFinite() || capacityTons <= 0 || state.gar.treasuryCash < cost) return state
        var s = AccountingEngine.postSimple(
            state,
            debitAccount = AccountingEngine.ACC_FLEET_FIXED,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = cost,
            descriptionDe = "Errichtung GAR-Lagerhaus auf ${planet.name}",
            categoryDe = "Investition"
        )
        val (whId, nextC) = s.nextId("wh")
        val wh = Warehouse(whId, planetId, capacityTons, emptyMap(), 3_200.0)
        return s.copy(nextIdCounter = nextC, warehouses = s.warehouses + wh)
    }

    fun setPlanetTariff(state: SimulationState, planetId: String, tariffRate: Double): SimulationState {
        val p = state.planets[planetId] ?: return state
        if (!tariffRate.isFinite() || (!state.hasMilitaryCommand && state.gameMode != GameMode.SANDBOX)) return state
        if (state.commandOrganizationId != "gar" && state.gameMode != GameMode.SANDBOX) return state
        if (p.factionId != FactionId.REPUBLIC && p.factionId != FactionId.GAR && state.gameMode != GameMode.SANDBOX) return state
        return state.copy(planets = state.planets + (planetId to p.copy(tariffRate = tariffRate.coerceIn(0.0, 0.25))))
    }

    fun tickDailyTrade(state: SimulationState): SimulationState {
        var result = state.copy(rng = state.rng.copy())
        val routes = ArrayList<TradeRoute>(state.tradeRoutes.size)
        for (route in state.tradeRoutes) {
            var progress = route
            if (route.isActive && result.organizationAccount(route.organizationId) != null) {
                val nextDays = route.daysUntilDelivery - 1
                if (nextDays > 0) progress = route.copy(daysUntilDelivery = nextDays)
                else {
                    val transition = if (route.shipment == null) dispatch(result, route) else deliver(result, route)
                    result = transition.first
                    progress = transition.second
                }
            }
            routes += progress
        }
        val expense = result.warehouses.sumOf { it.dailyUpkeep }
        if (expense > 0.0) result = AccountingEngine.postSimple(
            result, AccountingEngine.ACC_EXP_FLEET,
            if (result.gar.treasuryCash >= expense) AccountingEngine.ACC_CASH else AccountingEngine.ACC_PAYABLES,
            expense, "Lagerhaus-Betriebskosten", "Betrieb"
        )
        return result.copy(tradeRoutes = routes)
    }

    private fun dispatch(state: SimulationState, route: TradeRoute): Pair<SimulationState, TradeRoute> {
        fun blocked(reason: String) = state to route.copy(statusDe = reason, daysUntilDelivery = 1)
        val origin = state.planets[route.originPlanetId] ?: return blocked("Abgangsort fehlt")
        val destination = state.planets[route.destinationPlanetId] ?: return blocked("Zielort fehlt")
        val faction = ownerFaction(state, route.organizationId)
        if (ProcurementPolicy.hostile(faction, origin.factionId) || ProcurementPolicy.hostile(faction, destination.factionId)) {
            return blocked("Route von Embargo betroffen")
        }
        val distance = routeDistance(state, origin.id, destination.id) ?: return blocked("Kein erreichbarer Handelsweg")
        val capacity = if (route.chartered) 500.0 else route.assignedFreighterIds.distinct().sumOf { id ->
            val ship = state.ships[id]?.takeIf {
                it.status == ShipStatus.ACTIVE && it.ownerOrganizationId == route.organizationId && it.locationPlanetId == origin.id
            }
            val spec = state.shipClasses[ship?.classId]
            if (spec?.category == ShipCategory.FREIGHTER) spec.cargoCapacityTons else 0.0
        }
        val market = state.regionalMarkets[origin.id] ?: seedMarket(origin)
        val available = market.inventory[route.commodity] ?: 0.0
        val units = route.volumePerTrip
        if (!units.isFinite() || units <= 0.0 || available < units) return blocked("Ware am Abgangsort fehlt")
        if (capacity < units) return blocked("Frachterkapazität reicht nicht")
        val spot = state.commodities[route.commodity]?.galacticSpotPrice ?: return blocked("Kein Warenpreis")
        val price = spot * (origin.localPriceMultipliers[route.commodity] ?: 1.0)
        val goods = price * units
        val fuel = (2 * distance.first + 1) * (35.0 + units * 0.20)
        val charter = if (route.chartered) distance.first * (100.0 + units * 0.30) else 0.0
        val total = goods + fuel + charter
        val account = state.organizationAccount(route.organizationId) ?: return blocked("Organisationskonto fehlt")
        if (!total.isFinite() || total <= 0.0 || account.treasuryCash < total) return blocked("Kasse deckt Einkauf und Transport nicht")
        val purchased = post(state, route.organizationId, AccountingEngine.ACC_INVENTORY, AccountingEngine.ACC_CASH, total,
            "Einkauf und Transport · ${route.nameDe}")
        val supplied = market.copy(cash = market.cash + total, inventory = market.inventory + (route.commodity to available - units))
        val escort = state.fleets[route.escortFleetId]?.takeIf { it.organizationId == route.organizationId && it.locationPlanetId == origin.id }
        val hasEscort = escort?.shipIds?.any { state.ships[it]?.status == ShipStatus.ACTIVE } == true
        val risk = (distance.second * (if (hasEscort) 0.10 else 0.35)).coerceIn(0.0, 0.45)
        return purchased.copy(regionalMarkets = purchased.regionalMarkets + (origin.id to supplied)) to route.copy(
            shipment = ConvoyShipment(units, total, risk), daysUntilDelivery = distance.first,
            cycleDays = distance.first, statusDe = "Fracht unterwegs"
        )
    }

    private fun deliver(state: SimulationState, route: TradeRoute): Pair<SimulationState, TradeRoute> {
        val shipment = requireNotNull(route.shipment)
        val dest = state.planets[route.destinationPlanetId]
        val market = dest?.let { state.regionalMarkets[it.id] ?: seedMarket(it) }
        val spot = state.commodities[route.commodity]?.galacticSpotPrice ?: route.commodity.basePrice
        val gross = spot * (dest?.localPriceMultipliers?.get(route.commodity) ?: 1.0) * shipment.quantity
        val tariff = gross * (dest?.tariffRate ?: 0.0)
        val net = gross - tariff
        val lost = state.rng.nextDouble() < shipment.risk
        val permitted = dest != null && !ProcurementPolicy.hostile(ownerFaction(state, route.organizationId), dest.factionId)
        val canSell = !lost && permitted && market != null && net.isFinite() && net >= 0.0 &&
            market.cash >= gross && (market.demand[route.commodity] ?: 0.0) >= shipment.quantity
        if (!canSell && !lost) {
            return state to route.copy(daysUntilDelivery = 1, statusDe = "Fracht wartet am Zielhafen auf Abnahme")
        }
        var result = post(state, route.organizationId, AccountingEngine.ACC_EXP_FLEET, AccountingEngine.ACC_INVENTORY,
            shipment.cost, if (lost) "Verlorene Fracht · ${route.nameDe}" else "Wareneinsatz · ${route.nameDe}")
        if (canSell && market != null && dest != null) {
            result = post(result, route.organizationId, AccountingEngine.ACC_CASH, AccountingEngine.ACC_REV_TRADE, net, "Frachtverkauf · ${route.nameDe}")
            val updated = market.copy(
                cash = market.cash - net,
                inventory = market.inventory + (route.commodity to (market.inventory[route.commodity] ?: 0.0) + shipment.quantity),
                demand = market.demand + (route.commodity to (market.demand[route.commodity] ?: 0.0) - shipment.quantity)
            )
            result = result.copy(regionalMarkets = result.regionalMarkets + (dest.id to updated))
        }
        return result to route.copy(shipment = null, daysUntilDelivery = route.cycleDays,
            cumulativeProfit = route.cumulativeProfit + (if (canSell) net else 0.0) - shipment.cost,
            statusDe = if (lost) "Frachtverlust · Rückfahrt" else "Geliefert · Rückfahrt")
    }

    private fun seedMarket(planet: Planet) = RegionalMarket(
        cash = planet.tradeVolumeDaily * 20,
        inventory = CommodityType.entries.associateWith { if (it in planet.primaryResources) 15_000.0 else 250.0 },
        demand = CommodityType.entries.associateWith { 400 + planet.industryLevel * 900 }
    )

    private fun ownerFaction(state: SimulationState, id: String): FactionId =
        state.career?.companies?.firstOrNull { it.id == id }?.charter?.faction
            ?: if (id == "gar") FactionId.GAR else state.commandFaction

    internal fun routeDistance(state: SimulationState, from: String, to: String): Pair<Int, Double>? {
        data class Edge(val id: String, val distance: Int, val risk: Double)
        val queue = java.util.PriorityQueue(compareBy<Edge> { it.distance }.thenBy { it.id })
        val visited = mutableSetOf<String>()
        val links = state.hyperlanes.filter { it.distanceDays > 0 }
        queue.add(Edge(from, 0, 0.0))
        while (queue.isNotEmpty()) {
            val current = queue.remove()
            if (!visited.add(current.id)) continue
            if (current.id == to) return current.distance to current.risk
            for (lane in links) {
                val next = when (current.id) {
                    lane.fromPlanetId -> lane.toPlanetId
                    lane.toPlanetId -> lane.fromPlanetId
                    else -> continue
                }
                if (next !in visited) queue.add(Edge(next, current.distance + lane.distanceDays,
                    1 - (1 - current.risk) * (1 - lane.dangerLevel.coerceIn(0.0, 1.0))))
            }
        }
        return null
    }

    private fun post(state: SimulationState, owner: String, debit: String, credit: String, amount: Double, description: String): SimulationState {
        val account = requireNotNull(state.organizationAccount(owner))
        val (id, counter) = state.nextId("je")
        val entry = JournalEntry(id, state.date.totalDaysElapsed, state.date.formatGerman(), description, "Handel",
            listOf(JournalLine(debit, debit = amount), JournalLine(credit, credit = amount)))
        return state.copy(nextIdCounter = counter).withOrganizationAccount(owner, AccountingEngine.postJournalEntry(account, entry))
    }
}

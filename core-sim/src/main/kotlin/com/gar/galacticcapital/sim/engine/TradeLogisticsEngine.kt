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

        val (trId, nextC) = state.nextId("tr")
        val route = TradeRoute(
            id = trId,
            nameDe = "${origin.name} → ${dest.name} (${commodity.labelDe})",
            originPlanetId = originPlanetId,
            destinationPlanetId = destinationPlanetId,
            commodity = commodity,
            volumePerTrip = volumePerTrip,
            escortFleetId = escortFleetId,
            cycleDays = 5,
            daysUntilDelivery = 5,
            isActive = true
        )
        return state.copy(nextIdCounter = nextC, tradeRoutes = state.tradeRoutes + route)
    }

    fun buildWarehouse(state: SimulationState, planetId: String, capacityTons: Double = 30_000.0): SimulationState {
        val planet = state.planets[planetId] ?: return state
        val cost = 2_400_000.0
        if (state.gar.treasuryCash < cost) return state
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
        if (p.factionId != FactionId.REPUBLIC && p.factionId != FactionId.GAR && state.gameMode != GameMode.SANDBOX) return state
        return state.copy(planets = state.planets + (planetId to p.copy(tariffRate = tariffRate.coerceIn(0.0, 0.25))))
    }

    fun tickDailyTrade(state: SimulationState): SimulationState {
        var s = state
        var totalTradeProfit = 0.0
        val updatedRoutes = mutableListOf<TradeRoute>()

        for (route in s.tradeRoutes) {
            if (!route.isActive) {
                updatedRoutes += route
                continue
            }
            val nextDays = route.daysUntilDelivery - 1
            if (nextDays <= 0) {
                val origin = s.planets[route.originPlanetId]
                val dest = s.planets[route.destinationPlanetId]
                val spot = s.commodities[route.commodity]?.galacticSpotPrice ?: route.commodity.basePrice
                val buyMult = origin?.localPriceMultipliers?.get(route.commodity) ?: 0.90
                val sellMult = dest?.localPriceMultipliers?.get(route.commodity) ?: 1.12
                val treatyBonus = s.treaties.filter { it.isActive }.sumOf { it.tradeBonusPercent } / 100.0

                // Check convoy ambush risk if no escort
                val isEscorted = route.escortFleetId != null && (s.fleets[route.escortFleetId]?.shipIds?.isNotEmpty() == true)
                val raidChance = if (isEscorted) 0.01 else 0.06
                val raided = s.rng.nextDouble() < raidChance

                val grossSpread = (sellMult - buyMult).coerceAtLeast(0.06) + treatyBonus
                val tariff = dest?.tariffRate ?: 0.03
                val netMargin = (grossSpread - tariff * 0.5).coerceAtLeast(0.02)
                val tripProfit = if (raided) -(spot * route.volumePerTrip * 0.12) else spot * route.volumePerTrip * netMargin

                totalTradeProfit += tripProfit
                updatedRoutes += route.copy(
                    daysUntilDelivery = route.cycleDays,
                    cumulativeProfit = route.cumulativeProfit + tripProfit
                )
            } else {
                updatedRoutes += route.copy(daysUntilDelivery = nextDays)
            }
        }
        s = s.copy(tradeRoutes = updatedRoutes)

        if (totalTradeProfit > 0.0) {
            s = AccountingEngine.postSimple(
                s,
                debitAccount = AccountingEngine.ACC_CASH,
                creditAccount = AccountingEngine.ACC_REV_TRADE,
                amount = totalTradeProfit,
                descriptionDe = "Nettoerlöse aus aktiven GAR-Handelsrouten",
                categoryDe = "Handel"
            )
        } else if (totalTradeProfit < 0.0 && s.gar.treasuryCash >= -totalTradeProfit) {
            s = AccountingEngine.postSimple(
                s,
                debitAccount = AccountingEngine.ACC_EXP_FLEET,
                creditAccount = AccountingEngine.ACC_CASH,
                amount = -totalTradeProfit,
                descriptionDe = "Konvoiverlust durch Piraten-/CIS-Überfall",
                categoryDe = "Betrieb"
            )
        }

        // Warehouse daily upkeep
        val whUpkeep = s.warehouses.sumOf { it.dailyUpkeep }
        if (whUpkeep > 0.0 && s.gar.treasuryCash >= whUpkeep) {
            s = AccountingEngine.postSimple(
                s,
                debitAccount = AccountingEngine.ACC_EXP_FLEET,
                creditAccount = AccountingEngine.ACC_CASH,
                amount = whUpkeep,
                descriptionDe = "Lagerhaus-Betriebskosten",
                categoryDe = "Betrieb"
            )
        }

        return s
    }
}

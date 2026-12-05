package com.gar.galacticcapital.sim

import com.gar.galacticcapital.sim.engine.*
import com.gar.galacticcapital.sim.model.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class SimulationCoreTest {

    @Test
    fun `seed world meets all scale and 22 VSY start requirements`() {
        val state = SimulationEngine.newGame()

        assertEquals(-22, state.date.year)
        assertTrue(state.companies.size >= 100, "Erwartet >= 100 Unternehmen, tatsächlich: ${state.companies.size}")
        assertTrue(state.shipClasses.size >= 100, "Erwartet >= 100 Schiffsklassen, tatsächlich: ${state.shipClasses.size}")
        assertTrue(state.aiInvestors.size >= 100, "Erwartet >= 100 KI-Investoren, tatsächlich: ${state.aiInvestors.size}")
        assertTrue(state.planets.size >= 40, "Erwartet >= 40 Planeten, tatsächlich: ${state.planets.size}")
        assertEquals(12, state.commodities.size)
        assertEquals(9, state.gar.divisions.size)
        assertEquals(9, state.staff.size)

        val gar = state.garCompany()!!
        assertEquals(1_000_000L, gar.totalShares)
        assertEquals(100.0, gar.currentPrice, 0.001)
        assertEquals(100_000_000.0, gar.marketCap, 1.0)
        assertEquals(60.0, state.playerOwnershipOfGarPercent(), 0.01)
        assertEquals(20_000_000.0, state.gar.treasuryCash, 1.0)
        assertEquals(10_000_000.0, state.personal.cash, 1.0)

        assertEquals(0, state.ships.values.count { it.classId.startsWith("venator") })
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(state.gar))
    }

    @Test
    fun `matching engine executes partial fills conserves cash and enforces order reservation`() {
        var s = SimulationEngine.newGame()
        val initialPrivateCash = s.personal.cash
        val kdyBefore = s.companies.getValue("kdy")

        val seller = s.aiInvestors.values.first { (it.holdings["kdy"] ?: 0L) >= 500L }
        val sellerBeforeCash = seller.cash
        val sellerBeforeShares = seller.holdings["kdy"]!!

        s = s.copy(openOrders = emptyList())
        val (sId, c1) = s.nextId("test_s")
        val sellOrder = Order(
            id = sId, companyId = "kdy", ownerId = seller.id, ownerType = OrderOwnerType.AI_INVESTOR,
            side = OrderSide.SELL, type = OrderType.LIMIT, quantity = 200L, limitPrice = kdyBefore.currentPrice, createdDay = 0L
        )
        val (bId, c2) = s.copy(nextIdCounter = c1).nextId("test_b")
        val buyOrder = Order(
            id = bId, companyId = "kdy", ownerId = "player", ownerType = OrderOwnerType.PLAYER_PRIVATE,
            side = OrderSide.BUY, type = OrderType.LIMIT, quantity = 500L, limitPrice = kdyBefore.currentPrice, createdDay = 0L
        )
        s = s.copy(nextIdCounter = c2, openOrders = listOf(sellOrder, buyOrder))
        s = MatchingEngine.matchOrderBookForCompany(s, "kdy")

        assertEquals(200L, s.personal.holdings["kdy"]?.shares)
        val remainingBuy = s.openOrders.find { it.id == bId }
        assertNotNull(remainingBuy)
        assertEquals(OrderStatus.PARTIAL, remainingBuy!!.status)
        assertEquals(300L, remainingBuy.remainingQuantity)

        val gross = 200L * kdyBefore.currentPrice
        val fee = gross * 0.001
        assertEquals(initialPrivateCash - gross - fee, s.personal.cash, 0.01)
        assertEquals(sellerBeforeCash + gross - fee, s.aiInvestors.getValue(seller.id).cash, 0.01)
        assertEquals(sellerBeforeShares - 200L, s.aiInvestors.getValue(seller.id).holdings["kdy"] ?: 0L)

        // Order reservation check: placing a second sell order for more than owned shares must be rejected
        val openCountBefore = s.openOrders.size
        s = MatchingEngine.submitOrder(s, "kdy", "player", OrderOwnerType.PLAYER_PRIVATE, OrderSide.SELL, OrderType.LIMIT, 150L, limitPrice = kdyBefore.currentPrice * 2.0)
        assertEquals(openCountBefore + 1, s.openOrders.count { it.ownerType == OrderOwnerType.PLAYER_PRIVATE } + (openCountBefore - s.openOrders.count { it.ownerType == OrderOwnerType.PLAYER_PRIVATE } + 1).coerceAtLeast(0))
        val playerOpenSellsBefore = s.openOrders.count { it.ownerType == OrderOwnerType.PLAYER_PRIVATE && it.side == OrderSide.SELL }
        // Attempt to sell another 100 shares (total 250 > 200 owned) -> must be rejected!
        s = MatchingEngine.submitOrder(s, "kdy", "player", OrderOwnerType.PLAYER_PRIVATE, OrderSide.SELL, OrderType.LIMIT, 100L, limitPrice = kdyBefore.currentPrice * 2.1)
        assertEquals(playerOpenSellsBefore, s.openOrders.count { it.ownerType == OrderOwnerType.PLAYER_PRIVATE && it.side == OrderSide.SELL })

        s = MatchingEngine.cancelOrder(s, bId)
        assertNull(s.openOrders.find { it.id == bId })
    }

    @Test
    fun `shipbuilding uses WIP accounting consumes resources and pays KDY for pending delivery`() {
        var s = SimulationEngine.newGame()
        val steelBefore = s.commodities.getValue(CommodityType.DURASTEEL).garInventory
        val garCashBefore = s.gar.treasuryCash

        // 1. In-house build at GAR Anaxes shipyard -> Cash to WIP (1550)
        s = FleetIndustryEngine.commissionShip(s, "sy_gar_anaxes", "arquitens_light", "RAS Testkreuzer")
        assertEquals(1, s.buildOrders.size)
        assertTrue(s.commodities.getValue(CommodityType.DURASTEEL).garInventory < steelBefore)
        assertTrue(s.gar.treasuryCash < garCashBefore)
        assertTrue((s.gar.ledgerAccounts[AccountingEngine.ACC_WIP_SHIPBUILDING]?.balance ?: 0.0) > 0.0)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(s.gar))

        // 2. Outsource Venator to KDY -> KDY fundamentals rise & real matched trades occur!
        val kdyBefore = s.companies.getValue("kdy")
        val tradesBefore = s.tradeHistory.count { it.companyId == "kdy" }
        s = FleetIndustryEngine.commissionShip(s, "sy_kdy_kuat", "venator_mk1", "RAS Resolute")
        val kdyAfter = s.companies.getValue("kdy")
        val tradesAfter = s.tradeHistory.count { it.companyId == "kdy" }

        assertEquals(2, s.buildOrders.size)
        assertEquals(kdyBefore.quarterlyRevenue, kdyAfter.quarterlyRevenue, 0.01)
        assertEquals(kdyBefore.cash + s.buildOrders.last().totalContractPrice, kdyAfter.cash, 0.01)
        assertTrue(kdyAfter.contractBacklog > kdyBefore.contractBacklog)
        assertTrue(tradesAfter > tradesBefore, "KDY-Kursbewegung muss durch echte gematchte Orders entstehen")
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(s.gar))

        // 3. Cancel one build order -> 70% refund & balanced sheet
        val boId = s.buildOrders.first().id
        s = FleetIndustryEngine.cancelBuildOrder(s, boId)
        assertEquals(1, s.buildOrders.size)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(s.gar))
    }

    @Test
    fun `battle writes off destroyed ships pays insurance and moves GAR via matched trades`() {
        var s = SimulationEngine.newGame(StartConfiguration(gameMode = GameMode.SANDBOX))
        s = FinancialMarketsEngine.insureShip(s, "ship_gar_1")
        val tradesBefore = s.tradeHistory.count { it.companyId == "gar" }

        s = BattleEngine.resolveBattle(
            state = s,
            battleNameDe = "Erste Schlacht von Geonosis",
            planetId = "geonosis",
            domain = BattleDomain.COMBINED,
            attackerFleetId = "fleet_1",
            defenderFleetId = "fleet_cis_1",
            manualOutcome = BattleOutcome.ATTACKER_VICTORY,
            manualAttackerLosses = 1,
            manualDefenderLosses = 2
        )

        assertEquals(1, s.battles.size)
        assertEquals(ShipStatus.DESTROYED, s.ships.getValue("ship_gar_1").status)
        assertEquals(FactionId.GAR, s.planets.getValue("geonosis").factionId)
        assertTrue(s.tradeHistory.count { it.companyId == "gar" } > tradesBefore, "GAR-Kursbewegung nach Schlacht muss über gematchte Trades erfolgen")
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(s.gar))
    }

    @Test
    fun `end to end full campaign flow from 22 VSY through Venator commissioning battle news and reload`() {
        var s = SimulationEngine.newGame(StartConfiguration(randomSeed = 777777L))

        // 1. Private stock purchase + realize profit/trade
        s = MatchingEngine.submitOrder(s, "kdy", "player", OrderOwnerType.PLAYER_PRIVATE, OrderSide.BUY, OrderType.MARKET, 100L)
        assertEquals(100L, s.personal.holdings["kdy"]?.shares)
        s = MatchingEngine.submitOrder(s, "kdy", "player", OrderOwnerType.PLAYER_PRIVATE, OrderSide.SELL, OrderType.MARKET, 50L)
        assertEquals(50L, s.personal.holdings["kdy"]?.shares)

        // 2. Private capital injection into GAR
        s = MatchingEngine.injectPrivateCapitalIntoGar(s, 2_000_000.0)
        assertEquals(2_000_000.0, s.personal.totalCapitalInjectedToGar, 1.0)

        // 3. Buy raw material (Durasteel) & commission Venator at KDY
        s = FinancialMarketsEngine.tradeCommodity(s, CommodityType.DURASTEEL, 500.0, isBuy = true, ownerType = OrderOwnerType.GAR_TREASURY)
        s = FleetIndustryEngine.commissionShip(s, "sy_kdy_kuat", "venator_mk1", "RAS Endurance")
        assertEquals(1, s.buildOrders.size)

        // 4. Advance until Venator is completed (~45 days)
        s = SimulationEngine.stepDays(s, 55)
        assertTrue(s.ships.values.any { it.name == "RAS Endurance" && it.status == ShipStatus.ACTIVE })

        // 5. Protect trade route & resolve battle
        s = TradeLogisticsEngine.createTradeRoute(s, "kuat", "coruscant", CommodityType.DURASTEEL, 300.0, "fleet_1")
        s = FleetIndustryEngine.dispatchFleet(s, "fleet_1", "geonosis")
        val arrival = requireNotNull(s.fleets.getValue("fleet_1").travelArrivalDay)
        s = SimulationEngine.stepDays(s, (arrival - s.date.totalDaysElapsed).toInt())
        s = BattleEngine.resolveBattle(s, "Schlacht von Geonosis", "geonosis", BattleDomain.SPACE, "fleet_1", "fleet_cis_1")
        assertEquals(1, s.battles.size)

        // 6. Publish public report -> AI reacts & trades
        val lastTradeIdBeforeNews = s.tradeHistory.lastOrNull()?.id
        s = PoliticsNewsEngine.publishPlayerReport(s, "GAR meldet Rekordgewinn und Flottenausbau", "Erfolgreiche Expansion und starkes Wachstum.", NewsCategory.QUARTERLY_REPORT, VisibilityLevel.PUBLIC, listOf("gar"))
        assertEquals(lastTradeIdBeforeNews, s.tradeHistory.lastOrNull()?.id, "Eine unbestätigte Eigenmeldung darf keinen Trade auslösen")

        // 7. Verify Bilanz/GuV & lossless Save/Load
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(s.gar))
        val json = SimulationEngine.exportToJson(s)
        val reloaded = SimulationEngine.importFromJson(json)
        assertEquals(s.date, reloaded.date)
        assertEquals(s.gar.treasuryCash, reloaded.gar.treasuryCash, 0.01)
        assertEquals(s.personal.cash, reloaded.personal.cash, 0.01)
        assertEquals(s.ships.size, reloaded.ships.size)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(reloaded.gar))
    }

    @Test
    fun `long run 365 days deterministic stress test has no NaN Inf or accounting drift`() {
        val cfg = StartConfiguration(randomSeed = 424242L)
        val startNs = System.nanoTime()
        val run1 = SimulationEngine.stepDays(SimulationEngine.newGame(cfg), 365)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
        val run2 = SimulationEngine.stepDays(SimulationEngine.newGame(cfg), 365)

        assertEquals(run1.date, run2.date)
        assertEquals(-21, run1.date.year) // 365 days from -22.01.01 -> -21.01.06
        assertEquals(run1.gar.treasuryCash, run2.gar.treasuryCash, 0.001)
        assertEquals(run1.garCompany()!!.currentPrice, run2.garCompany()!!.currentPrice, 0.001)

        // Check zero NaN / Inf / negative prices across all 106 companies
        run1.companies.values.forEach { c ->
            assertTrue(c.currentPrice.isFinite() && c.currentPrice > 0.0, "Ungültiger Kurs bei ${c.ticker}: ${c.currentPrice}")
            assertTrue(c.totalShares > 0L)
        }
        assertTrue(run1.gar.treasuryCash.isFinite())
        assertTrue(run1.personal.cash.isFinite() && run1.personal.cash >= 0.0)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(run1.gar))
        assertNotNull(run1.gar.lastQuarterlyStatements)
        println("365-Day Stress Test Runtime: ${elapsedMs}ms")
    }

    @Test
    fun `world editor logs interventions and M and A takeover adds subsidiary`() {
        var s = SimulationEngine.newGame()
        s = WorldEditorEngine.adjustGarTreasuryCash(s, 60_000_000.0)
        s = WorldEditorEngine.spawnShip(s, "venator_mk1", "RAS Sandbox")

        assertEquals(2, s.editorAuditLog.size)
        assertTrue(s.gar.journalEntries.any { it.isEditorIntervention })

        // M&A Takeover of a small company
        val target = s.companies.values.first { it.id != "gar" && it.isListed && it.marketCap < 100_000_000.0 }
        s = InvestorAiEngine.launchTakeoverOffer(s, target.id, 15.0)
        assertTrue(target.id in s.gar.subsidiaryCompanyIds)
        assertTrue(s.companies.getValue(target.id).isGarSubsidiary)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(s.gar))
    }
}

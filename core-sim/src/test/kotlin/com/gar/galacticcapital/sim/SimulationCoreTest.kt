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

        // No finished Venators by default at 22 VSY
        assertEquals(0, state.ships.values.count { it.classId.startsWith("venator") })
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(state.gar))
    }

    @Test
    fun `matching engine executes partial fills and conserves cash and shares`() {
        var s = SimulationEngine.newGame()
        val initialPrivateCash = s.personal.cash
        val kdyBefore = s.companies.getValue("kdy")

        // Place a limit sell by an AI investor and a larger limit buy by the player -> partial fill
        val seller = s.aiInvestors.values.first { (it.holdings["kdy"] ?: 0L) >= 500L }
        val sellerBeforeCash = seller.cash
        val sellerBeforeShares = seller.holdings["kdy"]!!

        // Clear any existing orders for clean partial-fill verification
        s = s.copy(openOrders = emptyList())
        val (sId, c1) = s.nextId("test_s")
        val sellOrder = Order(
            id = sId,
            companyId = "kdy",
            ownerId = seller.id,
            ownerType = OrderOwnerType.AI_INVESTOR,
            side = OrderSide.SELL,
            type = OrderType.LIMIT,
            quantity = 200L,
            limitPrice = kdyBefore.currentPrice,
            createdDay = 0L
        )
        val (bId, c2) = s.copy(nextIdCounter = c1).nextId("test_b")
        val buyOrder = Order(
            id = bId,
            companyId = "kdy",
            ownerId = "player",
            ownerType = OrderOwnerType.PLAYER_PRIVATE,
            side = OrderSide.BUY,
            type = OrderType.LIMIT,
            quantity = 500L,
            limitPrice = kdyBefore.currentPrice,
            createdDay = 0L
        )
        s = s.copy(nextIdCounter = c2, openOrders = listOf(sellOrder, buyOrder))
        s = MatchingEngine.matchOrderBookForCompany(s, "kdy")

        // Player should have 200 KDY shares filled and 300 remaining open
        assertEquals(200L, s.personal.holdings["kdy"]?.shares)
        val remainingBuy = s.openOrders.find { it.id == bId }
        assertNotNull(remainingBuy)
        assertEquals(OrderStatus.PARTIAL, remainingBuy!!.status)
        assertEquals(300L, remainingBuy.remainingQuantity)

        // Strict cash conservation (minus 0.1% fee on each side)
        val gross = 200L * kdyBefore.currentPrice
        val fee = gross * 0.001
        assertEquals(initialPrivateCash - gross - fee, s.personal.cash, 0.01)
        assertEquals(sellerBeforeCash + gross - fee, s.aiInvestors.getValue(seller.id).cash, 0.01)
        assertEquals(sellerBeforeShares - 200L, s.aiInvestors.getValue(seller.id).holdings["kdy"] ?: 0L)

        // Cancel remaining partial order
        s = MatchingEngine.cancelOrder(s, bId)
        assertNull(s.openOrders.find { it.id == bId })
    }

    @Test
    fun `shipbuilding consumes GAR resources in-house and boosts KDY when outsourced`() {
        var s = SimulationEngine.newGame()
        val steelBefore = s.commodities.getValue(CommodityType.DURASTEEL).garInventory
        val garCashBefore = s.gar.treasuryCash

        // 1. In-house build at GAR Anaxes shipyard
        s = FleetIndustryEngine.commissionShip(s, "sy_gar_anaxes", "arquitens_light", "RAS Testkreuzer")
        assertEquals(1, s.buildOrders.size)
        assertTrue(s.commodities.getValue(CommodityType.DURASTEEL).garInventory < steelBefore)
        assertTrue(s.gar.treasuryCash < garCashBefore)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(s.gar))

        // 2. Outsource Venator construction to Kuat Drive Yards -> KDY revenue & price rise!
        val kdyBefore = s.companies.getValue("kdy")
        s = FleetIndustryEngine.commissionShip(s, "sy_kdy_kuat", "venator_mk1", "RAS Resolute")
        val kdyAfter = s.companies.getValue("kdy")
        assertEquals(2, s.buildOrders.size)
        assertTrue(kdyAfter.quarterlyRevenue > kdyBefore.quarterlyRevenue)
        assertTrue(kdyAfter.contractBacklog > kdyBefore.contractBacklog)
        assertTrue(kdyAfter.currentPrice > kdyBefore.currentPrice)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(s.gar))
    }

    @Test
    fun `battle impacts ship inventory insurance claims and GAR market value`() {
        var s = SimulationEngine.newGame()
        // Insure first ship
        s = FinancialMarketsEngine.insureShip(s, "ship_gar_1")
        val garPriceBefore = s.garCompany()!!.currentPrice

        // Resolve victorious battle for GAR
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
        assertTrue(s.garCompany()!!.currentPrice > garPriceBefore)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(s.gar))
    }

    @Test
    fun `simulation is deterministic over 90 days and preserves accounting invariant`() {
        val cfg = StartConfiguration(randomSeed = 424242L)
        val run1 = SimulationEngine.stepDays(SimulationEngine.newGame(cfg), 90)
        val run2 = SimulationEngine.stepDays(SimulationEngine.newGame(cfg), 90)

        assertEquals(run1.date, run2.date)
        assertEquals(run1.gar.treasuryCash, run2.gar.treasuryCash, 0.001)
        assertEquals(run1.garCompany()!!.currentPrice, run2.garCompany()!!.currentPrice, 0.001)
        assertEquals(run1.companies.getValue("kdy").currentPrice, run2.companies.getValue("kdy").currentPrice, 0.001)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(run1.gar))
        assertNotNull(run1.gar.lastQuarterlyStatements)
    }

    @Test
    fun `world editor logs interventions and separates them in accounting`() {
        var s = SimulationEngine.newGame()
        s = WorldEditorEngine.adjustGarTreasuryCash(s, 5_000_000.0)
        s = WorldEditorEngine.spawnShip(s, "venator_mk1", "RAS Sandbox")

        assertEquals(2, s.editorAuditLog.size)
        assertTrue(s.gar.journalEntries.any { it.isEditorIntervention })
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(s.gar))
    }

    @Test
    fun `json save export and import roundtrip is lossless`() {
        val original = SimulationEngine.stepDays(SimulationEngine.newGame(), 15)
        val json = SimulationEngine.exportToJson(original)
        val restored = SimulationEngine.importFromJson(json)

        assertEquals(original.date, restored.date)
        assertEquals(original.companies.size, restored.companies.size)
        assertEquals(original.gar.treasuryCash, restored.gar.treasuryCash, 0.001)
        assertEquals(original.personal.cash, restored.personal.cash, 0.001)
        assertEquals(original.ships.size, restored.ships.size)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(restored.gar))
    }
}

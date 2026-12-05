package com.gar.galacticcapital.sim

import com.gar.galacticcapital.sim.engine.*
import com.gar.galacticcapital.sim.model.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class V12RegressionTest {
    private fun shares(state: SimulationState, id: String): Long =
        (state.personal.holdings[id]?.shares ?: 0L) + (state.gar.treasuryHoldings[id]?.shares ?: 0L) +
            (state.marketMaker.holdings[id] ?: 0L) + (state.retailAccount.holdings[id] ?: 0L) +
            state.aiInvestors.values.sumOf { it.holdings[id] ?: 0L }

    private fun exchangeCash(state: SimulationState): Double =
        state.personal.cash + state.gar.treasuryCash + state.marketMaker.cash + state.retailAccount.cash +
            state.brokerageFees + state.aiInvestors.values.sumOf { it.cash }

    @Test
    fun `old calendar infers its origin and new scenario advances without mutating snapshot RNG`() {
        val legacy = SimulationEngine.json.decodeFromString<GalacticDate>(
            """{"year":-19,"month":2,"day":12,"totalDaysElapsed":41}"""
        )
        assertEquals(GalacticDate(-19, 2, 13, 42), legacy.advanceDays())
        val start = SimulationEngine.newGame(StartConfiguration(startYear = -14))
        assertEquals(-14L * 360, start.date.originDay)
        val seed = start.rng.state
        val advanced = SimulationEngine.stepDay(start)
        assertEquals(seed, start.rng.state)
        assertEquals(-14, advanced.date.year)
        assertEquals(2, advanced.date.day)
        assertEquals(advanced.date, SimulationEngine.importFromJson(SimulationEngine.exportToJson(advanced)).date)
    }

    @Test
    fun `procurement blocks enemy purchase before booking and recognizes manufacturer or explicit license`() {
        val republic = SimulationEngine.newGame()
        assertSame(republic, FleetIndustryEngine.commissionShip(republic, "sy_free_dac", "providence_carrier", "Fremdklasse"))
        assertSame(republic, FleetIndustryEngine.commissionShip(republic, "sy_cec_corellia", "venator_mk1", "Falsche Werft"))
        val listing = ShipAuctionListing("offer", "providence_carrier", "Fremdklasse", "Auktion", 0.9, 900_000.0, 5)
        val auction = republic.copy(shipAuctions = listOf(listing))
        assertSame(auction, FleetIndustryEngine.buyAuctionShip(auction, listing.id))
        val legacyShip = republic.ships.getValue("ship_cis_1").copy(
            ownerOrganizationId = "gar", ownerFaction = FactionId.GAR, isPlayerControlled = true,
            status = ShipStatus.DAMAGED, hullCondition = 0.7
        )
        val captured = republic.copy(ships = republic.ships + (legacyShip.id to legacyShip))
        val repaired = FleetIndustryEngine.repairShip(captured, legacyShip.id)
        assertEquals(1.0, repaired.ships.getValue(legacyShip.id).hullCondition, 0.001)
        assertSame(repaired, FleetIndustryEngine.commissionShip(repaired, "sy_free_dac", "providence_carrier", "Noch gesperrt"))
        val licensed = republic.copy(shipConstructionLicenses = listOf(
            ShipConstructionLicense("providence_carrier", "gar", "free_dac", "sy_free_dac", 0, 15)
        ))
        val ordered = FleetIndustryEngine.commissionShip(licensed, "sy_free_dac", "providence_carrier", "Lizenzbau")
        assertEquals("providence_carrier", ordered.buildOrders.single().shipClassId)
        assertSame(licensed, FleetIndustryEngine.commissionShip(licensed, "sy_kdy_kuat", "providence_carrier", "Falsche Werft"))
    }

    @Test
    fun `CIS framing preserves GAR ownership and delivers its ship to a local CIS fleet`() {
        val config = CareerDraft(CharacterProfile("Zela", homePlanetId = "mon_cala", faction = FactionId.CIS,
            career = CareerPath.OFFICER), leadership = true)
        val cis = CareerEngine.start(config, false, 100)
        assertTrue(cis.ships.values.none { it.isPlayerControlled && it.ownerOrganizationId == "gar" })
        assertSame(cis, FleetIndustryEngine.commissionShip(cis, "sy_kdy_kuat", "venator_mk1", "Gesperrt"))
        val fleetState = FleetIndustryEngine.createFleet(cis, "Werftgruppe", "Zela", "mon_cala")
        val fleet = fleetState.fleets.values.single { it.name == "Werftgruppe" }
        val ordered = FleetIndustryEngine.commissionShip(fleetState, "sy_free_dac", "providence_carrier", "Echelon")
        assertEquals(fleet.id, ordered.buildOrders.single().destinationFleetId)
        assertEquals(cis.gar.treasuryCash, ordered.gar.treasuryCash, 0.01)
        val delivered = SimulationEngine.stepDays(ordered, 75)
        val ship = delivered.ships.values.single { it.name == "Echelon" }
        assertEquals("cis", ship.ownerOrganizationId)
        assertEquals(fleet.id, ship.fleetId)
        assertEquals("mon_cala", ship.locationPlanetId)
        assertTrue(delivered.ships.getValue("ship_gar_1").ownerOrganizationId == "gar")
    }

    @Test
    fun `CIS battle requires travel and rejects a repeated battle on the same day`() {
        val cis = CareerEngine.start(CareerDraft(CharacterProfile("Zela", homePlanetId = "geonosis", faction = FactionId.CIS,
            career = CareerPath.OFFICER), leadership = true), false, 338)
        fun battle(state: SimulationState) =
            BattleEngine.resolveBattle(state, "Über Coruscant", "coruscant", BattleDomain.SPACE, "fleet_cis_1", "fleet_1")
        assertSame(cis, battle(cis))
        val dispatched = FleetIndustryEngine.dispatchFleet(cis, "fleet_cis_1", "coruscant")
        val fleet = dispatched.fleets.getValue("fleet_cis_1")
        assertEquals("coruscant", fleet.travelDestinationId)
        val arrived = SimulationEngine.stepDays(dispatched, requireNotNull(fleet.travelArrivalDay).toInt())
        val resolved = battle(arrived)
        assertEquals(FactionId.CIS, resolved.battles.single().attacker.factionId)
        assertEquals(FactionId.GAR, resolved.battles.single().defender.factionId)
        assertSame(resolved, battle(resolved))
    }

    @Test
    fun `independent corporation charters cargo from a funded seller and receives a real payment`() {
        val player = CharacterProfile("Sam", homePlanetId = "corellia")
        val firm = Incorporation("Via Corellia", "VCRL", "corellia", SectorType.LOGISTICS, Governance.FOUNDER, 1_000_000,
            listOf(FounderSubscription("player", 10_000, setOf(CompanyRole.CEO))))
        val start = CareerEngine.start(CareerDraft(player, corporation = firm), false, 981)
        val expanded = CareerEngine.incorporate(start, firm.copy(name = "Via Express", ticker = "VEXP"))
        assertEquals(2, expanded.career!!.companies.size)
        val id = expanded.career!!.activeCompanyId!!
        val routed = TradeLogisticsEngine.createTradeRoute(expanded, "corellia", "coruscant", CommodityType.DURASTEEL, 10.0)
        val route = routed.tradeRoutes.single { it.organizationId == id }
        assertTrue(route.chartered)
        val sent = TradeLogisticsEngine.tickDailyTrade(routed.copy(tradeRoutes = listOf(route)))
        val shipment = requireNotNull(sent.tradeRoutes.single().shipment)
        val arrived = TradeLogisticsEngine.tickDailyTrade(sent.copy(tradeRoutes = listOf(sent.tradeRoutes.single()
            .copy(daysUntilDelivery = 1, shipment = shipment.copy(risk = 0.0)))))
        assertNull(arrived.tradeRoutes.single().shipment)
        assertTrue(arrived.organizationAccount(id)!!.treasuryCash > sent.organizationAccount(id)!!.treasuryCash)
        assertTrue(arrived.regionalMarkets.getValue("coruscant").cash < arrived.planets.getValue("coruscant").tradeVolumeDaily * 20)
        assertFalse(arrived.hasMilitaryCommand)
    }

    @Test
    fun `exchange clears against funded counterparties including takeover and corporate actions`() {
        val before = SimulationEngine.newGame()
        before.companies.values.forEach { assertEquals(it.totalShares, shares(before, it.id), it.id) }
        val sold = MatchingEngine.submitOrder(before, "kdy", "player", OrderOwnerType.PLAYER_PRIVATE, OrderSide.BUY, OrderType.MARKET, 40)
        assertEquals(40L, sold.personal.holdings["kdy"]?.shares)
        assertEquals(before.marketMaker.holdings.getValue("kdy") - 40, sold.marketMaker.holdings.getValue("kdy"))
        assertEquals(exchangeCash(before), exchangeCash(sold), 0.001)
        assertTrue(sold.brokerageFees > 0)
        val retail = MatchingEngine.submitOrder(sold, "cec", "retail_pool", OrderOwnerType.RETAIL_POOL, OrderSide.BUY, OrderType.MARKET, 30)
        assertEquals(sold.retailAccount.holdings.getValue("cec") + 30, retail.retailAccount.holdings.getValue("cec"))
        assertEquals(exchangeCash(sold), exchangeCash(retail), 0.001)
        val unfunded = retail.copy(retailAccount = retail.retailAccount.copy(cash = 0.0))
        assertSame(unfunded, MatchingEngine.submitOrder(unfunded, "kdy", "retail_pool", OrderOwnerType.RETAIL_POOL, OrderSide.BUY, OrderType.MARKET, 1))
        val issued = MatchingEngine.executeGarCapitalIncrease(retail, 4_000, 110.0)
        assertEquals(retail.garCompany()!!.totalShares + 4_000, shares(issued, "gar"))
        val retired = MatchingEngine.executeGarShareBuyback(issued, 2_500)
        assertEquals(issued.garCompany()!!.totalShares - 2_500, shares(retired, "gar"))
        val split = MatchingEngine.executeGarStockSplit(retired, 2)
        assertEquals(retired.garCompany()!!.totalShares * 2, shares(split, "gar"))
        val dividend = MatchingEngine.executeGarDividend(split, 0.2)
        assertEquals(exchangeCash(retail), exchangeCash(dividend), 0.01)
        assertTrue(dividend.retailAccount.cash > split.retailAccount.cash)
        val funded = WorldEditorEngine.adjustGarTreasuryCash(dividend, 150_000_000.0)
        val target = funded.companies.values.first { it.id != "gar" && it.isListed && it.marketCap < 100_000_000.0 }
        val acquired = InvestorAiEngine.launchTakeoverOffer(funded, target.id, 15.0)
        assertTrue((acquired.gar.treasuryHoldings[target.id]?.shares ?: 0L) > target.totalShares / 2)
        assertEquals(target.totalShares, shares(acquired, target.id))
        assertEquals(exchangeCash(funded), exchangeCash(acquired), 0.01)
    }

    @Test
    fun `short borrow and financed buy conserve cash and delivered stock on their full round trips`() {
        val before = SimulationEngine.newGame()
        val margin = MatchingEngine.submitOrder(before, "kdy", "player", OrderOwnerType.PLAYER_PRIVATE,
            OrderSide.BUY, OrderType.MARKET, 40, leverage = 2.0)
        val position = margin.marginPositions.single()
        assertTrue(position.backedByExchange)
        assertEquals(40L, position.quantity)
        assertEquals(before.companies.getValue("kdy").totalShares, shares(margin, "kdy") + position.quantity)
        assertEquals(exchangeCash(before), exchangeCash(margin), 0.001)
        val closed = MatchingEngine.closeMarginPosition(margin, position.id)
        assertTrue(closed.marginPositions.isEmpty())
        assertEquals(before.companies.getValue("kdy").totalShares, shares(closed, "kdy"))
        assertEquals(exchangeCash(before), exchangeCash(closed), 0.001)

        val short = MatchingEngine.submitOrder(closed, "cec", "player", OrderOwnerType.PLAYER_PRIVATE,
            OrderSide.SELL, OrderType.MARKET, 30, isShortSell = true)
        val loan = short.shortPositions.single()
        assertTrue(loan.backedByExchange)
        assertEquals(before.companies.getValue("cec").totalShares, shares(short, "cec"))
        assertEquals(exchangeCash(closed), exchangeCash(short) + loan.collateralLocked + loan.quantity * loan.entryPrice, 0.001)
        val covered = MatchingEngine.closeShortPosition(short, loan.id)
        assertTrue(covered.shortPositions.isEmpty())
        assertEquals(before.companies.getValue("cec").totalShares, shares(covered, "cec"))
        assertEquals(exchangeCash(closed), exchangeCash(covered), 0.001)
    }

    @Test
    fun `personal founder funds and industrial assets reconcile through a sale and reload`() {
        val player = CharacterProfile("Ira", career = CareerPath.JEDI, forceSensitive = true, faction = FactionId.REPUBLIC)
        val friends = listOf(
            Contact("co", CharacterProfile("Lena"), RelationshipKind.PARTNER, mutualConsent = true, cashCents = 30_000_000),
            Contact("friend", CharacterProfile("Arin"), RelationshipKind.BEST_FRIEND, cashCents = 20_000_000),
            Contact("lab", CharacterProfile("Sela"), RelationshipKind.BUSINESS, cashCents = 20_000_000)
        )
        val corporation = Incorporation("Iridia Industrie", "IRDI", "coruscant", SectorType.WEAPONS, Governance.SHARED,
            60_000_000, listOf(
                FounderSubscription("player", 5000, setOf(CompanyRole.CEO)),
                FounderSubscription("co", 2500, setOf(CompanyRole.CO_CEO)),
                FounderSubscription("friend", 1500, setOf(CompanyRole.MILITARY)),
                FounderSubscription("lab", 1000, setOf(CompanyRole.RESEARCH))
            ))
        val start = CareerDraft(player, friends, leadership = true, corporation = corporation)
        assertThrows(IllegalArgumentException::class.java) {
            CareerEngine.start(start.copy(corporation = corporation.copy(capitalCents = 600_000_000)), false, 42)
        }
        var state = CareerEngine.start(start, false, 42)
        val firm = state.career!!.activeCompanyId!!
        assertEquals(9_700_000.0, state.personal.cash, 0.01)
        assertEquals(15_000_000L, state.career!!.contacts.first().cashCents)
        assertEquals(600_000.0, state.organizationAccount(firm)!!.treasuryCash, 0.01)
        state = ProductEngine.design(state, ProductDesign("I-20", ProductChassis.WALKER, "Konvoischutz"))
        val blueprint = state.blueprints.values.single()
        assertThrows(IllegalArgumentException::class.java) { ProductEngine.produce(state, blueprint.id, 1) }
        state = ProductEngine.beginResearch(state, blueprint.id)
        state = SimulationEngine.stepDays(state, 20)
        state = ProductEngine.startPrototype(state, blueprint.id)
        state = SimulationEngine.stepDays(state, 10)
        state = ProductEngine.openFactory(state)
        state = ProductEngine.produce(state, blueprint.id, 2)
        state = SimulationEngine.stepDays(state, 12)
        val buyerCash = state.gar.treasuryCash
        val sellerCash = state.organizationAccount(firm)!!.treasuryCash
        val price = blueprint.design.unitCost.toDouble() + 1_000.0
        state = ProductEngine.sell(state, blueprint.id, 2, price, "gar")
        state = SimulationEngine.importFromJson(SimulationEngine.exportToJson(state))
        assertEquals(0, state.blueprints.getValue(blueprint.id).unitsInStock)
        assertEquals(2, state.deliveredProducts["gar"]?.get(blueprint.id))
        assertEquals(buyerCash - 2 * price, state.gar.treasuryCash, 0.01)
        assertEquals(sellerCash + 2 * price, state.organizationAccount(firm)!!.treasuryCash, 0.01)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(state.organizationAccount(firm)!!))
        val assigned = FleetIndustryEngine.deployDeliveredProduct(state, blueprint.id, "fleet_1")
        assertEquals(1, assigned.fleets.getValue("fleet_1").groundProducts[blueprint.id])
        assertEquals(1, assigned.deliveredProducts["gar"]?.get(blueprint.id))
        assertSame(assigned, FleetIndustryEngine.deployDeliveredProduct(assigned, blueprint.id, "fleet_cis_1"))
        assertTrue(state.chronicle.any { it.categoryDe == "Unternehmensführung" && it.detailDe.contains("Lena") })
        val conversed = CareerEngine.converse(assigned, "co", false)
        assertEquals(63, conversed.career!!.contacts.first().trust)
        assertThrows(IllegalArgumentException::class.java) { CareerEngine.converse(conversed, "co", false) }
        state = assigned
        val accountBeforeIpo = state.organizationAccount(firm)!!.treasuryCash
        state = CorporateEquityEngine.list(state, 2_000, 30.0)
        assertEquals(12_000L, state.companies.getValue(firm).totalShares)
        assertEquals(accountBeforeIpo + 60_000.0, state.organizationAccount(firm)!!.treasuryCash, 0.001)
        state = MatchingEngine.submitOrder(state, firm, "player", OrderOwnerType.PLAYER_PRIVATE, OrderSide.BUY, OrderType.MARKET, 10)
        assertEquals(5_010L, state.personal.holdings[firm]?.shares)
        val contactCash = state.career!!.contacts.first().cashCents
        val beforePayout = state.organizationAccount(firm)!!.treasuryCash
        state = CorporateEquityEngine.distribute(state, 25)
        assertEquals(contactCash + 62_500, state.career!!.contacts.first().cashCents)
        assertEquals(beforePayout - 3_000.0, state.organizationAccount(firm)!!.treasuryCash, 0.001)
        state = SimulationEngine.importFromJson(SimulationEngine.exportToJson(state))
        assertEquals(5_010L, state.personal.holdings[firm]?.shares)
    }

    @Test
    fun `trade books goods before departure and books a loss if cargo is destroyed`() {
        val state = SimulationEngine.newGame()
        val initial = state.tradeRoutes.first().copy(daysUntilDelivery = 0)
        val dispatched = TradeLogisticsEngine.tickDailyTrade(state.copy(tradeRoutes = listOf(initial)))
        val route = dispatched.tradeRoutes.single()
        val cargo = requireNotNull(route.shipment)
        assertTrue(dispatched.regionalMarkets.getValue(initial.originPlanetId).inventory.getValue(route.commodity) < 15_000.0)
        assertTrue(dispatched.gar.treasuryCash < state.gar.treasuryCash - cargo.cost)
        val lossScenario = dispatched.copy(tradeRoutes = listOf(route.copy(daysUntilDelivery = 1, shipment = cargo.copy(risk = 1.0))))
        val delivered = TradeLogisticsEngine.tickDailyTrade(lossScenario)
        assertNull(delivered.tradeRoutes.single().shipment)
        assertEquals(-cargo.cost, delivered.tradeRoutes.single().cumulativeProfit, 0.001)
        assertTrue(AccountingEngine.verifyBalanceSheetInvariant(delivered.gar))
    }

    @Test
    fun `legacy credentials never return in exports and independent campaign needs no contacts`() {
        val legacy = """{"schemaVersion":2,"llmConfig":{"enabled":true,"apiKey":"TEST-OLD-SECRET"}}"""
        val migrated = SimulationEngine.importFromJson(legacy)
        assertFalse(SimulationEngine.exportToJson(migrated).contains("TEST-OLD-SECRET"))
        val neutral = CareerEngine.start(CareerDraft(CharacterProfile("Sam", homePlanetId = "corellia")), false, 20)
        assertFalse(neutral.hasMilitaryCommand)
        assertTrue(neutral.career!!.contacts.isEmpty())
        assertTrue(neutral.career!!.companies.isEmpty())
        assertSame(neutral, FleetIndustryEngine.commissionShip(neutral, "sy_kdy_kuat", "venator_mk1", "Gesperrt"))
    }
}

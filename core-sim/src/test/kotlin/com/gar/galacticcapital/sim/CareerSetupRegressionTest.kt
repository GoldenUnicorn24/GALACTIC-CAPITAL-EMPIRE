package com.gar.galacticcapital.sim

import com.gar.galacticcapital.sim.engine.CareerEngine
import com.gar.galacticcapital.sim.model.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*

class CareerSetupRegressionTest {
    private fun charter(vararg founders: FounderSubscription) = Incorporation(
        "Test Corporation", "TST", "coruscant", SectorType.LOGISTICS, Governance.FOUNDER, 1_000_000L, founders.toList()
    )
    private val player = FounderSubscription(CareerEngine.PLAYER_ID, 10_000, setOf(CompanyRole.CEO))

    @Test fun percentagesAndAutomaticRemainder() {
        assertEquals(3000, CareerEngine.parseOwnershipPercent("30"))
        assertEquals(1255, CareerEngine.parseOwnershipPercent("12,55"))
        assertEquals("12,55", CareerEngine.formatOwnershipPercent(1255))
        assertNull(CareerEngine.parseOwnershipPercent("101"))
        assertNull(CareerEngine.parseOwnershipPercent("-1"))
        assertNull(CareerEngine.parseOwnershipPercent("0,001"))
        val balanced = CareerEngine.balanceFounderShares(charter(player, FounderSubscription("a", 3000), FounderSubscription("b", 2000)))
        assertEquals(5000, balanced.founders.first().shares)
        assertNull(CareerEngine.founderAllocationError(balanced))
        val solo = CareerEngine.balanceFounderShares(charter(player.copy(shares = 5000)))
        assertEquals(10_000, solo.founders.single().shares)
        val invalid = CareerEngine.balanceFounderShares(charter(player, FounderSubscription("a", 6000), FounderSubscription("b", 6000)))
        assertNotNull(CareerEngine.founderAllocationError(invalid))
    }

    @Test fun republicAppearsOnlyOnceWithoutChangingLegacyIds() {
        assertTrue(FactionId.REPUBLIC in CareerEngine.selectableAffiliations)
        assertFalse(FactionId.GAR in CareerEngine.selectableAffiliations)
        assertEquals(FactionId.REPUBLIC, CareerEngine.politicalAffiliation(FactionId.GAR))
        assertEquals(FactionId.CIS, CareerEngine.politicalAffiliation(FactionId.CIS))
    }

    @Test fun optionalCorporationDoesNotBlockCareer() {
        val draft = CareerDraft(player = CharacterProfile(name = "Test", startingAge = 25, faction = FactionId.REPUBLIC))
        val state = CareerEngine.start(draft, false, 42L)
        assertTrue(state.career!!.companies.isEmpty())
        assertTrue(state.career!!.introduction.isNotBlank())
    }

    @Test fun startupFundingIsCheckedAndExplicitCustomCapitalIsBooked() {
        val company = charter(player).copy(capitalCents = 10_000_000L)
        val draft = CareerDraft(player = CharacterProfile(name = "Test", startingAge = 25), corporation = company)
        assertEquals(6_000_000L, CareerEngine.startCashCents(draft, false))
        val error = CareerEngine.founderFundingError(company, emptyList(), 60_000.0)
        assertNotNull(error)
        assertTrue(error!!.contains("40.000"))
        assertThrows(IllegalArgumentException::class.java) { CareerEngine.start(draft, false, 42L) }
        val funded = CareerEngine.start(draft.copy(privateStartCashCents = 15_000_000L), false, 42L)
        assertEquals(50_000.0, funded.personal.cash, 0.01)
        val firm = funded.career!!.companies.single()
        assertEquals(100_000.0, funded.organizationAccount(firm.id)!!.treasuryCash, 0.01)
        assertFalse(funded.hasMilitaryCommand)
    }

    @Test fun cofounderFundingIsCheckedSeparately() {
        val contact = Contact("friend", CharacterProfile(name = "Freund"), RelationshipKind.BEST_FRIEND, cashCents = 0L)
        val company = CareerEngine.balanceFounderShares(charter(player, FounderSubscription("friend", 3000)))
        val issue = CareerEngine.founderFundingError(company, listOf(contact), 60_000.0)
        assertNotNull(issue)
        assertTrue(issue!!.contains("Freund"))
        assertNull(CareerEngine.founderFundingError(company, listOf(contact.copy(cashCents = 300_000L)), 60_000.0))
    }
}

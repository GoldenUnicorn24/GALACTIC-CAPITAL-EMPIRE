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
}

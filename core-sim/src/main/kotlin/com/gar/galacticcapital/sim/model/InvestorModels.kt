package com.gar.galacticcapital.sim.model

import kotlinx.serialization.Serializable

@Serializable
enum class InvestorStrategy(val labelDe: String) {
    VALUE("Value-Investor"),
    GROWTH("Wachstumsinvestor"),
    MOMENTUM("Momentum-Trader"),
    ACTIVIST("Aktivistischer Investor"),
    DIVIDEND("Dividendenjäger"),
    SOVEREIGN("Staats-/Systemfonds"),
    DEFENSE_HAWK("Rüstungsspezialist"),
    SHORT_SELLER("Leerverkäufer / Skeptiker")
}

@Serializable
data class AiInvestor(
    val id: String,
    val name: String,
    val originPlanetId: String,
    val factionId: FactionId,
    val strategy: InvestorStrategy,
    val cash: Double,
    val riskAppetite: Double,
    val trustInPlayer: Double,
    val politicalInterestDe: String,
    val goalDe: String,
    val holdings: Map<String, Long> = emptyMap(),
    val recentDecisions: List<String> = emptyList(),
    val isHostile: Boolean = false
)

@Serializable
data class RetailInvestorPool(
    val activeAccountsCount: Long = 2_450_000L,
    val aggregateSentiment: Double = 0.58,
    val dailyCashFlowCapacity: Double = 45_000_000.0
)

@Serializable
data class ShareholderMeeting(
    val id: String,
    val companyId: String,
    val companyName: String,
    val scheduledDay: Long,
    val resolutionTitleDe: String,
    val resolutionType: String,
    val requestedByInvestorName: String,
    val votesForShares: Long = 0L,
    val votesAgainstShares: Long = 0L,
    val playerVoted: Boolean = false,
    val isConcluded: Boolean = false,
    val outcomeDe: String = "Ausstehend"
)

@Serializable
data class InvestorMessage(
    val id: String,
    val investorId: String,
    val investorName: String,
    val dayIndex: Long,
    val dateFormatted: String,
    val subjectDe: String,
    val bodyDe: String,
    val demandType: String = "INFO"
)

@Serializable
data class MarketParticipant(
    val cash: Double,
    val holdings: Map<String, Long> = emptyMap()
)

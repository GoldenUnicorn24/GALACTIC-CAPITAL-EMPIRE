package com.gar.galacticcapital.sim.model

import kotlinx.serialization.Serializable

@Serializable
data class Planet(
    val id: String,
    val name: String,
    val regionDe: String,
    val sectorName: String,
    val mapX: Double, // normalized 0.0..1.0
    val mapY: Double, // normalized 0.0..1.0
    val factionId: FactionId,
    val populationMillions: Double,
    val industryLevel: Double,      // 0.0..10.0
    val infrastructureLevel: Double, // 0.0..10.0
    val tradeVolumeDaily: Double,
    val economicGrowthAnnual: Double,
    val planetaryDefense: Double,
    val primaryResources: List<CommodityType>,
    val hasShipyard: Boolean = false,
    val hasSpaceStation: Boolean = false,
    val hasMilitaryBase: Boolean = false,
    val tariffRate: Double = 0.03,
    val localPriceMultipliers: Map<CommodityType, Double> = emptyMap(),
    val assetVisualKey: String = "planet_ecumenopolis",
    val descriptionDe: String = ""
)

@Serializable
data class Hyperlane(
    val id: String,
    val nameDe: String,
    val fromPlanetId: String,
    val toPlanetId: String,
    val distanceDays: Int,
    val dangerLevel: Double = 0.05 // 0.0..1.0
)

@Serializable
data class TradeRoute(
    val id: String,
    val nameDe: String,
    val originPlanetId: String,
    val destinationPlanetId: String,
    val commodity: CommodityType,
    val volumePerTrip: Double,
    val assignedFreighterIds: List<String> = emptyList(),
    val escortFleetId: String? = null,
    val cycleDays: Int = 6,
    val daysUntilDelivery: Int = 6,
    val isActive: Boolean = true,
    val cumulativeProfit: Double = 0.0,
    val organizationId: String = "gar",
    val chartered: Boolean = false,
    val shipment: ConvoyShipment? = null,
    val statusDe: String = "Bereit zur Beladung"
)

@Serializable
data class ConvoyShipment(val quantity: Double, val cost: Double, val risk: Double)

@Serializable
data class RegionalMarket(
    val cash: Double,
    val inventory: Map<CommodityType, Double>,
    val demand: Map<CommodityType, Double>
)

@Serializable
data class Warehouse(
    val id: String,
    val planetId: String,
    val capacityTons: Double,
    val storedGoods: Map<CommodityType, Double> = emptyMap(),
    val dailyUpkeep: Double
)

@Serializable
data class SupplyContract(
    val id: String,
    val counterpartyCompanyId: String,
    val counterpartyName: String,
    val commodity: CommodityType,
    val unitsPerMonth: Double,
    val fixedPricePerUnit: Double,
    val isGarBuyer: Boolean,
    val remainingMonths: Int
)

@Serializable
data class PoliticalFaction(
    val id: String,
    val nameDe: String,
    val seats: Int,
    val supportForGar: Double, // 0.0..1.0
    val ideologicalFocusDe: String
)

@Serializable
enum class BillStatus(val labelDe: String) {
    DEBATING("In Beratung"),
    PASSED("Verabschiedet"),
    REJECTED("Abgelehnt")
}

@Serializable
data class SenateBill(
    val id: String,
    val titleDe: String,
    val descriptionDe: String,
    val proposerName: String,
    val categoryDe: String,
    val votesFor: Int = 0,
    val votesAgainst: Int = 0,
    val votingDay: Long,
    val status: BillStatus = BillStatus.DEBATING,
    val warCreditAmount: Double = 0.0,
    val taxRateDelta: Double = 0.0,
    val tariffDelta: Double = 0.0,
    val republicStabilityDelta: Double = 0.0
)

@Serializable
data class DiplomaticTreaty(
    val id: String,
    val nameDe: String,
    val partnerFaction: FactionId,
    val typeDe: String,
    val signedDay: Long,
    val tradeBonusPercent: Double = 0.0,
    val isActive: Boolean = true
)

@Serializable
data class PoliticalCrisis(
    val id: String,
    val titleDe: String,
    val descriptionDe: String,
    val severity: Double, // 0.0..1.0
    val startedDay: Long,
    val isResolved: Boolean = false
)

@Serializable
enum class NewsCategory(val labelDe: String) {
    PRESS_RELEASE("Pressemitteilung"),
    ANNUAL_REPORT("Jahresbericht"),
    QUARTERLY_REPORT("Quartalsbericht"),
    BUSINESS_REPORT("Geschäftsbericht"),
    BATTLE_REPORT("Schlachtenbericht"),
    FLEET_REPORT("Flottenbericht"),
    ANALYST_REPORT("Analystenbericht"),
    INTEL_REPORT("Geheimdienstbericht"),
    INVESTOR_NOTICE("Investorenmitteilung"),
    RUMOR("Gerücht"),
    AD_HOC("Ad-hoc-Mitteilung"),
    POLITICAL("Politische Nachricht")
}

@Serializable
enum class VisibilityLevel(val labelDe: String) {
    PUBLIC("Öffentlich"),
    INTERNAL("Intern"),
    CONFIDENTIAL("Vertraulich"),
    TOP_SECRET("Streng Geheim")
}

@Serializable
data class NewsArticle(
    val id: String,
    val dayIndex: Long,
    val dateFormatted: String,
    val titleDe: String,
    val bodyDe: String,
    val category: NewsCategory,
    val visibility: VisibilityLevel = VisibilityLevel.PUBLIC,
    val authorName: String,
    val isPlayerAuthored: Boolean = false,
    val affectedCompanyIds: List<String> = emptyList(),
    val sentimentImpact: Double = 0.0, // -1.0 .. +1.0
    val credibilityScore: Double = 0.85, // 0.0 .. 1.0
    val aiEvaluationDe: String = ""
)

@Serializable
enum class StaffRole(val titleDe: String, val defaultName: String, val assetVisualKey: String) {
    CFO("Finanzvorstand (CFO)", "Direktor Armand Isard-Vane", "staff_cfo"),
    FLEET_ADMIRAL("Flottenadmiral", "Admiral Wullf Yularen", "staff_admiral"),
    ECONOMIC_ADVISOR("Wirtschaftsberater", "Dr. Rennar Vance", "staff_econ"),
    INTEL_CHIEF("Geheimdienstchef", "Direktorin Mara Corvus", "staff_intel"),
    CHIEF_ANALYST("Chefanalyst", "Sora Tano-Krell", "staff_analyst"),
    LOGISTICS_DIRECTOR("Logistikdirektor", "General Brenn Halcyon", "staff_logistics"),
    RESEARCH_DIRECTOR("Forschungsdirektor", "Prof. Galen Kren", "staff_research"),
    IR_DIRECTOR("Investor-Relations-Direktor", "Lady Valen Celchu", "staff_ir"),
    POLITICAL_ADVISOR("Politischer Berater", "Senatorin Lyra Antilles", "staff_politics")
}

@Serializable
data class StaffAdvisor(
    val role: StaffRole,
    val name: String,
    val loyalty: Double = 0.88,
    val competence: Double = 0.90,
    val delegatedAuthorityEnabled: Boolean = false,
    val delegationBudgetLimit: Double = 1_000_000.0,
    val lastBriefingDe: String = "",
    val lastBriefingDay: Long = 0L
)

@Serializable
data class StaffRecommendation(
    val id: String,
    val role: StaffRole,
    val headlineDe: String,
    val analysisDe: String,
    val proposedActionLabelDe: String,
    val actionType: String,
    val actionPayload: Map<String, String> = emptyMap(),
    val createdDay: Long,
    val isExecuted: Boolean = false
)

@Serializable
data class ResearchProject(
    val id: String,
    val nameDe: String,
    val domainDe: String,
    val costCredits: Double,
    val daysTotal: Int,
    val daysProgress: Int = 0,
    val isStarted: Boolean = false,
    val isCompleted: Boolean = false,
    val unlocksShipClassId: String? = null,
    val efficiencyBonus: Double = 0.05
)

@Serializable
data class ChronicleEvent(
    val id: String,
    val dayIndex: Long,
    val dateFormatted: String,
    val categoryDe: String,
    val headlineDe: String,
    val detailDe: String
)

@Serializable
data class EditorAuditEntry(
    val id: String,
    val dayIndex: Long,
    val dateFormatted: String,
    val targetDe: String,
    val changeSummaryDe: String
)

package com.gar.galacticcapital.sim.model

import kotlinx.serialization.Serializable

@Serializable
data class StockHolding(
    val companyId: String,
    val shares: Long,
    val averageCostBasis: Double
)

@Serializable
data class PersonalAccount(
    val commanderName: String = "Oberbefehlshaber",
    val cash: Double = 10_000_000.0,
    val holdings: Map<String, StockHolding> = emptyMap(),
    val realizedPnl: Double = 0.0,
    val totalDividendsReceived: Double = 0.0,
    val totalCapitalInjectedToGar: Double = 0.0,
    val privateLoansOutstanding: Double = 0.0,
    val bondPositions: List<BondPosition> = emptyList(),
    val optionPositions: List<OptionPosition> = emptyList(),
    val futurePositions: List<FuturePosition> = emptyList(),
    val etfHoldings: Map<String, Long> = emptyMap(),
    val currencyBalances: Map<String, Double> = emptyMap(),
    val privateEquityStakes: List<PrivateEquityDeal> = emptyList(),
    val realEstateIds: List<String> = emptyList(),
    val watchlistCompanyIds: List<String> = listOf("gar", "kdy", "rothana", "cec", "igbc", "tf")
)

@Serializable
enum class BondType(val labelDe: String) {
    GOVERNMENT("Staatsanleihe"),
    CORPORATE("Unternehmensanleihe")
}

@Serializable
data class Bond(
    val id: String,
    val nameDe: String,
    val issuerId: String,
    val issuerName: String,
    val type: BondType,
    val faceValue: Double = 1_000.0,
    val couponRateAnnual: Double,
    val marketPrice: Double = 1_000.0,
    val maturityDay: Long,
    val rating: String = "AA",
    val isDefaulted: Boolean = false
)

@Serializable
data class BondPosition(
    val bondId: String,
    val quantity: Long,
    val averagePrice: Double,
    val acquiredDay: Long
)

@Serializable
enum class CommodityType(
    val labelDe: String,
    val unitDe: String,
    val basePrice: Double,
    val categoryDe: String
) {
    DURASTEEL("Durastahl", "t", 420.0, "Industrie"),
    TIBANNA_GAS("Tibanna-Gas", "m³", 860.0, "Energie"),
    BACTA("Bacta", "L", 1_450.0, "Medizin"),
    HYPERFUEL("Hyperraumtreibstoff", "m³", 690.0, "Energie"),
    FOOD("Lebensmittel", "t", 180.0, "Versorgung"),
    MEDICAL_SUPPLIES("Medizinische Güter", "Kisten", 540.0, "Medizin"),
    ELECTRONICS("Elektronik", "Einheiten", 1_120.0, "Hightech"),
    RARE_METALS("Seltene Metalle", "t", 2_350.0, "Industrie"),
    REACTOR_COMPONENTS("Reaktorkomponenten", "Module", 4_800.0, "Schiffbau"),
    DROIDS("Droiden", "Einheiten", 1_680.0, "Robotik"),
    SPARE_PARTS("Ersatzteile", "t", 610.0, "Logistik"),
    CIVILIAN_GOODS("Zivile Konsumgüter", "t", 290.0, "Konsum")
}

@Serializable
data class CommodityMarket(
    val type: CommodityType,
    val galacticSpotPrice: Double,
    val previousPrice: Double,
    val globalSupply: Double,
    val globalDemand: Double,
    val garInventory: Double = 0.0,
    val privateInventory: Double = 0.0,
    val priceHistory: List<Double> = emptyList()
) {
    val changePercent: Double
        get() = if (previousPrice > 0.0) ((galacticSpotPrice - previousPrice) / previousPrice) * 100.0 else 0.0
}

@Serializable
enum class OptionKind(val labelDe: String) {
    CALL("Call (Kaufoption)"),
    PUT("Put (Verkaufsoption)")
}

@Serializable
data class OptionPosition(
    val id: String,
    val companyId: String,
    val kind: OptionKind,
    val strikePrice: Double,
    val expiryDay: Long,
    val contracts: Long,
    val premiumPaidPerShare: Double,
    val ownerType: OrderOwnerType,
    val isExercised: Boolean = false
)

@Serializable
data class FuturePosition(
    val id: String,
    val commodity: CommodityType,
    val side: OrderSide,
    val units: Double,
    val entryPrice: Double,
    val expiryDay: Long,
    val marginLocked: Double,
    val ownerType: OrderOwnerType
)

@Serializable
data class EtfFund(
    val id: String,
    val ticker: String,
    val nameDe: String,
    val sector: SectorType?,
    val constituentCompanyIds: List<String>,
    val navPrice: Double,
    val previousNavPrice: Double,
    val expenseRatioAnnual: Double = 0.0025
) {
    val changePercent: Double
        get() = if (previousNavPrice > 0.0) ((navPrice - previousNavPrice) / previousNavPrice) * 100.0 else 0.0
}

@Serializable
data class CurrencyPair(
    val code: String,
    val nameDe: String,
    val factionId: FactionId,
    val rateToRepublicCredit: Double,
    val previousRate: Double,
    val stability: Double = 0.85,
    val history: List<Double> = emptyList()
) {
    val changePercent: Double
        get() = if (previousRate > 0.0) ((rateToRepublicCredit - previousRate) / previousRate) * 100.0 else 0.0
}

@Serializable
data class PrivateEquityDeal(
    val id: String,
    val targetName: String,
    val sector: SectorType,
    val planetId: String,
    val investedCapital: Double,
    val ownershipPercent: Double,
    val currentValuation: Double,
    val annualCashYield: Double,
    val acquiredDay: Long,
    val ownerType: OrderOwnerType
)

@Serializable
enum class RealEstateKind(val labelDe: String) {
    HEADQUARTERS("Konzernzentrale"),
    TRADE_TOWER("Handelsturm"),
    ORBITAL_STATION("Raumstation"),
    LOGISTICS_HUB("Logistikzentrum"),
    SHIPYARD_DOCK("Werftanlage"),
    MINING_COMPLEX("Bergbaukomplex")
}

@Serializable
data class RealEstateAsset(
    val id: String,
    val name: String,
    val kind: RealEstateKind,
    val planetId: String,
    val ownerType: OrderOwnerType?,
    val purchasePrice: Double,
    val marketValue: Double,
    val dailyRentIncome: Double,
    val dailyMaintenance: Double,
    val assetVisualKey: String = "station_orbital"
)

@Serializable
data class BankEntity(
    val id: String,
    val name: String,
    val ownerType: OrderOwnerType,
    val capitalReserve: Double,
    val customerDeposits: Double,
    val baseInterestRate: Double,
    val defaultRate: Double = 0.015,
    val foundedDay: Long
)

@Serializable
data class InsuranceCompany(
    val id: String,
    val name: String,
    val ownerType: OrderOwnerType,
    val reservePool: Double,
    val activePoliciesCount: Int = 0,
    val totalInsuredExposure: Double = 0.0,
    val totalPremiumsCollected: Double = 0.0,
    val totalClaimsPaid: Double = 0.0,
    val foundedDay: Long
)

@Serializable
data class LoanContract(
    val id: String,
    val lenderName: String,
    val bankId: String?,
    val borrowerName: String,
    val borrowerType: OrderOwnerType,
    val principalOriginal: Double,
    val principalRemaining: Double,
    val annualInterestRate: Double,
    val termDays: Int,
    val startDay: Long,
    val collateralDescription: String,
    val creditRating: String = "A",
    val isDefaulted: Boolean = false
)

@Serializable
data class InsurancePolicy(
    val id: String,
    val insurerId: String,
    val insuredAssetId: String,
    val insuredAssetName: String,
    val policyTypeDe: String,
    val coverageAmount: Double,
    val dailyPremium: Double,
    val ownerType: OrderOwnerType,
    val isActive: Boolean = true
)

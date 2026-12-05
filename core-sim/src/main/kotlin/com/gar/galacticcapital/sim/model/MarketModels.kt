package com.gar.galacticcapital.sim.model

import kotlinx.serialization.Serializable

@Serializable
data class Company(
    val id: String,
    val ticker: String,
    val name: String,
    val sector: SectorType,
    val exchangeId: ExchangeId,
    val factionId: FactionId,
    val headquartersPlanetId: String,
    val descriptionDe: String,
    val availableFromYear: Int = -22,
    val isAltTimeline: Boolean = false,
    val isListed: Boolean = true,
    val isBankrupt: Boolean = false,
    val isGarSubsidiary: Boolean = false,
    val parentCompanyId: String? = null,
    val logoAssetKey: String = "logo_default",
    val customLogoPrimaryHex: Long = 0xFF38BDF8,
    val customLogoSecondaryHex: Long = 0xFF0F172A,
    val totalShares: Long,
    val freeFloatShares: Long,
    val currentPrice: Double,
    val previousClosePrice: Double,
    val ipoPrice: Double,
    val dayHigh: Double = currentPrice,
    val dayLow: Double = currentPrice,
    val dayVolume: Long = 0L,
    val totalMarketVolume: Long = 0L,
    val cash: Double,
    val totalAssets: Double,
    val totalDebt: Double,
    val quarterlyRevenue: Double,
    val quarterlyExpenses: Double,
    val quarterlyNetIncome: Double,
    val dividendYieldAnnual: Double = 0.02,
    val annualGrowthRate: Double = 0.06,
    val volatility: Double = 0.025,
    val creditRating: String = "A",
    val reputation: Double = 0.70,
    val employeeCount: Long = 25_000L,
    val contractBacklog: Double = 0.0,
    val candles: List<Candle> = emptyList()
) {
    val marketCap: Double get() = currentPrice * totalShares
    val bookValue: Double get() = (totalAssets - totalDebt).coerceAtLeast(1.0)
    val peRatio: Double
        get() {
            val annualEps = (quarterlyNetIncome * 4.0) / totalShares.coerceAtLeast(1L)
            return if (annualEps > 0.01) currentPrice / annualEps else 0.0
        }
    val dayChangePercent: Double
        get() = if (previousClosePrice > 0.0) ((currentPrice - previousClosePrice) / previousClosePrice) * 100.0 else 0.0
}

@Serializable
data class Candle(
    val dayIndex: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long
)

@Serializable
enum class OrderSide(val labelDe: String) {
    BUY("Kauf"),
    SELL("Verkauf")
}

@Serializable
enum class OrderType(val labelDe: String) {
    MARKET("Market"),
    LIMIT("Limit"),
    STOP_LOSS("Stop-Loss"),
    TAKE_PROFIT("Take-Profit"),
    TRAILING_STOP("Trailing-Stop")
}

@Serializable
enum class OrderStatus(val labelDe: String) {
    OPEN("Offen"),
    PARTIAL("Teilausgeführt"),
    FILLED("Ausgeführt"),
    CANCELLED("Storniert"),
    EXPIRED("Abgelaufen")
}

@Serializable
enum class OrderOwnerType {
    PLAYER_PRIVATE,
    GAR_TREASURY,
    AI_INVESTOR,
    RETAIL_POOL,
    MARKET_MAKER
}

@Serializable
data class Order(
    val id: String,
    val companyId: String,
    val ownerId: String,
    val ownerType: OrderOwnerType,
    val side: OrderSide,
    val type: OrderType,
    val quantity: Long,
    val filledQuantity: Long = 0L,
    val limitPrice: Double? = null,
    val triggerPrice: Double? = null,
    val trailingPercent: Double? = null,
    val trailingAnchorPrice: Double? = null,
    val isShortSell: Boolean = false,
    val leverage: Double = 1.0,
    val createdDay: Long,
    val status: OrderStatus = OrderStatus.OPEN
) {
    val remainingQuantity: Long get() = (quantity - filledQuantity).coerceAtLeast(0L)
}

@Serializable
data class TradeExecution(
    val id: String,
    val companyId: String,
    val ticker: String,
    val buyOrderId: String,
    val sellOrderId: String,
    val buyerId: String,
    val buyerType: OrderOwnerType,
    val sellerId: String,
    val sellerType: OrderOwnerType,
    val quantity: Long,
    val price: Double,
    val dayIndex: Long,
    val isOtc: Boolean = false
)

@Serializable
data class OrderBookSnapshot(
    val companyId: String,
    val bids: List<OrderBookLevel>,
    val asks: List<OrderBookLevel>,
    val bestBid: Double,
    val bestAsk: Double,
    val spread: Double,
    val spreadPercent: Double
)

@Serializable
data class OrderBookLevel(
    val price: Double,
    val totalQuantity: Long,
    val orderCount: Int
)

@Serializable
enum class AutoStrategyType(val labelDe: String) {
    DCA("Sparplan (DCA)"),
    MOMENTUM("Momentum-Trendfolge"),
    MEAN_REVERSION("Mean-Reversion"),
    GRID("Grid-Trading")
}

@Serializable
data class AutoTradingStrategy(
    val id: String,
    val companyId: String,
    val ownerType: OrderOwnerType,
    val type: AutoStrategyType,
    val budgetPerExecution: Double,
    val intervalDays: Int = 5,
    val lowerThreshold: Double = 0.0,
    val upperThreshold: Double = 0.0,
    val isActive: Boolean = true,
    val lastExecutedDay: Long = -1L
)

@Serializable
data class ShortPosition(
    val id: String,
    val ownerId: String,
    val ownerType: OrderOwnerType,
    val companyId: String,
    val quantity: Long,
    val entryPrice: Double,
    val collateralLocked: Double,
    val openedDay: Long,
    val backedByExchange: Boolean = false
)

@Serializable
data class MarginPosition(
    val id: String,
    val ownerId: String,
    val ownerType: OrderOwnerType,
    val companyId: String,
    val quantity: Long,
    val entryPrice: Double,
    val leverage: Double,
    val borrowedAmount: Double,
    val marginLocked: Double,
    val maintenanceMarginRatio: Double = 0.25,
    val openedDay: Long,
    val backedByExchange: Boolean = false
)

@Serializable
data class OtcBlockOffer(
    val id: String,
    val companyId: String,
    val counterpartyId: String,
    val counterpartyName: String,
    val side: OrderSide,
    val quantity: Long,
    val pricePerShare: Double,
    val expiresDay: Long,
    val status: String = "OFFEN"
)

@Serializable
data class SectorIndex(
    val id: String,
    val nameDe: String,
    val sector: SectorType?,
    val baseValue: Double = 1000.0,
    val currentValue: Double = 1000.0,
    val previousValue: Double = 1000.0,
    val history: List<Double> = listOf(1000.0)
) {
    val changePercent: Double
        get() = if (previousValue > 0) ((currentValue - previousValue) / previousValue) * 100.0 else 0.0
}

@Serializable
data class TechnicalIndicators(
    val sma20: List<Double?>,
    val ema12: List<Double?>,
    val rsi14: List<Double?>,
    val bollingerUpper: List<Double?>,
    val bollingerLower: List<Double?>,
    val macdLine: List<Double?>
)

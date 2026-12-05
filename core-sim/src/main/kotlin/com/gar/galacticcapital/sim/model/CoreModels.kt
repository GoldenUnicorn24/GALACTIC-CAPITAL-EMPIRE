package com.gar.galacticcapital.sim.model

import kotlinx.serialization.Serializable

/**
 * Galactic Standard Date: year < 0 means VSY (Vor der Schlacht von Yavin),
 * year >= 0 means NSY. Each standard year has 12 months * 30 days = 360 days.
 */
@Serializable
data class GalacticDate(
    val year: Int = -22,
    val month: Int = 1,
    val day: Int = 1,
    val totalDaysElapsed: Long = 0L,
    val originDay: Long = year * 360L + (month - 1) * 30L + day - 1 - totalDaysElapsed
) {
    fun advanceDays(days: Int = 1): GalacticDate {
        var total = totalDaysElapsed + days
        if (total < 0) total = 0
        val absDay = originDay + total
        val newYear = Math.floorDiv(absDay, 360L).toInt()
        val dayOfYear = Math.floorMod(absDay, 360L).toInt()
        val newMonth = (dayOfYear / 30) + 1
        val newDay = (dayOfYear % 30) + 1
        return GalacticDate(
            year = newYear,
            month = newMonth,
            day = newDay,
            totalDaysElapsed = total,
            originDay = originDay
        )
    }

    fun formatGerman(): String {
        val era = if (year < 0) "VSY" else "NSY"
        val absYear = if (year < 0) -year else year
        val dd = day.toString().padStart(2, '0')
        val mm = month.toString().padStart(2, '0')
        return "$dd.$mm. $absYear $era"
    }

    fun shortYear(): String {
        val era = if (year < 0) "VSY" else "NSY"
        val absYear = if (year < 0) -year else year
        return "$absYear $era"
    }
}

/**
 * Deterministic xorshift64* PRNG whose state is persisted inside SimulationState.
 */
@Serializable
data class DeterministicRng(var state: Long = 0x5EED_22B_BABE_1001L) {
    fun nextLong(): Long {
        var x = state
        x = x xor (x ushr 12)
        x = x xor (x shl 25)
        x = x xor (x ushr 27)
        state = if (x == 0L) 0x9E3779B97F4A7C15UL.toLong() else x
        return state * 0x2545F4914F6CDD1DL
    }

    fun nextDouble(): Double {
        val v = (nextLong() ushr 11)
        return v.toDouble() / (1L shl 53).toDouble()
    }

    fun nextDouble(min: Double, max: Double): Double = min + nextDouble() * (max - min)

    fun nextInt(bound: Int): Int {
        if (bound <= 0) return 0
        return ((nextLong() ushr 1) % bound).toInt()
    }

    fun nextInt(min: Int, maxInclusive: Int): Int {
        if (maxInclusive <= min) return min
        return min + nextInt(maxInclusive - min + 1)
    }

    fun nextGaussian(): Double {
        val u1 = nextDouble().coerceAtLeast(1e-12)
        val u2 = nextDouble()
        return kotlin.math.sqrt(-2.0 * kotlin.math.ln(u1)) * kotlin.math.cos(2.0 * Math.PI * u2)
    }
}

@Serializable
enum class GameMode(val labelDe: String) {
    SIMULATION("Reguläre Simulation"),
    SANDBOX("Oberkommando-Sandbox")
}

@Serializable
enum class SimulationSpeed(val labelDe: String, val daysPerSecond: Double) {
    PAUSED("Pausiert", 0.0),
    X1("1×", 0.5),
    X2("2×", 1.5),
    X5("5×", 4.0),
    X20("20×", 12.0),
    X100("100×", 40.0)
}

@Serializable
enum class FactionId(val displayNameDe: String, val shortCode: String, val colorHex: Long) {
    REPUBLIC("Galaktische Republik", "REP", 0xFFDC2626),
    GAR("Grand Army of the Republic", "GAR", 0xFF38BDF8),
    CIS("Konföderation Unabhängiger Systeme (CIS)", "CIS", 0xFF6366F1),
    BANKING_CLAN("InterGalactic Banking Clan", "IGBC", 0xFFF59E0B),
    TRADE_FEDERATION("Trade Federation", "TF", 0xFF10B981),
    HUTT_CARTEL("Hutt-Kartell", "HUTT", 0xFF84CC16),
    MANDALORE("Mandalorianische Systeme", "MAND", 0xFF94A3B8),
    CORPORATE_SECTOR("Corporate Sector Authority", "CSA", 0xFF06B6D4),
    INDEPENDENT("Unabhängige Systeme", "IND", 0xFF64748B)
}

@Serializable
enum class ExchangeId(val displayNameDe: String, val code: String, val hubPlanetId: String) {
    CORUSCANT_GALACTIC("Coruscant Galactic Exchange", "CGX", "coruscant"),
    CORELLIAN_MERCANTILE("Corellian Mercantile Exchange", "CMX", "corellia"),
    MUUNILINST_BOURSE("Muunilinst InterGalactic Bourse", "MIB", "muunilinst"),
    KUAT_INDUSTRIAL("Kuat Industrial Exchange", "KIX", "kuat"),
    OUTER_RIM_FREE("Outer Rim Free Market", "ORM", "nar_shaddaa")
}

@Serializable
enum class SectorType(val labelDe: String) {
    DEFENSE("Verteidigung & Militär"),
    SHIPBUILDING("Raumschiffbau & Werften"),
    BANKING("Banken & Finanzen"),
    LOGISTICS("Handel & Logistik"),
    WEAPONS("Waffen & Rüstung"),
    DROIDS("Droiden & Robotik"),
    MINING("Bergbau & Rohstoffe"),
    ENERGY("Energie & Treibstoff"),
    BIOTECH("Biotech & Medizin"),
    ELECTRONICS("Elektronik & Sensorik"),
    REAL_ESTATE("Immobilien & Stationen"),
    CONSUMER("Konsumgüter & Zivil")
}

@Serializable
data class StartConfiguration(
    val commanderName: String = "Oberbefehlshaber",
    val startYear: Int = -22,
    val garInitialShares: Long = 1_000_000L,
    val garIpoPrice: Double = 100.0,
    val playerOwnershipPercent: Double = 60.0,
    val garInitialLiquidity: Double = 20_000_000.0,
    val privateInitialCash: Double = 10_000_000.0,
    val startWithVenators: Boolean = false,
    val gameMode: GameMode = GameMode.SIMULATION,
    val allowOfflineProgression: Boolean = false,
    val randomSeed: Long = 22051977L
)

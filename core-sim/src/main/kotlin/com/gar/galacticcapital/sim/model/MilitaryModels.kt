package com.gar.galacticcapital.sim.model

import kotlinx.serialization.Serializable

@Serializable
enum class ShipCategory(val labelDe: String) {
    DREADNOUGHT("Dreadnought / Schlachtschiff"),
    STAR_DESTROYER("Sternenzerstörer / Großkampfschiff"),
    CRUISER("Kreuzer"),
    FRIGATE("Fregatte"),
    CORVETTE("Korvette"),
    CARRIER("Trägerschiff"),
    ASSAULT_TRANSPORT("Angriffstransporter"),
    STARFIGHTER("Raumjäger"),
    BOMBER("Bomber"),
    GUNSHIP("Kanonenboot / Shuttle"),
    FREIGHTER("Frachter & Logistik"),
    CIVILIAN("Zivilschiff / Spezial")
}

@Serializable
data class ShipClassSpec(
    val id: String,
    val name: String,
    val variant: String = "Standard",
    val category: ShipCategory,
    val manufacturerCompanyId: String,
    val manufacturerName: String,
    val factionOrigin: FactionId,
    val availableFromYear: Int = -22,
    val isAltTimeline: Boolean = false,
    val lengthMeters: Double,
    val baseCostCredits: Double,
    val dailyUpkeepCredits: Double,
    val buildTimeDays: Int,
    val crewRequired: Int,
    val hangarCapacity: Int = 0,
    val cargoCapacityTons: Double = 0.0,
    val fuelCapacity: Double = 100.0,
    val firepower: Double,
    val shielding: Double,
    val armor: Double,
    val speed: Double,
    val durasteelRequired: Double,
    val reactorComponentsRequired: Double,
    val electronicsRequired: Double,
    val rareMetalsRequired: Double,
    val assetVisualKey: String,
    val descriptionDe: String
)

@Serializable
enum class ShipStatus(val labelDe: String) {
    ACTIVE("Einsatzbereit"),
    IN_BATTLE("Im Gefecht"),
    DAMAGED("Beschädigt"),
    IN_REPAIR("In Reparatur"),
    LEASED_OUT("Verleast"),
    MOTHBALLED("Eingemottet"),
    DESTROYED("Zerstört"),
    SCRAPPED("Verschrottet")
}

@Serializable
data class ShipInstance(
    val id: String,
    val serialNumber: String,
    val name: String,
    val classId: String,
    val ownerFaction: FactionId,
    val isPlayerControlled: Boolean = true,
    val buildYear: Int,
    val manufacturerName: String,
    val acquisitionCost: Double,
    val marketValue: Double,
    val hullCondition: Double = 1.0, // 0.0..1.0
    val shieldEfficiency: Double = 1.0,
    val crewCount: Int,
    val commanderName: String = "Unbesetzt",
    val fuelLevel: Double = 1.0,
    val dailyUpkeep: Double,
    val fleetId: String? = null,
    val locationPlanetId: String = "coruscant",
    val status: ShipStatus = ShipStatus.ACTIVE,
    val modernizationLevel: Int = 0,
    val leasedToCompanyId: String? = null,
    val dailyLeaseIncome: Double = 0.0,
    val serviceHistory: List<String> = emptyList(),
    val ownerOrganizationId: String = if (ownerFaction == FactionId.GAR) "gar" else ownerFaction.shortCode.lowercase(),
    val legacyPossession: Boolean = false
)

@Serializable
data class Fleet(
    val id: String,
    val name: String,
    val factionId: FactionId,
    val commanderName: String,
    val locationPlanetId: String,
    val shipIds: List<String> = emptyList(),
    val groundTroopRegiments: Int = 0,
    val morale: Double = 0.85,
    val missionDe: String = "Bereitschaft",
    val organizationId: String = if (factionId == FactionId.GAR) "gar" else factionId.shortCode.lowercase(),
    val travelDestinationId: String? = null,
    val travelArrivalDay: Long? = null,
    val groundProducts: Map<String, Int> = emptyMap()
)

@Serializable
data class Shipyard(
    val id: String,
    val name: String,
    val planetId: String,
    val ownerCompanyId: String,
    val isGarOwned: Boolean,
    val slipways: Int,
    val maxShipLengthMeters: Double,
    val buildSpeedMultiplier: Double = 1.0,
    val qualityRating: Double = 0.90,
    val energyCapacity: Double = 1000.0,
    val personnelCount: Int = 15_000,
    val marketValue: Double,
    val dailyOperatingCost: Double
)

@Serializable
data class ShipBuildOrder(
    val id: String,
    val shipyardId: String,
    val contractorCompanyId: String,
    val shipClassId: String,
    val customShipName: String,
    val quantity: Int = 1,
    val totalContractPrice: Double,
    val daysTotal: Int,
    val daysRemaining: Int,
    val qualityGrade: Double = 0.92,
    val isDelayed: Boolean = false,
    val delayReasonDe: String? = null,
    val startedDay: Long,
    val organizationId: String = "gar",
    val ownerFaction: FactionId = FactionId.GAR,
    val destinationFleetId: String? = "fleet_1"
)

@Serializable
data class ShipAuctionListing(
    val id: String,
    val shipClassId: String,
    val shipName: String,
    val sellerName: String,
    val condition: Double,
    val askingPrice: Double,
    val expiresDay: Long,
    val sellerFaction: FactionId? = null,
    val sellerCompanyId: String? = null
)

@Serializable
enum class BattleDomain(val labelDe: String) {
    SPACE("Raumschlacht"),
    GROUND("Bodenschlacht"),
    COMBINED("Kombinierte Operation")
}

@Serializable
enum class BattleOutcome(val labelDe: String) {
    ATTACKER_VICTORY("Sieg Angreifer"),
    DEFENDER_VICTORY("Sieg Verteidiger"),
    TACTICAL_RETREAT("Taktischer Rückzug"),
    STALEMATE("Patt / Abbruch")
}

@Serializable
data class BattleParticipant(
    val factionId: FactionId,
    val commanderName: String,
    val fleetIds: List<String>,
    val totalFirepower: Double,
    val totalShielding: Double,
    val groundRegiments: Int
)

@Serializable
data class BattleRecord(
    val id: String,
    val nameDe: String,
    val planetId: String,
    val planetName: String,
    val domain: BattleDomain,
    val dayIndex: Long,
    val dateFormatted: String,
    val attacker: BattleParticipant,
    val defender: BattleParticipant,
    val outcome: BattleOutcome,
    val isManualResult: Boolean = false,
    val attackerShipsLost: Int,
    val attackerShipsDamaged: Int,
    val defenderShipsLost: Int,
    val defenderShipsDamaged: Int,
    val estimatedRepairCost: Double,
    val warSpoilsCredits: Double,
    val planetConquered: Boolean,
    val marketSentimentImpact: Double,
    val summaryDe: String
)

@Serializable
data class ShipConstructionLicense(
    val classId: String,
    val organizationId: String,
    val issuerCompanyId: String,
    val shipyardId: String,
    val validFromDay: Long,
    val validThroughDay: Long
)

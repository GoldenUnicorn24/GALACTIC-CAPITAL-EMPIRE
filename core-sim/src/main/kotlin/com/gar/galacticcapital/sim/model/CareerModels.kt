package com.gar.galacticcapital.sim.model

import kotlinx.serialization.Serializable

@Serializable
enum class CareerPath(val labelDe: String) {
    JEDI("Jedi"), SITH("Sith"), FORCE_ADEPT("Freier Machtnutzer"), OFFICER("Offizier"),
    CLONE("Klon"), ENTREPRENEUR("Unternehmer"), POLITICIAN("Politiker"), CIVILIAN("Zivilist"), MERCENARY("Söldner")
}

@Serializable
enum class Species(val labelDe: String, val adultAge: Int, val maximumAge: Int) {
    HUMAN("Mensch", 18, 120), TWI_LEK("Twi’lek", 18, 130), TOGRUTA("Togruta", 18, 125),
    MIRIALAN("Mirialaner", 18, 150), WOOKIEE("Wookiee", 30, 400), ZABRAK("Zabrak", 18, 130)
}

@Serializable
data class CharacterProfile(
    val name: String = "",
    val startingAge: Int = 25,
    val species: Species = Species.HUMAN,
    val homePlanetId: String = "coruscant",
    val pronouns: String = "",
    val biography: String = "",
    val career: CareerPath = CareerPath.CIVILIAN,
    val faction: FactionId = FactionId.INDEPENDENT,
    val forceSensitive: Boolean = false,
    val orderName: String? = null,
    val rank: String? = null,
    val portraitFile: String? = null
) {
    fun ageAt(day: Long, joinedDay: Long = 0): Int = startingAge + ((day - joinedDay).coerceAtLeast(0) / 360).toInt()
}

@Serializable
enum class RelationshipKind(val labelDe: String) {
    PARTNER("Feste Partnerschaft"), BEST_FRIEND("Beste Freundschaft"), FAMILY("Familie"),
    BUSINESS("Geschäftlich"), ACQUAINTANCE("Bekanntschaft")
}

@Serializable
enum class CompanyRole(val labelDe: String) {
    CO_CEO("Co-CEO"), CEO("Geschäftsführung"), FOUNDER("Mitgründer"), CFO("Finanzen"), COO("Betrieb"),
    RESEARCH("Forschungsleitung"), MILITARY("Militärleitung"), YARD("Werftdirektion"),
    BOARD("Vorstand"), SHAREHOLDER("Aktionär"), EMPLOYEE("Angestellt")
}

@Serializable
enum class Governance(val labelDe: String) {
    SHARED("Gemeinsame Leitung"), FOUNDER("Entscheidung durch Gründer"), BOARD("Vorstandsbeschluss")
}

@Serializable
data class Contact(
    val id: String,
    val profile: CharacterProfile,
    val relationship: RelationshipKind,
    val mutualConsent: Boolean = false,
    val skills: String = "",
    val personality: String = "",
    val goals: String = "",
    val cashCents: Long = 0,
    val trust: Int = 60,
    val joinedDay: Long = 0,
    val memories: List<String> = emptyList(),
    val lastInteractionDay: Long? = null
)

@Serializable
data class FounderSubscription(
    val personId: String,
    val shares: Int,
    val roles: Set<CompanyRole> = emptySet(),
    val approvalLimitCents: Long = 25_000_000L
)

@Serializable
data class Incorporation(
    val name: String,
    val ticker: String,
    val headquartersId: String,
    val sector: SectorType,
    val governance: Governance,
    val capitalCents: Long,
    val founders: List<FounderSubscription>,
    val faction: FactionId = FactionId.INDEPENDENT
)

@Serializable
data class FoundedCompany(
    val id: String,
    val charter: Incorporation,
    val foundedDay: Long
)

@Serializable
data class CareerState(
    val player: CharacterProfile,
    val contacts: List<Contact> = emptyList(),
    val introduction: String,
    val companies: List<FoundedCompany> = emptyList(),
    val activeCompanyId: String? = null
)

@Serializable
data class CareerDraft(
    val player: CharacterProfile = CharacterProfile(),
    val contacts: List<Contact> = emptyList(),
    val leadership: Boolean = false,
    val garMajority: Boolean = false,
    val startYear: Int = -22,
    val corporation: Incorporation? = null,
    val privateStartCashCents: Long? = null
)

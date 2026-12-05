package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*
import java.util.Locale

object CareerEngine {
    const val PLAYER_ID = "player"
    const val ISSUED_SHARES = 10_000

    /** Internal basis points remain unchanged for existing saves. UI uses percentages. */
    fun parseOwnershipPercent(text: String): Int? = runCatching {
        text.trim().replace(',', '.').toBigDecimal().movePointRight(2).intValueExact()
    }.getOrNull()?.takeIf { it in 0..ISSUED_SHARES }

    fun formatOwnershipPercent(shares: Int): String = java.math.BigDecimal.valueOf(shares.toLong(), 2)
        .stripTrailingZeros().toPlainString().replace('.', ',')

    fun balanceFounderShares(charter: Incorporation): Incorporation {
        val others = charter.founders.filter { it.personId != PLAYER_ID }
        val player = charter.founders.firstOrNull { it.personId == PLAYER_ID }
            ?: FounderSubscription(PLAYER_ID, ISSUED_SHARES, setOf(CompanyRole.CEO))
        val assigned = others.sumOf { it.shares.toLong() }
        val remaining = (ISSUED_SHARES.toLong() - assigned).coerceIn(0L, ISSUED_SHARES.toLong()).toInt()
        return charter.copy(founders = listOf(player.copy(shares = remaining)) + others)
    }

    fun founderAllocationError(charter: Incorporation): String? {
        val founders = charter.founders
        if (founders.map { it.personId }.distinct().size != founders.size || founders.none { it.personId == PLAYER_ID })
            return "Die Zuordnung der Gründer ist ungültig."
        if (founders.any { it.shares !in 0..ISSUED_SHARES }) return "Bitte gültige Anteile von 0 bis 100 % eingeben."
        if (founders.sumOf { it.shares.toLong() } != ISSUED_SHARES.toLong())
            return "Die Unternehmensanteile müssen insgesamt 100 % ergeben. Reduziere die Anteile der Mitgründer."
        if (founders.any { it.approvalLimitCents !in 0..100_000_000_000L }) return "Eine Budgetvollmacht ist ungültig."
        if (founders.any { it.shares == 0 && it.roles.isEmpty() }) return "Jeder eingetragene Gründer braucht Anteile oder eine Unternehmensfunktion."
        return null
    }

    val selectableAffiliations: List<FactionId> = FactionId.entries.filter { it != FactionId.GAR }
    fun politicalAffiliation(faction: FactionId): FactionId = ProcurementPolicy.bloc(faction)

    const val MAX_START_CASH_CENTS = 100_000_000_000L

    fun startCashCents(draft: CareerDraft, sandbox: Boolean): Long =
        draft.privateStartCashCents ?: if (draft.leadership || sandbox) 1_000_000_000L else 6_000_000L

    fun contributionCents(charter: Incorporation, shares: Int): Long? {
        if (charter.capitalCents !in 10_000L..MAX_START_CASH_CENTS ||
            charter.capitalCents % ISSUED_SHARES != 0L || shares !in 0..ISSUED_SHARES) return null
        return charter.capitalCents / ISSUED_SHARES * shares
    }

    private fun money(cents: Long): String =
        java.text.NumberFormat.getNumberInstance(Locale.GERMANY).apply {
            maximumFractionDigits = 2
        }.format(java.math.BigDecimal.valueOf(cents, 2)) + " Cr"

    fun founderFundingError(charter: Incorporation, contacts: List<Contact>, playerCashCredits: Double): String? {
        founderAllocationError(charter)?.let { return it }
        for (founder in charter.founders) {
            val due = contributionCents(charter, founder.shares) ?: return "Bitte ein gültiges Gründungskapital eingeben."
            val contact = contacts.firstOrNull { it.id == founder.personId }
            val isPlayer = founder.personId == PLAYER_ID
            if (!isPlayer && contact == null) return "Ein Mitgründer fehlt im engsten Kreis."
            val available = if (isPlayer) playerCashCredits else contact!!.cashCents / 100.0
            if (!available.isFinite() || available < 0.0) return "Das Startguthaben ist ungültig."
            if (due / 100.0 > available) {
                val availableCents = (available * 100).coerceIn(0.0, Long.MAX_VALUE.toDouble()).toLong()
                val name = if (isPlayer) "Deine Einlage" else "Einlage von ${contact!!.profile.name}"
                return "$name: ${money(due)} nötig, ${money(availableCents)} verfügbar, ${money((due - availableCents).coerceAtLeast(0L))} fehlen. Passe Kapital, Anteile oder Startguthaben an."
            }
        }
        return null
    }

    fun start(draft: CareerDraft, sandbox: Boolean, seed: Long): SimulationState {
        val player = draft.player
        val initialCash = startCashCents(draft, sandbox)
        require(initialCash in 0L..MAX_START_CASH_CENTS) { "Das private Startguthaben muss zwischen 0 und 1 Milliarde Cr liegen." }
        require(draft.startYear in -1000..1000) { "Das Startjahr muss zwischen −1000 und 1000 liegen." }
        val garCommand = draft.leadership && ProcurementPolicy.bloc(player.faction) == FactionId.REPUBLIC
        require(!draft.garMajority || garCommand) { "Ein GAR-Mehrheitsanteil setzt die republikanische Leitungsrolle voraus." }
        require(draft.contacts.size <= 12 && draft.contacts.map { it.id }.distinct().size == draft.contacts.size) {
            "Der engste Kreis darf bis zu zwölf verschiedene Personen umfassen."
        }
        val configuration = StartConfiguration(
            commanderName = player.name.trim(),
            startYear = draft.startYear,
            privateInitialCash = initialCash / 100.0,
            playerOwnershipPercent = if (draft.garMajority) 60.0 else 0.0,
            gameMode = if (sandbox) GameMode.SANDBOX else GameMode.SIMULATION,
            randomSeed = seed
        )
        var world = SimulationEngine.newGame(configuration, "Karriere · ${player.name.trim()}")
        validateProfile(world, player, sandbox)
        for (person in draft.contacts) {
            require(person.id.isNotBlank() && person.id != PLAYER_ID && person.cashCents in 0..100_000_000_000) {
                "Kontaktkennung oder Startvermögen ist ungültig."
            }
            validateProfile(world, person.profile, sandbox)
            if (person.relationship == RelationshipKind.PARTNER) {
                require(person.mutualConsent && player.startingAge >= player.species.adultAge &&
                    person.profile.startingAge >= person.profile.species.adultAge) {
                    "Eine Partnerschaft setzt zwei erwachsene Figuren und beiderseitige Zustimmung voraus."
                }
                require(sandbox || !listOf(player, person.profile).any { it.orderName == "Jedi-Orden" }) {
                    "Der Jedi-Orden untersagt feste Partnerschaften. Eine alternative Laufbahn steht im Sandbox-Modus zur Verfügung."
                }
            }
        }
        val faction = if (garCommand) FactionId.GAR else player.faction
        val commandId = when {
            garCommand -> "gar"
            draft.leadership && faction != FactionId.INDEPENDENT -> faction.shortCode.lowercase(Locale.ROOT)
            else -> "career_fleet"
        }
        val militaryCommand = draft.leadership && faction != FactionId.INDEPENDENT
        val controlsExisting = militaryCommand && commandId in setOf("gar", "cis")
        val fleetValue = if (controlsExisting) world.ships.values.filter { it.ownerOrganizationId == commandId }
            .sumOf { it.acquisitionCost } else 0.0
        val account = if (commandId == "gar") null else AccountingEngine.createOpeningGarState(
            if (militaryCommand) 20_000_000.0 else 0.0, fleetValue, emptyList(), world.date.formatGerman(), commandId
        )
        world = world.copy(
            commandOrganizationId = commandId,
            commandFaction = faction,
            hasMilitaryCommand = militaryCommand,
            commandHomePlanetId = player.homePlanetId,
            organizationAccounts = account?.let { mapOf(commandId to it) }.orEmpty(),
            ships = world.ships.filterValues { it.buildYear >= world.shipClasses.getValue(it.classId).availableFromYear }
                .mapValues { (_, ship) -> ship.copy(isPlayerControlled = controlsExisting && ship.ownerOrganizationId == commandId) }
        )
        world = world.copy(
            fleets = world.fleets.mapValues { (_, fleet) -> fleet.copy(shipIds = fleet.shipIds.filter(world.ships::containsKey)) },
            career = CareerState(player.copy(name = player.name.trim()), draft.contacts, introduction(world, draft))
        )
        return draft.corporation?.let { incorporate(world, it) } ?: world
    }

    private fun validateProfile(world: SimulationState, profile: CharacterProfile, sandbox: Boolean) {
        require(profile.name.isNotBlank() && profile.name.trim().length <= 64) { "Jede Figur braucht einen Namen mit höchstens 64 Zeichen." }
        require(profile.startingAge in 0..profile.species.maximumAge) { "Das Alter passt nicht zur Spezies." }
        require(profile.homePlanetId in world.planets) { "Der angegebene Heimatplanet existiert nicht." }
        if (profile.career !in setOf(CareerPath.CIVILIAN, CareerPath.JEDI, CareerPath.FORCE_ADEPT)) {
            require(profile.startingAge >= profile.species.adultAge) { "Diese Laufbahn setzt eine erwachsene Figur voraus." }
        }
        if (profile.career in setOf(CareerPath.JEDI, CareerPath.SITH, CareerPath.FORCE_ADEPT)) {
            require(profile.forceSensitive) { "Diese Laufbahn setzt Machtbegabung voraus." }
        }
        require(profile.career != CareerPath.CLONE ||
            (profile.species == Species.HUMAN && !profile.forceSensitive &&
                (sandbox || ProcurementPolicy.bloc(profile.faction) == FactionId.REPUBLIC))) {
            "Die reguläre Klonlaufbahn setzt einen menschlichen Klon ohne Machtbegabung in der Republik voraus."
        }
    }

    private fun introduction(world: SimulationState, draft: CareerDraft): String {
        val player = draft.player
        val planet = world.planets.getValue(player.homePlanetId)
        val circle = draft.contacts.joinToString { "${it.profile.name} (${it.relationship.labelDe})" }
        return buildString {
            append("${world.date.formatGerman()} · ${planet.name}\n\n")
            append("${player.name.trim()} beginnt die Laufbahn „${player.career.labelDe}“ bei ${player.faction.displayNameDe}.")
            if (draft.leadership) append(" Dieser alternative Start überträgt dir eine Leitungsrolle.")
            else append(" Du startest ohne politisches oder militärisches Kommando.")
            append(" Dein privates Startguthaben beträgt ${world.personal.cash.toLong()} Cr.")
            if (circle.isNotEmpty()) append(" Zu deinem engsten Kreis gehören $circle.")
            draft.corporation?.let { append(" Du gründest ${it.name} mit ${it.founders.size} Anteilseignern.") }
            if (player.biography.isNotBlank()) append("\n\n${player.biography.trim()}")
        }
    }

    fun incorporate(state: SimulationState, draft: Incorporation): SimulationState {
        val career = requireNotNull(state.career) { "Eine Karriere muss aktiv sein." }
        val ticker = draft.ticker.trim().uppercase(Locale.ROOT)
        val name = draft.name.trim()
        require(name.length in 2..80 && ticker.matches(Regex("[A-Z][A-Z0-9]{1,5}"))) { "Firmenname oder Ticker ist ungültig." }
        require(draft.headquartersId in state.planets &&
            state.companies.values.none { it.ticker == ticker } &&
            career.companies.none { it.charter.ticker == ticker }) { "Hauptsitz oder Ticker ist nicht verfügbar." }
        require(draft.capitalCents in 10_000..100_000_000_000 && draft.capitalCents % ISSUED_SHARES == 0L) {
            "Das Gründungskapital muss ein Vielfaches von 100 Cr sein."
        }
        val founders = draft.founders.associateBy { it.personId }
        founderAllocationError(draft)?.let { throw IllegalArgumentException(it) }
        require(draft.governance != Governance.SHARED ||
            founders.values.count { CompanyRole.CO_CEO in it.roles || CompanyRole.CEO in it.roles } >= 2) {
            "Gemeinsame Leitung erfordert zwei Personen in der Geschäftsführung."
        }
        require(draft.governance != Governance.BOARD || founders.values.any { CompanyRole.BOARD in it.roles }) {
            "Vorstandsbeschlüsse erfordern mindestens ein Vorstandsmitglied."
        }
        founderFundingError(draft, career.contacts, state.personal.cash)?.let { throw IllegalArgumentException(it) }
        val contacts = career.contacts.associateBy { it.id }.toMutableMap()
        val sharePrice = draft.capitalCents / ISSUED_SHARES
        val playerPayment = founders.getValue(PLAYER_ID).shares * sharePrice / 100.0
        for ((id, subscription) in founders) {
            if (id == PLAYER_ID) continue
            val contact = requireNotNull(contacts[id]) { "Ein Mitgründer fehlt im engsten Kreis." }
            require(contact.profile.ageAt(state.date.totalDaysElapsed, contact.joinedDay) >= contact.profile.species.adultAge) {
                "Mitgründer müssen erwachsen sein."
            }
            val payment = subscription.shares * sharePrice
            contacts[id] = contact.copy(cashCents = contact.cashCents - payment)
        }
        val (id, counter) = state.nextId("corp")
        val company = FoundedCompany(id, draft.copy(name = name, ticker = ticker), state.date.totalDaysElapsed)
        val account = AccountingEngine.createOpeningGarState(draft.capitalCents / 100.0, 0.0, emptyList(), state.date.formatGerman(), id)
        return state.copy(
            nextIdCounter = counter,
            personal = state.personal.copy(cash = state.personal.cash - playerPayment),
            career = career.copy(contacts = contacts.values.toList(), companies = career.companies + company, activeCompanyId = id)
        ).withOrganizationAccount(id, account)
    }
    fun converse(state: SimulationState, contactId: String, aboutWork: Boolean): SimulationState {
        val career = requireNotNull(state.career)
        val contact = requireNotNull(career.contacts.find { it.id == contactId })
        val day = state.date.totalDaysElapsed
        require(contact.lastInteractionDay != day) { "Ihr habt heute schon gesprochen." }
        val incompatible = ProcurementPolicy.hostile(career.player.faction, contact.profile.faction)
        val affinity = when {
            aboutWork && incompatible -> -2
            aboutWork && contact.relationship == RelationshipKind.BUSINESS -> 3
            !aboutWork && contact.relationship != RelationshipKind.BUSINESS -> 3
            else -> 1
        }
        val reply = when {
            aboutWork && incompatible -> "Bei gemeinsamen Aufträgen müssen wir zuerst klären, was unsere Fraktionen zulassen."
            aboutWork && contact.goals.isNotBlank() -> "Mein nächstes Ziel bleibt: ${contact.goals}. Können wir die Aufgaben darauf abstimmen?"
            aboutWork -> "Lass uns Aufgaben und Budget gemeinsam durchgehen, bevor wir den nächsten Auftrag annehmen."
            contact.personality.isNotBlank() -> "Heute nehme ich mir Zeit für ein persönliches Gespräch. ${contact.personality}"
            else -> "Gut, dass wir uns vor dem nächsten Arbeitstag austauschen."
        }
        val updated = contact.copy(
            trust = (contact.trust + affinity).coerceIn(0, 100), lastInteractionDay = day,
            memories = contact.memories + "${state.date.formatGerman()} · $reply"
        )
        return state.copy(career = career.copy(contacts = career.contacts.map { if (it.id == contact.id) updated else it }))
    }

    fun authorizeCompanyExpense(state: SimulationState, companyId: String, cost: Double, purpose: String): SimulationState {
        val career = requireNotNull(state.career)
        val firm = career.companies.first { it.id == companyId }
        val voters = firm.charter.founders
        val player = voters.first { it.personId == PLAYER_ID }
        val cents = (cost * 100).toLong()
        require(cents <= player.approvalLimitCents) { "Der Vorgang überschreitet deine Budgetvollmacht." }
        if (firm.charter.governance == Governance.FOUNDER) return state
        val contacts = career.contacts.associateBy { it.id }
        val eligible = when (firm.charter.governance) {
            Governance.SHARED -> voters.filter { CompanyRole.CEO in it.roles || CompanyRole.CO_CEO in it.roles }
            Governance.BOARD -> voters.filter { CompanyRole.BOARD in it.roles }
            Governance.FOUNDER -> emptyList()
        }
        val approvals = eligible.filter {
            it.approvalLimitCents >= cents && (it.personId == PLAYER_ID ||
                (contacts[it.personId]?.trust ?: 0) >= 55)
        }
        val approved = when (firm.charter.governance) {
            Governance.SHARED -> eligible.isNotEmpty() && approvals.size == eligible.size
            Governance.BOARD -> approvals.size * 2 > eligible.size
            Governance.FOUNDER -> true
        }
        require(approved) { "Die Geschäftsführung hat den Betrag nach ihren Budgetvollmachten und Vertrauensregeln nicht genehmigt." }
        val names = approvals.joinToString { if (it.personId == PLAYER_ID) career.player.name else contacts[it.personId]?.profile?.name.orEmpty() }
        val (id, counter) = state.nextId("chr")
        return state.copy(nextIdCounter = counter, chronicle = state.chronicle + ChronicleEvent(
            id, state.date.totalDaysElapsed, state.date.formatGerman(), "Unternehmensführung",
            "Freigabe · $purpose", "${firm.charter.name} · ${firm.charter.governance.labelDe} · Zustimmung von $names."
        ))
    }

}

package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

/** The same availability checks govern the catalog and the committing engine commands. */
object ProcurementPolicy {
    fun bloc(faction: FactionId): FactionId = if (faction == FactionId.GAR) FactionId.REPUBLIC else faction

    fun hostile(first: FactionId, second: FactionId): Boolean =
        setOf(bloc(first), bloc(second)) == setOf(FactionId.REPUBLIC, FactionId.CIS)

    private fun civilian(spec: ShipClassSpec): Boolean =
        spec.factionOrigin == FactionId.INDEPENDENT && spec.category in setOf(ShipCategory.FREIGHTER, ShipCategory.CIVILIAN)

    private fun license(state: SimulationState, spec: ShipClassSpec, yardId: String): Boolean =
        state.shipConstructionLicenses.any {
            it.classId == spec.id && it.organizationId == state.commandOrganizationId &&
                it.issuerCompanyId == spec.manufacturerCompanyId && it.shipyardId == yardId &&
                state.date.totalDaysElapsed in it.validFromDay..it.validThroughDay
        }

    fun constructionBlock(state: SimulationState, spec: ShipClassSpec, yard: Shipyard): String? {
        if (spec.id in state.blueprints) return "Dieses Modell wird über die Produktion seiner Corporation bestellt."
        if (spec.availableFromYear > state.date.year && state.researchProjects.none {
                it.isCompleted && it.unlocksShipClassId == spec.id && state.commandOrganizationId == "gar"
            }) return "Technologie ist noch nicht verfügbar."
        val licensed = license(state, spec, yard.id)
        if (!civilian(spec) && !licensed && (!state.hasMilitaryCommand ||
                bloc(state.commandFaction) != bloc(spec.factionOrigin))) {
            return "Militärklasse der Fraktion ${spec.factionOrigin.shortCode}. Eine Werftlizenz ist erforderlich."
        }
        if (!spec.lengthMeters.isFinite() || spec.lengthMeters <= 0.0 ||
            spec.lengthMeters > yard.maxShipLengthMeters) return "Die Klasse passt in kein Dock dieser Werft."
        val ownYard = state.commandOrganizationId == "gar" && yard.isGarOwned
        val contractor = state.companies[yard.ownerCompanyId] ?: return "Werftbetreiber nicht registriert."
        if (contractor.isBankrupt) return "Der Werftbetreiber ist insolvent."
        if (hostile(state.commandFaction, contractor.factionId) && !licensed) return "Exportembargo des Werftbetreibers."
        if (!ownYard && !licensed && yard.ownerCompanyId != spec.manufacturerCompanyId &&
            (!civilian(spec) || contractor.sector != SectorType.SHIPBUILDING)) {
            return "Diese Werft besitzt keine Fertigungsfreigabe für diese Klasse."
        }
        return null
    }

    fun auctionBlock(state: SimulationState, listing: ShipAuctionListing): String? {
        val spec = state.shipClasses[listing.shipClassId] ?: return "Unbekannte Klasse."
        if (listing.expiresDay <= state.date.totalDaysElapsed) return "Das Angebot ist abgelaufen."
        if (spec.availableFromYear > state.date.year) return "Technologie ist noch nicht verfügbar."
        if (!civilian(spec) && (!state.hasMilitaryCommand || bloc(spec.factionOrigin) != bloc(state.commandFaction))) {
            return "Diese Militärklasse ist auf dem regulären Markt für Ihre Organisation gesperrt."
        }
        if (listing.sellerFaction?.let { hostile(state.commandFaction, it) } == true) return "Exportembargo des Verkäufers."
        if (!listing.askingPrice.isFinite() || listing.askingPrice <= 0.0 ||
            !listing.condition.isFinite() || listing.condition !in 0.0..1.0) return "Ungültiges Angebot."
        return null
    }
}

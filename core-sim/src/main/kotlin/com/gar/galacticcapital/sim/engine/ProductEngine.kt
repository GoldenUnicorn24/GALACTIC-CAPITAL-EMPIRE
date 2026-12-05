package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

object ProductEngine {
    private const val SUPPLIER_ID = "cec"
    const val FACTORY_COST = 55_000.0

    fun design(state: SimulationState, design: ProductDesign): SimulationState {
        val company = activeCompany(state)
        require(design.name.trim().length in 2..80 && design.role.trim().length in 2..80) { "Modell und Einsatzrolle brauchen einen Namen." }
        require(listOf(design.mobility, design.armor, design.shield, design.firepower, design.cargo, design.reliability)
            .all { it in 0..8 } && design.points <= design.chassis.budget && design.reliability > 0) {
            "Die Module überschreiten das Chassis-Budget oder die Zuverlässigkeit fehlt."
        }
        require(design.shield < 5 || design.reliability >= 3) { "Starke Schilde benötigen Zuverlässigkeit ab Stufe 3." }
        require(design.chassis !in setOf(ProductChassis.FREIGHTER, ProductChassis.CIVILIAN) || design.firepower <= 1) {
            "Zivile Zulassung erlaubt höchstens Feuerkraftstufe 1."
        }
        val (id, counter) = state.nextId("product")
        val blueprint = ProductBlueprint(id, company.id, design.copy(name = design.name.trim()))
        return state.copy(nextIdCounter = counter, blueprints = state.blueprints + (id to blueprint))
    }

    fun researchCost(blueprint: ProductBlueprint): Double = blueprint.design.unitCost / 2.0

    fun beginResearch(state: SimulationState, productId: String): SimulationState {
        val product = activeProduct(state, productId)
        require(product.phase == ProductPhase.DESIGN) { "Forschung wurde bereits begonnen." }
        val paid = paySupplier(state, product.companyId, researchCost(product), AccountingEngine.ACC_EXP_SHIPYARD,
            "Forschung · ${product.design.name}")
        val started = product.copy(phase = ProductPhase.RESEARCH, completesOn = state.date.totalDaysElapsed + product.design.points + 4)
        return paid.copy(blueprints = paid.blueprints + (productId to started))
    }

    fun startPrototype(state: SimulationState, productId: String): SimulationState {
        val product = activeProduct(state, productId)
        require(product.phase == ProductPhase.PROTOTYPE) { "Der Forschungsentwurf ist noch nicht verfügbar." }
        val paid = paySupplier(state, product.companyId, product.design.unitCost.toDouble(), AccountingEngine.ACC_EXP_SHIPYARD,
            "Prototyp und Tests · ${product.design.name}")
        val testing = product.copy(phase = ProductPhase.TESTING, completesOn = state.date.totalDaysElapsed + product.design.chassis.buildDays)
        return paid.copy(blueprints = paid.blueprints + (productId to testing))
    }

    fun openFactory(state: SimulationState): SimulationState {
        val company = activeCompany(state)
        require(company.id !in state.productFactories) { "Am Hauptsitz ist bereits eine Fabrik in Betrieb." }
        val planet = state.planets.getValue(company.charter.headquartersId)
        val capacity = planet.industryLevel.toInt().coerceIn(2, 10)
        val paid = paySupplier(state, company.id, FACTORY_COST, AccountingEngine.ACC_FLEET_FIXED, "Fabrik auf ${planet.name}")
        return paid.copy(productFactories = paid.productFactories + (company.id to ProductFactory(company.id, planet.id, capacity)))
    }

    fun produce(state: SimulationState, productId: String, quantity: Int): SimulationState {
        val product = activeProduct(state, productId)
        require(product.phase == ProductPhase.APPROVED) { "Das Modell ist noch nicht zugelassen." }
        val factory = requireNotNull(state.productFactories[product.companyId]) { "Es fehlt eine Fabrik." }
        val committed = state.productionRuns.filter { it.companyId == product.companyId }.sumOf { it.quantity }
        require(quantity in 1..(factory.capacity - committed)) { "Die Stückzahl übersteigt die freie Fabrikkapazität." }
        val cost = product.design.unitCost * quantity.toDouble()
        val paid = paySupplier(state, product.companyId, cost, AccountingEngine.ACC_WIP_SHIPBUILDING, "Serienauftrag · ${product.design.name}")
        val run = ProductionRun(productId, product.companyId, quantity,
            state.date.totalDaysElapsed + product.design.chassis.buildDays + quantity - 1)
        return paid.copy(productionRuns = paid.productionRuns + run)
    }

    fun sell(state: SimulationState, productId: String, quantity: Int, price: Double, buyerId: String): SimulationState {
        val product = activeProduct(state, productId)
        val company = activeCompany(state)
        val buyer = requireNotNull(state.companies[buyerId]) { "Der Abnehmer existiert nicht." }
        require(!buyer.isBankrupt && buyer.id !in state.organizationAccounts && quantity in 1..product.unitsInStock &&
            price.isFinite() && price in 0.01..(product.design.unitCost * (1.15 + product.design.reliability * 0.08))) {
            "Der Abnehmer akzeptiert Menge, Bestand oder Preisgrenze nicht."
        }
        require(!ProcurementPolicy.hostile(company.charter.faction, buyer.factionId) &&
            (!product.design.isMilitary || buyer.sector in setOf(SectorType.DEFENSE, SectorType.WEAPONS, SectorType.SHIPBUILDING))) {
            "Die Fraktionsbeziehungen oder das Beschaffungsprofil erlauben diesen Verkauf nicht."
        }
        val gross = price * quantity
        var result = if (buyerId == "gar") {
            require(state.gar.treasuryCash >= gross) { "Der Abnehmer kann die Lieferung nicht bezahlen." }
            post(state, "gar", AccountingEngine.ACC_FLEET_FIXED, AccountingEngine.ACC_CASH, gross, "Lieferung von ${company.charter.name}")
        } else {
            require(buyer.cash >= gross) { "Der Abnehmer kann die Lieferung nicht bezahlen." }
            state.copy(companies = state.companies + (buyerId to buyer.copy(cash = buyer.cash - gross, totalAssets = buyer.totalAssets)))
        }
        result = post(result, product.companyId, AccountingEngine.ACC_CASH, AccountingEngine.ACC_REV_TRADE, gross, "Verkauf · ${product.design.name}")
        result = post(result, product.companyId, AccountingEngine.ACC_EXP_SHIPYARD, AccountingEngine.ACC_INVENTORY,
            product.design.unitCost * quantity.toDouble(), "Wareneinsatz · ${product.design.name}")
        val updated = product.copy(unitsInStock = product.unitsInStock - quantity, unitsSold = product.unitsSold + quantity)
        return result.copy(
            blueprints = result.blueprints + (productId to updated),
            deliveredProducts = result.deliveredProducts + (buyerId to (result.deliveredProducts[buyerId].orEmpty() +
                (productId to ((result.deliveredProducts[buyerId]?.get(productId) ?: 0) + quantity))))
        )
    }

    fun tick(state: SimulationState): SimulationState {
        if (state.blueprints.isEmpty()) return state
        val day = state.date.totalDaysElapsed
        var result = state.copy(blueprints = state.blueprints.mapValues { (_, product) ->
            if ((product.completesOn ?: Long.MAX_VALUE) > day) product
            else when (product.phase) {
                ProductPhase.RESEARCH -> product.copy(phase = ProductPhase.PROTOTYPE, completesOn = null)
                ProductPhase.TESTING -> product.copy(phase = ProductPhase.APPROVED, completesOn = null)
                else -> product
            }
        })
        for (run in state.productionRuns.filter { it.completesOn <= day }) {
            val product = result.blueprints.getValue(run.productId)
            result = post(result, run.companyId, AccountingEngine.ACC_INVENTORY, AccountingEngine.ACC_WIP_SHIPBUILDING,
                product.design.unitCost * run.quantity.toDouble(), "Serienlieferung · ${product.design.name}")
            result = result.copy(blueprints = result.blueprints + (product.id to product.copy(unitsInStock = product.unitsInStock + run.quantity)))
        }
        return result.copy(productionRuns = result.productionRuns.filter { it.completesOn > day })
    }

    private fun activeCompany(state: SimulationState): FoundedCompany {
        val career = requireNotNull(state.career) { "Es ist keine Karriere aktiv." }
        val company = requireNotNull(career.companies.firstOrNull { it.id == career.activeCompanyId }) {
            "Wähle zuerst eine Corporation aus."
        }
        val management = company.charter.founders.firstOrNull { it.personId == CareerEngine.PLAYER_ID }?.roles.orEmpty()
        require(management.any { it in setOf(CompanyRole.CEO, CompanyRole.CO_CEO, CompanyRole.BOARD) }) {
            "Für diesen Vorgang fehlt die Geschäftsführungsberechtigung."
        }
        return company
    }

    private fun activeProduct(state: SimulationState, id: String): ProductBlueprint {
        val company = activeCompany(state)
        return requireNotNull(state.blueprints[id]?.takeIf { it.companyId == company.id }) {
            "Der Entwurf gehört nicht zu dieser Corporation."
        }
    }

    private fun paySupplier(state: SimulationState, companyId: String, sum: Double, debit: String, description: String): SimulationState {
        val account = requireNotNull(state.organizationAccount(companyId))
        val supplier = requireNotNull(state.companies[SUPPLIER_ID]) { "Der Industriepartner ist nicht verfügbar." }
        require(!supplier.isBankrupt && account.treasuryCash >= sum) { "Die Firmenkasse deckt die Kosten nicht oder der Lieferant ist ausgefallen." }
        val approved = CareerEngine.authorizeCompanyExpense(state, companyId, sum, description)
        val booked = post(approved, companyId, debit, AccountingEngine.ACC_CASH, sum, description)
        return booked.copy(companies = booked.companies + (supplier.id to supplier.copy(cash = supplier.cash + sum)))
    }

    private fun post(state: SimulationState, companyId: String, debit: String, credit: String, sum: Double, description: String): SimulationState {
        val account = requireNotNull(state.organizationAccount(companyId))
        val (id, counter) = state.nextId("je")
        val entry = JournalEntry(id, state.date.totalDaysElapsed, state.date.formatGerman(), description, "Produktion",
            listOf(JournalLine(debit, debit = sum), JournalLine(credit, credit = sum)))
        return state.copy(nextIdCounter = counter).withOrganizationAccount(companyId, AccountingEngine.postJournalEntry(account, entry))
    }
}

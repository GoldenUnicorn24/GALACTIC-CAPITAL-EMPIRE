package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

object CorporateEquityEngine {
    fun list(state: SimulationState, newShares: Long, price: Double): SimulationState {
        val career = requireNotNull(state.career)
        val firm = managedCompany(state)
        require(firm.id !in state.companies) { "Die Corporation ist bereits börsennotiert." }
        require(newShares in 2..100_000 && price.isFinite() && price in 0.1..1_000_000.0) {
            "Aktienstückzahl oder Emissionspreis ist ungültig."
        }
        val makerShares = newShares / 2
        val retailShares = newShares - makerShares
        val makerPayment = makerShares * price
        val retailPayment = retailShares * price
        require(makerPayment <= state.marketMaker.cash - MatchingEngine.reservedCashFor(state, "market_maker", OrderOwnerType.MARKET_MAKER) &&
            retailPayment <= state.retailAccount.cash - MatchingEngine.reservedCashFor(state, "retail_pool", OrderOwnerType.RETAIL_POOL)) {
            "Market Maker und Kleinanleger können die Emission zum gewählten Preis nicht finanzieren."
        }
        val proceeds = makerPayment + retailPayment
        val paid = FleetIndustryEngine.postOrganizationEntry(state, AccountingEngine.ACC_CASH, AccountingEngine.ACC_SHARE_CAPITAL,
            proceeds, "Börsengang · ${firm.charter.name}", "Kapitalerhöhung", firm.id)
        val account = requireNotNull(paid.organizationAccount(firm.id))
        val statements = AccountingEngine.computeStatements(account, state.date.totalDaysElapsed)
        val listing = Company(
            id = firm.id, ticker = firm.charter.ticker, name = firm.charter.name, sector = firm.charter.sector,
            exchangeId = ExchangeId.CORELLIAN_MERCANTILE, factionId = firm.charter.faction,
            headquartersPlanetId = firm.charter.headquartersId, descriptionDe = "In dieser Kampagne gegründete Corporation.",
            availableFromYear = state.date.year, isAltTimeline = true,
            totalShares = CareerEngine.ISSUED_SHARES + newShares, freeFloatShares = newShares,
            currentPrice = price, previousClosePrice = price, ipoPrice = price, cash = account.treasuryCash,
            totalAssets = statements.totalAssets, totalDebt = statements.totalLiabilities,
            quarterlyRevenue = statements.totalRevenue, quarterlyExpenses = statements.totalExpenses,
            quarterlyNetIncome = statements.netIncome, dividendYieldAnnual = 0.0, employeeCount = 0
        )
        val founderShares = firm.charter.founders.first { it.personId == CareerEngine.PLAYER_ID }.shares.toLong()
        val holding = StockHolding(firm.id, founderShares, firm.charter.capitalCents / 100.0 / CareerEngine.ISSUED_SHARES)
        return paid.copy(
            companies = paid.companies + (firm.id to listing),
            personal = paid.personal.copy(holdings = if (founderShares > 0) paid.personal.holdings + (firm.id to holding) else paid.personal.holdings,
                watchlistCompanyIds = (listOf(firm.id) + paid.personal.watchlistCompanyIds).distinct()),
            marketMaker = paid.marketMaker.copy(cash = paid.marketMaker.cash - makerPayment, holdings = paid.marketMaker.holdings + (firm.id to makerShares)),
            retailAccount = paid.retailAccount.copy(cash = paid.retailAccount.cash - retailPayment, holdings = paid.retailAccount.holdings + (firm.id to retailShares)),
            career = career
        )
    }

    /** Dividends are declared in hundredths of a credit and paid from the issuer's cash. */
    fun distribute(state: SimulationState, centsPerShare: Long): SimulationState {
        val firm = managedCompany(state)
        val listing = requireNotNull(state.companies[firm.id]) { "Die Corporation ist noch nicht börsennotiert." }
        require(centsPerShare in 1..100_000) { "Die Dividende pro Aktie ist ungültig." }
        val owned = firm.charter.founders.filter { it.personId != CareerEngine.PLAYER_ID }.associate { it.personId to it.shares.toLong() }
        val playerShares = (state.personal.holdings[firm.id]?.shares ?: 0L) + state.marginPositions.filter {
            it.companyId == firm.id && it.backedByExchange
        }.sumOf { it.quantity }
        val makerShares = state.marketMaker.holdings[firm.id] ?: 0L
        val retailShares = state.retailAccount.holdings[firm.id] ?: 0L
        val garShares = state.gar.treasuryHoldings[firm.id]?.shares ?: 0L
        val aiShares = state.aiInvestors.values.sumOf { it.holdings[firm.id] ?: 0L }
        require(owned.values.sum() + playerShares + makerShares + retailShares + garShares + aiShares == listing.totalShares) {
            "Die Besitzverteilung kann für diese Ausschüttung nicht vollständig aufgelöst werden."
        }
        val perShare = centsPerShare / 100.0
        val payout = listing.totalShares * perShare
        require((state.organizationAccount(firm.id)?.treasuryCash ?: 0.0) >= payout) { "Die Firmenkasse deckt die Ausschüttung nicht." }
        var result = FleetIndustryEngine.postOrganizationEntry(state, AccountingEngine.ACC_RETAINED, AccountingEngine.ACC_CASH,
            payout, "Dividende · ${firm.charter.name}", "Dividende", firm.id)
        if (garShares > 0L) result = FleetIndustryEngine.postOrganizationEntry(result, AccountingEngine.ACC_CASH,
            AccountingEngine.ACC_REV_FINANCE, garShares * perShare, "Dividende · ${firm.charter.name}", "Finanzen", "gar")
        val career = requireNotNull(result.career)
        return result.copy(
            personal = result.personal.copy(cash = result.personal.cash + playerShares * perShare,
                totalDividendsReceived = result.personal.totalDividendsReceived + playerShares * perShare),
            marketMaker = result.marketMaker.copy(cash = result.marketMaker.cash + makerShares * perShare),
            retailAccount = result.retailAccount.copy(cash = result.retailAccount.cash + retailShares * perShare),
            aiInvestors = result.aiInvestors.mapValues { (_, investor) ->
                investor.copy(cash = investor.cash + (investor.holdings[firm.id] ?: 0L) * perShare)
            },
            career = career.copy(contacts = career.contacts.map {
                it.copy(cashCents = Math.addExact(it.cashCents, Math.multiplyExact(owned[it.id] ?: 0L, centsPerShare)))
            })
        )
    }

    private fun managedCompany(state: SimulationState): FoundedCompany {
        val career = requireNotNull(state.career)
        val firm = requireNotNull(career.companies.firstOrNull { it.id == career.activeCompanyId })
        val roles = firm.charter.founders.firstOrNull { it.personId == CareerEngine.PLAYER_ID }?.roles.orEmpty()
        require(CompanyRole.CEO in roles || CompanyRole.CO_CEO in roles) { "Nur die Geschäftsführung kann Kapitalmaßnahmen beantragen." }
        return firm
    }
}

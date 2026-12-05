package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

/**
 * Strict Double-Entry Bookkeeping Engine (Doppelte Buchführung).
 * Enforces Soll == Haben on every JournalEntry and separates regular
 * economic operations from Editor/Sandbox interventions.
 */
object AccountingEngine {

    // Standard GAR Chart of Accounts (Kontenrahmen)
    const val ACC_CASH = "1000"             // Kasse & GAR-Liquidität (Aktiva)
    const val ACC_RECEIVABLES = "1200"      // Forderungen (Aktiva)
    const val ACC_INVENTORY = "1300"        // Rohstoff- & Warenlager (Aktiva)
    const val ACC_INVESTMENTS = "1400"      // Finanzanlagen & Beteiligungen (Aktiva)
    const val ACC_FLEET_FIXED = "1500"      // Flotte, Werften & Anlagevermögen (Aktiva)
    const val ACC_WIP_SHIPBUILDING = "1550" // Unfertige Anlagen / Werftanzahlungen (Aktiva)
    const val ACC_ACCUM_DEPR = "1590"       // Kumulierte Abschreibungen (Contra-Asset / Passiva-Logik)

    const val ACC_PAYABLES = "2000"         // Verbindlichkeiten aus L+L (Passiva)
    const val ACC_LOANS = "2100"            // Kredite & Anleihen (Passiva)
    const val ACC_PROVISIONS = "2200"       // Rückstellungen (Passiva)

    const val ACC_SHARE_CAPITAL = "3000"    // Gezeichnetes Kapital (Eigenkapital)
    const val ACC_RETAINED = "3100"         // Gewinnrücklagen / Bilanzgewinn (Eigenkapital)
    const val ACC_EDITOR_EQUITY = "3900"    // Protokollierte Editor-Kapitalkorrektur (Eigenkapital)

    const val ACC_REV_MILITARY = "4000"     // Erlöse Militär- & Senatsverträge (Ertrag)
    const val ACC_REV_TRADE = "4100"        // Erlöse Handel, Logistik & Leasing (Ertrag)
    const val ACC_REV_FINANCE = "4200"      // Finanzerträge, Dividenden & Zinsen (Ertrag)

    const val ACC_EXP_FLEET = "5000"        // Flottenunterhalt & Reparaturen (Aufwand)
    const val ACC_EXP_PERSONNEL = "5100"    // Personalaufwand (Aufwand)
    const val ACC_EXP_SHIPYARD = "5200"     // Werft- & Produktionsaufwand (Aufwand)
    const val ACC_EXP_DEPR = "5300"         // Abschreibungen (Aufwand)
    const val ACC_EXP_INTEREST = "5400"     // Zinsaufwand (Aufwand)
    const val ACC_EXP_TAX = "5500"          // Ertragssteuern (Aufwand)

    fun defaultChartOfAccounts(): Map<String, LedgerAccount> = listOf(
        LedgerAccount(ACC_CASH, "GAR-Liquidität & Bankkonten", AccountType.ASSET),
        LedgerAccount(ACC_RECEIVABLES, "Forderungen", AccountType.ASSET),
        LedgerAccount(ACC_INVENTORY, "Rohstoff- & Warenvorräte", AccountType.ASSET),
        LedgerAccount(ACC_INVESTMENTS, "Wertpapiere & Tochterbeteiligungen", AccountType.ASSET),
        LedgerAccount(ACC_FLEET_FIXED, "Flotte, Werften & Immobilien", AccountType.ASSET),
        LedgerAccount(ACC_WIP_SHIPBUILDING, "Unfertige Anlagen & Werftanzahlungen", AccountType.ASSET),
        LedgerAccount(ACC_ACCUM_DEPR, "Kumulierte Abschreibungen", AccountType.LIABILITY),
        LedgerAccount(ACC_PAYABLES, "Verbindlichkeiten", AccountType.LIABILITY),
        LedgerAccount(ACC_LOANS, "Kredite & Kriegsanleihen", AccountType.LIABILITY),
        LedgerAccount(ACC_PROVISIONS, "Rückstellungen", AccountType.LIABILITY),
        LedgerAccount(ACC_SHARE_CAPITAL, "Gezeichnetes Kapital (GAR)", AccountType.EQUITY),
        LedgerAccount(ACC_RETAINED, "Gewinnrücklagen", AccountType.EQUITY),
        LedgerAccount(ACC_EDITOR_EQUITY, "Editor-Korrekturkonto", AccountType.EQUITY),
        LedgerAccount(ACC_REV_MILITARY, "Erlöse Militär & Senatsverträge", AccountType.REVENUE),
        LedgerAccount(ACC_REV_TRADE, "Erlöse Handel & Leasing", AccountType.REVENUE),
        LedgerAccount(ACC_REV_FINANCE, "Finanz- & Dividendenerträge", AccountType.REVENUE),
        LedgerAccount(ACC_EXP_FLEET, "Flottenunterhalt & Reparaturen", AccountType.EXPENSE),
        LedgerAccount(ACC_EXP_PERSONNEL, "Personalaufwand", AccountType.EXPENSE),
        LedgerAccount(ACC_EXP_SHIPYARD, "Werft- & Produktionskosten", AccountType.EXPENSE),
        LedgerAccount(ACC_EXP_DEPR, "Abschreibungen", AccountType.EXPENSE),
        LedgerAccount(ACC_EXP_INTEREST, "Zinsaufwand", AccountType.EXPENSE),
        LedgerAccount(ACC_EXP_TAX, "Steueraufwand", AccountType.EXPENSE)
    ).associateBy { it.code }

    fun createOpeningGarState(
        initialCash: Double,
        initialFleetAndFixedAssets: Double,
        divisions: List<CorporateDivision>,
        dateFormatted: String,
        organizationId: String = "gar"
    ): GarCorporateState {
        val base = GarCorporateState(
            companyId = organizationId,
            treasuryCash = 0.0,
            divisions = divisions,
            ledgerAccounts = defaultChartOfAccounts()
        )
        val totalOpening = initialCash + initialFleetAndFixedAssets
        val openingEntry = JournalEntry(
            id = "je_open_0",
            dayIndex = 0L,
            dateFormatted = dateFormatted,
            descriptionDe = "Eröffnungsbilanz · ${organizationId.uppercase()}",
            categoryDe = "Eröffnung",
            lines = listOf(
                JournalLine(ACC_CASH, debit = initialCash),
                JournalLine(ACC_FLEET_FIXED, debit = initialFleetAndFixedAssets),
                JournalLine(ACC_SHARE_CAPITAL, credit = totalOpening)
            ),
            isEditorIntervention = false
        )
        val posted = postJournalEntry(base, openingEntry)
        return posted.copy(lastQuarterlyStatements = computeStatements(posted, 0L))
    }

    /**
     * Posts a strictly balanced journal entry to the GAR double-entry ledger.
     * Throws IllegalArgumentException if Soll != Haben.
     */
    fun postJournalEntry(gar: GarCorporateState, entry: JournalEntry): GarCorporateState {
        require(entry.isBalanced()) {
            "Buchungssatz nicht ausgeglichen: Soll=${entry.totalDebit}, Haben=${entry.totalCredit} (${entry.descriptionDe})"
        }
        val accounts = gar.ledgerAccounts.toMutableMap()
        var newCash = gar.treasuryCash
        var opCf = gar.operatingCashFlowAccumulator
        var invCf = gar.investingCashFlowAccumulator
        var finCf = gar.financingCashFlowAccumulator

        for (line in entry.lines) {
            val acc = accounts[line.accountCode]
                ?: defaultChartOfAccounts()[line.accountCode]
                ?: throw IllegalArgumentException("Unbekanntes Sachkonto: ${line.accountCode}")
            val delta = when (acc.type) {
                AccountType.ASSET, AccountType.EXPENSE -> line.debit - line.credit
                AccountType.LIABILITY, AccountType.EQUITY, AccountType.REVENUE -> line.credit - line.debit
            }
            accounts[line.accountCode] = acc.copy(balance = acc.balance + delta)

            if (line.accountCode == ACC_CASH) {
                val cashDelta = line.debit - line.credit
                newCash += cashDelta
                when (entry.categoryDe) {
                    "Investition", "Schiffbau", "Werft" -> invCf += cashDelta
                    "Finanzierung", "Kredit", "Kapitalerhöhung", "Dividende", "Aktienrückkauf" -> finCf += cashDelta
                    else -> opCf += cashDelta
                }
            }
        }

        val updatedEntries = (gar.journalEntries + entry).takeLast(1_500)
        return gar.copy(
            treasuryCash = newCash,
            ledgerAccounts = accounts,
            journalEntries = updatedEntries,
            operatingCashFlowAccumulator = opCf,
            investingCashFlowAccumulator = invCf,
            financingCashFlowAccumulator = finCf
        )
    }

    fun postSimple(
        state: SimulationState,
        debitAccount: String,
        creditAccount: String,
        amount: Double,
        descriptionDe: String,
        categoryDe: String,
        isEditorIntervention: Boolean = false
    ): SimulationState {
        if (amount <= 0.0001) return state
        val (jeId, nextCounter) = state.nextId("je")
        val entry = JournalEntry(
            id = jeId,
            dayIndex = state.date.totalDaysElapsed,
            dateFormatted = state.date.formatGerman(),
            descriptionDe = descriptionDe,
            categoryDe = categoryDe,
            lines = listOf(
                JournalLine(debitAccount, debit = amount),
                JournalLine(creditAccount, credit = amount)
            ),
            isEditorIntervention = isEditorIntervention
        )
        val updatedGar = postJournalEntry(state.gar, entry)
        val garComp = state.companies[state.gar.companyId]?.copy(cash = updatedGar.treasuryCash)
        val updatedCompanies = if (garComp != null) state.companies + (garComp.id to garComp) else state.companies
        return state.copy(
            nextIdCounter = nextCounter,
            gar = updatedGar,
            companies = updatedCompanies
        )
    }

    fun computeStatements(gar: GarCorporateState, dayIndex: Long): FinancialStatements {
        fun bal(code: String): Double = gar.ledgerAccounts[code]?.balance ?: 0.0

        val cash = bal(ACC_CASH)
        val ar = bal(ACC_RECEIVABLES)
        val inv = bal(ACC_INVENTORY)
        val finInv = bal(ACC_INVESTMENTS)
        val fixed = bal(ACC_FLEET_FIXED) + bal(ACC_WIP_SHIPBUILDING)
        val accumDepr = bal(ACC_ACCUM_DEPR)
        val totalAssets = cash + ar + inv + finInv + (fixed - accumDepr)

        val ap = bal(ACC_PAYABLES)
        val loans = bal(ACC_LOANS)
        val prov = bal(ACC_PROVISIONS)
        val totalLiab = ap + loans + prov

        val revMil = bal(ACC_REV_MILITARY)
        val revTrade = bal(ACC_REV_TRADE)
        val revFin = bal(ACC_REV_FINANCE)
        val totalRev = revMil + revTrade + revFin

        val expFleet = bal(ACC_EXP_FLEET)
        val expPers = bal(ACC_EXP_PERSONNEL)
        val expYard = bal(ACC_EXP_SHIPYARD)
        val expDepr = bal(ACC_EXP_DEPR)
        val expInt = bal(ACC_EXP_INTEREST)
        val expTax = bal(ACC_EXP_TAX)
        val totalExp = expFleet + expPers + expYard + expDepr + expInt + expTax
        val netIncome = totalRev - totalExp

        val shareCap = bal(ACC_SHARE_CAPITAL) + bal(ACC_EDITOR_EQUITY)
        val retained = bal(ACC_RETAINED) + netIncome
        val totalEquity = shareCap + retained

        return FinancialStatements(
            dayIndex = dayIndex,
            cashAndEquivalents = cash,
            accountsReceivable = ar,
            inventoryValue = inv,
            financialInvestments = finInv,
            fleetAndFixedAssets = fixed,
            accumulatedDepreciation = accumDepr,
            totalAssets = totalAssets,
            accountsPayable = ap,
            loansAndBondsPayable = loans,
            provisions = prov,
            totalLiabilities = totalLiab,
            shareCapital = shareCap,
            retainedEarnings = retained,
            totalEquity = totalEquity,
            militaryContractsRevenue = revMil,
            tradeAndLogisticsRevenue = revTrade,
            financialAndDividendRevenue = revFin,
            totalRevenue = totalRev,
            fleetUpkeepExpense = expFleet,
            personnelExpense = expPers,
            shipyardAndProductionExpense = expYard,
            depreciationExpense = expDepr,
            interestExpense = expInt,
            taxExpense = expTax,
            totalExpenses = totalExp,
            netIncome = netIncome,
            operatingCashFlow = gar.operatingCashFlowAccumulator,
            investingCashFlow = gar.investingCashFlowAccumulator,
            financingCashFlow = gar.financingCashFlowAccumulator
        )
    }

    /**
     * Verifies the fundamental accounting equation: Assets == Liabilities + Equity.
     */
    fun verifyBalanceSheetInvariant(gar: GarCorporateState, tolerance: Double = 1.0): Boolean {
        val st = computeStatements(gar, 0L)
        return kotlin.math.abs(st.totalAssets - (st.totalLiabilities + st.totalEquity)) <= tolerance
    }

    /**
     * Quarterly depreciation, tax provision, and statement snapshot.
     */
    fun runQuarterlyClose(state: SimulationState): SimulationState {
        var s = state
        val fixedGross = s.gar.ledgerAccounts[ACC_FLEET_FIXED]?.balance ?: 0.0
        val accumDepr = s.gar.ledgerAccounts[ACC_ACCUM_DEPR]?.balance ?: 0.0
        val depreciable = (fixedGross - accumDepr).coerceAtLeast(0.0)
        val quarterlyDepr = depreciable * 0.015 // 6% annual depreciation

        if (quarterlyDepr > 1.0) {
            s = postSimple(
                s,
                debitAccount = ACC_EXP_DEPR,
                creditAccount = ACC_ACCUM_DEPR,
                amount = quarterlyDepr,
                descriptionDe = "Quartalsabschreibung Flotte & Anlagevermögen",
                categoryDe = "Abschreibung"
            )
        }

        val preTax = computeStatements(s.gar, s.date.totalDaysElapsed)
        if (preTax.netIncome > 0.0) {
            val tax = preTax.netIncome * s.gar.taxRate
            if (tax > 1.0 && s.gar.treasuryCash >= tax) {
                s = postSimple(
                    s,
                    debitAccount = ACC_EXP_TAX,
                    creditAccount = ACC_CASH,
                    amount = tax,
                    descriptionDe = "Quartalssteuerzahlung an den Republikanischen Fiskus (${(s.gar.taxRate * 100).toInt()}%)",
                    categoryDe = "Steuern"
                )
            }
        }

        val finalSt = computeStatements(s.gar, s.date.totalDaysElapsed)
        val garComp = s.companies[s.gar.companyId]?.copy(
            cash = s.gar.treasuryCash,
            totalAssets = finalSt.totalAssets,
            totalDebt = finalSt.totalLiabilities,
            quarterlyRevenue = finalSt.totalRevenue,
            quarterlyExpenses = finalSt.totalExpenses,
            quarterlyNetIncome = finalSt.netIncome
        )
        val updatedCompanies = if (garComp != null) s.companies + (garComp.id to garComp) else s.companies

        return s.copy(
            gar = s.gar.copy(lastQuarterlyStatements = finalSt),
            companies = updatedCompanies
        )
    }
}

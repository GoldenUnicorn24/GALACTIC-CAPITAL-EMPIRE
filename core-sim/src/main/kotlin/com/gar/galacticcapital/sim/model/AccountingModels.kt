package com.gar.galacticcapital.sim.model

import kotlinx.serialization.Serializable

@Serializable
enum class AccountType(val labelDe: String) {
    ASSET("Aktiva"),
    LIABILITY("Passiva / Verbindlichkeiten"),
    EQUITY("Eigenkapital"),
    REVENUE("Erträge"),
    EXPENSE("Aufwendungen")
}

@Serializable
data class LedgerAccount(
    val code: String,
    val nameDe: String,
    val type: AccountType,
    val balance: Double = 0.0
)

@Serializable
data class JournalLine(
    val accountCode: String,
    val debit: Double = 0.0,
    val credit: Double = 0.0
)

@Serializable
data class JournalEntry(
    val id: String,
    val dayIndex: Long,
    val dateFormatted: String,
    val descriptionDe: String,
    val categoryDe: String,
    val lines: List<JournalLine>,
    val isEditorIntervention: Boolean = false
) {
    val totalDebit: Double get() = lines.sumOf { it.debit }
    val totalCredit: Double get() = lines.sumOf { it.credit }
    fun isBalanced(tolerance: Double = 0.01): Boolean =
        kotlin.math.abs(totalDebit - totalCredit) <= tolerance
}

@Serializable
data class FinancialStatements(
    val dayIndex: Long,
    val cashAndEquivalents: Double,
    val accountsReceivable: Double,
    val inventoryValue: Double,
    val financialInvestments: Double,
    val fleetAndFixedAssets: Double,
    val accumulatedDepreciation: Double,
    val totalAssets: Double,
    val accountsPayable: Double,
    val loansAndBondsPayable: Double,
    val provisions: Double,
    val totalLiabilities: Double,
    val shareCapital: Double,
    val retainedEarnings: Double,
    val totalEquity: Double,
    val militaryContractsRevenue: Double,
    val tradeAndLogisticsRevenue: Double,
    val financialAndDividendRevenue: Double,
    val totalRevenue: Double,
    val fleetUpkeepExpense: Double,
    val personnelExpense: Double,
    val shipyardAndProductionExpense: Double,
    val depreciationExpense: Double,
    val interestExpense: Double,
    val taxExpense: Double,
    val totalExpenses: Double,
    val netIncome: Double,
    val operatingCashFlow: Double,
    val investingCashFlow: Double,
    val financingCashFlow: Double
)

@Serializable
enum class DivisionId(val displayName: String, val roleDe: String) {
    GAR_NAVY("GAR Navy", "Raumflotte & Raumhoheit"),
    GAR_GROUND("GAR Ground Forces", "Bodentruppen, Kloneinheiten & Artillerie"),
    GAR_LOGISTICS("GAR Logistics", "Nachschub, Konvois & Lagerhäuser"),
    GAR_INDUSTRIES("GAR Industries", "Werften, Rüstungsproduktion & Fabriken"),
    GAR_CAPITAL("GAR Capital", "Beteiligungen, M&A & Treasury"),
    GAR_RESEARCH("GAR Research", "Waffen-, Antriebs- & Schildforschung"),
    GAR_INTELLIGENCE("GAR Intelligence", "Aufklärung, Spionage & Marktanalyse"),
    GAR_TRADING("GAR Trading", "Rohstoffhandel & Wertpapierhandel"),
    GAR_INFRASTRUCTURE("GAR Infrastructure", "Stützpunkte, Raumstationen & Hyperraumknoten")
}

@Serializable
data class CorporateDivision(
    val id: DivisionId,
    val allocatedBudget: Double,
    val spentThisQuarter: Double = 0.0,
    val revenueThisQuarter: Double = 0.0,
    val assetValue: Double = 0.0,
    val personnelCount: Long = 10_000L,
    val efficiencyRating: Double = 0.85
)

@Serializable
data class GarCorporateState(
    val companyId: String = "gar",
    val treasuryCash: Double = 20_000_000.0,
    val treasuryHoldings: Map<String, StockHolding> = emptyMap(),
    val divisions: List<CorporateDivision> = emptyList(),
    val subsidiaryCompanyIds: List<String> = emptyList(),
    val ledgerAccounts: Map<String, LedgerAccount> = emptyMap(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val lastQuarterlyStatements: FinancialStatements? = null,
    val operatingCashFlowAccumulator: Double = 0.0,
    val investingCashFlowAccumulator: Double = 0.0,
    val financingCashFlowAccumulator: Double = 0.0,
    val taxRate: Double = 0.18
)

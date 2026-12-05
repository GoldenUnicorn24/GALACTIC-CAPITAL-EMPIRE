package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

object PoliticsNewsEngine {

    /**
     * Player publishes a custom report, press release, annual report, rumor, etc.
     * AI evaluates content keywords, visibility, and GAR fundamentals to compute
     * credibility and genuine market impact.
     */
    fun publishPlayerReport(
        state: SimulationState,
        titleDe: String,
        bodyDe: String,
        category: NewsCategory,
        visibility: VisibilityLevel,
        affectedCompanyIds: List<String>
    ): SimulationState {
        if (titleDe.isBlank()) return state
        val lower = "$titleDe $bodyDe".lowercase()

        val positiveWords = listOf("gewinn", "wachstum", "sieg", "auftrag", "dividende", "expansion", "stabil", "erfolg", "rekord", "frieden", "bündnis")
        val negativeWords = listOf("verlust", "krise", "warnung", "angriff", "skandal", "embargo", "rückgang", "insolvenz", "blockade", "gefahr", "sanktion")
        val posHits = positiveWords.count { lower.contains(it) }
        val negHits = negativeWords.count { lower.contains(it) }

        val rawSentiment = ((posHits - negHits) * 0.08).coerceIn(-0.45, 0.45)
        val credibility = when (category) {
            NewsCategory.ANNUAL_REPORT, NewsCategory.QUARTERLY_REPORT, NewsCategory.BUSINESS_REPORT -> 0.92
            NewsCategory.AD_HOC, NewsCategory.PRESS_RELEASE, NewsCategory.INVESTOR_NOTICE -> 0.85
            NewsCategory.BATTLE_REPORT, NewsCategory.FLEET_REPORT -> 0.88
            NewsCategory.RUMOR -> 0.42
            else -> 0.78
        }

        val effectiveSentiment = if (visibility == VisibilityLevel.PUBLIC) rawSentiment * credibility else 0.0
        val aiEval = when {
            visibility != VisibilityLevel.PUBLIC -> "Interne/vertrauliche Klassifizierung (${visibility.labelDe}) – keine direkte Börsenreaktion."
            effectiveSentiment > 0.05 -> "Positives Marktsignal (Glaubwürdigkeit ${(credibility * 100).toInt()}%) – KI-Investoren erhöhen Kaufbereitschaft."
            effectiveSentiment < -0.05 -> "Negatives Marktsignal (Glaubwürdigkeit ${(credibility * 100).toInt()}%) – KI-Investoren reduzieren Risiken."
            else -> "Neutraler Informationsgehalt – stabile Markterwartung."
        }

        val targets = affectedCompanyIds.ifEmpty { listOf("gar") }
        val (newsId, nextC) = state.nextId("news")
        val article = NewsArticle(
            id = newsId,
            dayIndex = state.date.totalDaysElapsed,
            dateFormatted = state.date.formatGerman(),
            titleDe = titleDe,
            bodyDe = bodyDe,
            category = category,
            visibility = visibility,
            authorName = state.personal.commanderName,
            isPlayerAuthored = true,
            affectedCompanyIds = targets,
            sentimentImpact = effectiveSentiment,
            credibilityScore = credibility,
            aiEvaluationDe = aiEval
        )

        var s = state.copy(
            nextIdCounter = nextC,
            news = (listOf(article) + state.news).take(300)
        )

        // Immediate investor trust & organic market order reaction for public reports
        if (visibility == VisibilityLevel.PUBLIC && effectiveSentiment != 0.0) {
            s = s.copy(
                retailPool = s.retailPool.copy(
                    aggregateSentiment = (s.retailPool.aggregateSentiment + effectiveSentiment * 0.12).coerceIn(0.10, 0.95)
                ),
                aiInvestors = s.aiInvestors.mapValues { (_, inv) ->
                    inv.copy(trustInPlayer = (inv.trustInPlayer + effectiveSentiment * 0.06).coerceIn(0.05, 0.99))
                }
            )
            for (cid in targets.take(3)) {
                s = InvestorAiEngine.reactToCompanyEvent(s, cid, sentimentDelta = effectiveSentiment)
            }
        }
        return s
    }

    /**
     * Player proposes a bill in the Galactic Senate.
     */
    fun proposeSenateBill(
        state: SimulationState,
        titleDe: String,
        descriptionDe: String,
        categoryDe: String,
        warCreditAmount: Double = 0.0,
        taxRateDelta: Double = 0.0,
        stabilityDelta: Double = 0.02
    ): SimulationState {
        if (titleDe.isBlank()) return state
        val (billId, nextC) = state.nextId("bill")
        val bill = SenateBill(
            id = billId,
            titleDe = titleDe,
            descriptionDe = descriptionDe,
            proposerName = state.personal.commanderName,
            categoryDe = categoryDe,
            votingDay = state.date.totalDaysElapsed + 7L,
            warCreditAmount = warCreditAmount,
            taxRateDelta = taxRateDelta,
            republicStabilityDelta = stabilityDelta
        )
        return state.copy(nextIdCounter = nextC, senateBills = state.senateBills + bill)
    }

    /**
     * Player lobbies Senate factions to boost support for GAR (costs private or GAR political budget).
     */
    fun lobbySenate(state: SimulationState, budget: Double): SimulationState {
        if (budget <= 0.0 || state.gar.treasuryCash < budget) return state
        var s = AccountingEngine.postSimple(
            state,
            debitAccount = AccountingEngine.ACC_EXP_PERSONNEL,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = budget,
            descriptionDe = "Politische Öffentlichkeitsarbeit & Senatskonsultation",
            categoryDe = "Politik"
        )
        val boost = (budget / 25_000_000.0).coerceIn(0.01, 0.12)
        s = s.copy(
            senateApprovalForGar = (s.senateApprovalForGar + boost).coerceIn(0.10, 0.99),
            republicStability = (s.republicStability + boost * 0.4).coerceIn(0.10, 0.99),
            politicalFactions = s.politicalFactions.map { pf ->
                pf.copy(supportForGar = (pf.supportForGar + boost * 0.6).coerceIn(0.10, 0.99))
            }
        )
        return s
    }

    /**
     * Found a new GAR Subsidiary or Private Company and list it on an exchange.
     */
    fun foundNewCompany(
        state: SimulationState,
        name: String,
        ticker: String,
        sector: SectorType,
        exchangeId: ExchangeId,
        initialCapital: Double,
        isGarSubsidiary: Boolean,
        primaryColorHex: Long = 0xFF38BDF8
    ): SimulationState {
        if (name.isBlank() || ticker.isBlank() || initialCapital < 1_000_000.0) return state
        var s = state
        if (isGarSubsidiary) {
            if (s.gar.treasuryCash < initialCapital) return state
            s = AccountingEngine.postSimple(
                s,
                debitAccount = AccountingEngine.ACC_INVESTMENTS,
                creditAccount = AccountingEngine.ACC_CASH,
                amount = initialCapital,
                descriptionDe = "Gründung GAR-Tochtergesellschaft: $name ($ticker)",
                categoryDe = "Investition"
            )
        } else {
            if (s.personal.cash < initialCapital) return state
            s = s.copy(personal = s.personal.copy(cash = s.personal.cash - initialCapital))
        }

        val (cid, nextC) = s.nextId("comp")
        val shares = (initialCapital / 50.0).toLong().coerceAtLeast(20_000L)
        val newComp = Company(
            id = cid,
            ticker = ticker.uppercase().take(5),
            name = name,
            sector = sector,
            exchangeId = exchangeId,
            factionId = if (isGarSubsidiary) FactionId.GAR else FactionId.REPUBLIC,
            headquartersPlanetId = "coruscant",
            descriptionDe = "Neu gegründetes Unternehmen (${s.date.formatGerman()}) durch ${s.personal.commanderName}.",
            availableFromYear = s.date.year,
            isAltTimeline = true,
            isListed = true,
            isGarSubsidiary = isGarSubsidiary,
            parentCompanyId = if (isGarSubsidiary) "gar" else null,
            logoAssetKey = "logo_custom",
            customLogoPrimaryHex = primaryColorHex,
            totalShares = shares,
            freeFloatShares = (shares * 0.25).toLong(),
            currentPrice = 50.0,
            previousClosePrice = 50.0,
            ipoPrice = 50.0,
            cash = initialCapital,
            totalAssets = initialCapital,
            totalDebt = 0.0,
            quarterlyRevenue = initialCapital * 0.14,
            quarterlyExpenses = initialCapital * 0.11,
            quarterlyNetIncome = initialCapital * 0.03,
            annualGrowthRate = 0.12,
            candles = listOf(Candle(s.date.totalDaysElapsed, 50.0, 50.5, 49.5, 50.0, 1_000L))
        )

        val ownerShares = (shares * 0.75).toLong()
        s = s.copy(
            nextIdCounter = nextC,
            companies = s.companies + (cid to newComp)
        )
        s = if (isGarSubsidiary) {
            s.copy(
                gar = s.gar.copy(
                    subsidiaryCompanyIds = s.gar.subsidiaryCompanyIds + cid,
                    treasuryHoldings = s.gar.treasuryHoldings + (cid to StockHolding(cid, ownerShares, 50.0))
                )
            )
        } else {
            s.copy(
                personal = s.personal.copy(
                    holdings = s.personal.holdings + (cid to StockHolding(cid, ownerShares, 50.0))
                )
            )
        }
        return s
    }

    /**
     * Daily politics & research tick: resolves Senate votes, advances research projects.
     */
    fun tickDailyPoliticsAndResearch(state: SimulationState): SimulationState {
        var s = state
        val day = s.date.totalDaysElapsed

        // 1. Resolve due Senate Bills
        val updatedBills = mutableListOf<SenateBill>()
        for (bill in s.senateBills) {
            if (bill.status == BillStatus.DEBATING && bill.votingDay <= day) {
                var votesFor = 0
                var votesAgainst = 0
                for (pf in s.politicalFactions) {
                    val supportProb = (pf.supportForGar * 0.6 + s.senateApprovalForGar * 0.4).coerceIn(0.1, 0.95)
                    val pfFor = (pf.seats * supportProb).toInt()
                    votesFor += pfFor
                    votesAgainst += (pf.seats - pfFor)
                }
                val passed = votesFor > votesAgainst
                val resolved = bill.copy(
                    votesFor = votesFor,
                    votesAgainst = votesAgainst,
                    status = if (passed) BillStatus.PASSED else BillStatus.REJECTED
                )
                updatedBills += resolved

                if (passed) {
                    if (bill.warCreditAmount > 0.0) {
                        s = AccountingEngine.postSimple(
                            s,
                            debitAccount = AccountingEngine.ACC_CASH,
                            creditAccount = AccountingEngine.ACC_LOANS,
                            amount = bill.warCreditAmount,
                            descriptionDe = "Senats-Kriegskredit ausgezahlt: ${bill.titleDe}",
                            categoryDe = "Kredit"
                        )
                    }
                    s = s.copy(
                        republicStability = (s.republicStability + bill.republicStabilityDelta).coerceIn(0.10, 0.99),
                        gar = s.gar.copy(taxRate = (s.gar.taxRate + bill.taxRateDelta).coerceIn(0.05, 0.40))
                    )
                }
                val (chrId, nextC) = s.nextId("chr")
                val chr = ChronicleEvent(
                    id = chrId,
                    dayIndex = day,
                    dateFormatted = s.date.formatGerman(),
                    categoryDe = "Senat",
                    headlineDe = "${bill.titleDe}: ${resolved.status.labelDe}",
                    detailDe = "Abstimmungsergebnis im Galaktischen Senat: $votesFor Ja / $votesAgainst Nein."
                )
                s = s.copy(nextIdCounter = nextC, chronicle = (s.chronicle + chr).takeLast(500))
            } else {
                updatedBills += bill
            }
        }
        s = s.copy(senateBills = updatedBills)

        // 2. Progress active Research Projects
        val updatedResearch = s.researchProjects.map { rp ->
            if (rp.isStarted && !rp.isCompleted) {
                val nextProg = rp.daysProgress + 1
                if (nextProg >= rp.daysTotal) {
                    rp.copy(daysProgress = rp.daysTotal, isCompleted = true)
                } else rp.copy(daysProgress = nextProg)
            } else rp
        }
        s = s.copy(researchProjects = updatedResearch)

        return s
    }

    fun startResearchProject(state: SimulationState, projectId: String): SimulationState {
        val proj = state.researchProjects.find { it.id == projectId && !it.isStarted && !it.isCompleted } ?: return state
        if (state.gar.treasuryCash < proj.costCredits) return state
        var s = AccountingEngine.postSimple(
            state,
            debitAccount = AccountingEngine.ACC_EXP_SHIPYARD,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = proj.costCredits,
            descriptionDe = "Forschungsprojekt gestartet: ${proj.nameDe}",
            categoryDe = "Forschung"
        )
        return s.copy(
            researchProjects = s.researchProjects.map { if (it.id == projectId) it.copy(isStarted = true) else it }
        )
    }
}

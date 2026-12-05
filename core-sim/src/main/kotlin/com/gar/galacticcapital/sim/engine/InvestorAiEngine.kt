package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*

/**
 * Simulates 105+ individual AI major investors + scalable retail investor pool.
 * Investors evaluate company fundamentals, recent news sentiment, military outcomes,
 * and place real Buy/Sell orders into the MatchingEngine. Also drives AGMs, voting,
 * dividend demands, and hostile takeover alerts.
 */
object InvestorAiEngine {

    fun tickAiInvestors(state: SimulationState): SimulationState {
        var s = state
        val day = s.date.totalDaysElapsed
        val listedCompanies = s.companies.values.filter { it.isListed && !it.isBankrupt }
        if (listedCompanies.isEmpty()) return s

        // Aggregate recent news sentiment per company (last 5 days)
        val newsBoost = mutableMapOf<String, Double>()
        s.news.filter { day - it.dayIndex <= 5L && it.visibility == VisibilityLevel.PUBLIC }.forEach { article ->
            val weighted = article.sentimentImpact * article.credibilityScore
            article.affectedCompanyIds.forEach { cid ->
                newsBoost[cid] = (newsBoost[cid] ?: 0.0) + weighted
            }
        }

        // Rotate active subset of AI investors each day for fast, realistic order flow
        val allInvestors = s.aiInvestors.values.toList()
        val activeCount = 24.coerceAtMost(allInvestors.size)
        val startIdx = ((day * 17) % allInvestors.size).toInt()

        for (i in 0 until activeCount) {
            val inv = allInvestors[(startIdx + i) % allInvestors.size]
            val targetCompany = selectTargetCompany(inv, listedCompanies, s.rng)
            val sentiment = newsBoost[targetCompany.id] ?: 0.0
            val fairValue = computeFundamentalFairValue(targetCompany)
            val valuationRatio = fairValue / targetCompany.currentPrice.coerceAtLeast(1.0)

            val momentum = if (targetCompany.candles.size >= 5) {
                val old = targetCompany.candles[targetCompany.candles.size - 5].close
                (targetCompany.currentPrice - old) / old.coerceAtLeast(1.0)
            } else 0.0

            val signal = when (inv.strategy) {
                InvestorStrategy.VALUE -> (valuationRatio - 1.0) * 1.4 + sentiment * 0.4
                InvestorStrategy.GROWTH -> targetCompany.annualGrowthRate * 2.0 + momentum + sentiment * 0.6
                InvestorStrategy.MOMENTUM -> momentum * 2.5 + sentiment * 0.8
                InvestorStrategy.DIVIDEND -> (targetCompany.dividendYieldAnnual - 0.02) * 10.0 + (valuationRatio - 1.0) * 0.6
                InvestorStrategy.DEFENSE_HAWK -> {
                    val defBonus = if (targetCompany.sector == SectorType.DEFENSE || targetCompany.sector == SectorType.SHIPBUILDING || targetCompany.sector == SectorType.WEAPONS) 0.14 else -0.02
                    defBonus + sentiment * 0.7 + (valuationRatio - 1.0) * 0.5
                }
                InvestorStrategy.SHORT_SELLER -> -momentum * 1.2 - (valuationRatio - 1.0) * 1.2 + sentiment * 0.5
                InvestorStrategy.ACTIVIST, InvestorStrategy.SOVEREIGN -> (valuationRatio - 1.0) + sentiment * 0.5 + (inv.trustInPlayer - 0.5) * 0.2
            } + s.rng.nextGaussian() * 0.035

            if (signal > 0.04 && inv.cash > targetCompany.currentPrice * 200.0) {
                val budget = (inv.cash * (0.02 + inv.riskAppetite * 0.04)).coerceAtMost(2_500_000.0)
                val qty = (budget / targetCompany.currentPrice).toLong().coerceIn(50L, 6_000L)
                val limitPrice = targetCompany.currentPrice * (1.0 + (signal * 0.06).coerceIn(0.002, 0.025))
                s = MatchingEngine.submitOrder(
                    s,
                    companyId = targetCompany.id,
                    ownerId = inv.id,
                    ownerType = OrderOwnerType.AI_INVESTOR,
                    side = OrderSide.BUY,
                    type = OrderType.LIMIT,
                    quantity = qty,
                    limitPrice = limitPrice
                )
            } else if (signal < -0.04) {
                val held = inv.holdings[targetCompany.id] ?: 0L
                if (held > 100L) {
                    val qty = (held * (0.10 + inv.riskAppetite * 0.15)).toLong().coerceIn(50L, held)
                    val limitPrice = (targetCompany.currentPrice * (1.0 + (signal * 0.06).coerceIn(-0.025, -0.002))).coerceAtLeast(0.5)
                    s = MatchingEngine.submitOrder(
                        s,
                        companyId = targetCompany.id,
                        ownerId = inv.id,
                        ownerType = OrderOwnerType.AI_INVESTOR,
                        side = OrderSide.SELL,
                        type = OrderType.LIMIT,
                        quantity = qty,
                        limitPrice = limitPrice
                    )
                }
            }
        }

        // Scalable Retail Investor Pool order flow across 12 companies per day
        val retailSentimentBias = (s.retailPool.aggregateSentiment - 0.50) * 0.08
        for (k in 0 until 12) {
            val comp = listedCompanies[((day * 11 + k * 7) % listedCompanies.size).toInt()]
            val newsS = newsBoost[comp.id] ?: 0.0
            val fair = computeFundamentalFairValue(comp)
            val fundPull = ((fair - comp.currentPrice) / comp.currentPrice.coerceAtLeast(1.0)).coerceIn(-0.04, 0.04)
            val netSignal = retailSentimentBias + newsS * 0.15 + fundPull + s.rng.nextGaussian() * 0.015
            val qty = (120L + s.rng.nextInt(900)).toLong()
            if (netSignal > 0.005) {
                s = MatchingEngine.submitOrder(s, comp.id, "retail_pool", OrderOwnerType.RETAIL_POOL, OrderSide.BUY, OrderType.MARKET, qty)
            } else if (netSignal < -0.005) {
                s = MatchingEngine.submitOrder(s, comp.id, "retail_pool", OrderOwnerType.RETAIL_POOL, OrderSide.SELL, OrderType.MARKET, qty)
            }
        }

        // Autonomous Corporate Fundamentals Evolution (every 30 days)
        if (day > 0L && day % 30L == 0L) {
            s = evolveAutonomousCorporations(s)
        }

        // Trigger Shareholder Meeting (Hauptversammlung) every 60 days
        if (day > 0L && day % 60L == 0L) {
            s = scheduleShareholderMeeting(s)
        }

        return s
    }

    private fun selectTargetCompany(inv: AiInvestor, companies: List<Company>, rng: DeterministicRng): Company {
        // 30% chance to focus on GAR or defense/shipbuilding
        if (rng.nextDouble() < 0.25) {
            val preferred = companies.filter {
                it.id == "gar" || it.sector == SectorType.SHIPBUILDING || it.sector == SectorType.DEFENSE || it.factionId == inv.factionId
            }
            if (preferred.isNotEmpty()) return preferred[rng.nextInt(preferred.size)]
        }
        return companies[rng.nextInt(companies.size)]
    }

    private fun computeFundamentalFairValue(c: Company): Double {
        val annualEarnings = c.quarterlyNetIncome * 4.0
        val targetPe = (11.0 + c.annualGrowthRate * 35.0 + c.reputation * 4.0).coerceIn(6.0, 28.0)
        val earningsValue = (annualEarnings * targetPe).coerceAtLeast(c.bookValue * 0.7)
        val backlogBonus = c.contractBacklog * 0.35
        return ((earningsValue + backlogBonus) / c.totalShares.coerceAtLeast(1L)).coerceAtLeast(1.0)
    }

    private fun evolveAutonomousCorporations(state: SimulationState): SimulationState {
        val updated = state.companies.mapValues { (id, c) ->
            if (id == state.gar.companyId || !c.isListed || c.isBankrupt) c
            else {
                val monthlyGrowth = (c.annualGrowthRate / 12.0) + state.rng.nextGaussian() * 0.012
                val newRev = (c.quarterlyRevenue * (1.0 + monthlyGrowth)).coerceAtLeast(100_000.0)
                val newExp = (c.quarterlyExpenses * (1.0 + monthlyGrowth * 0.85)).coerceAtLeast(80_000.0)
                val newNet = newRev - newExp
                val newCash = c.cash + newNet * 0.25
                val bankrupt = newCash < -c.totalAssets * 0.35
                c.copy(
                    cash = newCash,
                    quarterlyRevenue = newRev,
                    quarterlyExpenses = newExp,
                    quarterlyNetIncome = newNet,
                    totalAssets = (c.totalAssets + newNet * 0.25).coerceAtLeast(1_000_000.0),
                    isBankrupt = bankrupt
                )
            }
        }
        return state.copy(companies = updated)
    }

    private fun scheduleShareholderMeeting(state: SimulationState): SimulationState {
        val activist = state.aiInvestors.values.firstOrNull { it.strategy == InvestorStrategy.ACTIVIST || it.strategy == InvestorStrategy.DIVIDEND }
            ?: return state
        val (agmId, c1) = state.nextId("agm")
        val (msgId, c2) = state.copy(nextIdCounter = c1).nextId("imsg")
        val meeting = ShareholderMeeting(
            id = agmId,
            companyId = "gar",
            companyName = "Grand Army of the Republic",
            scheduledDay = state.date.totalDaysElapsed + 10L,
            resolutionTitleDe = "Antrag auf Sonderdividende (1,50 Cr/Aktie) & Transparenzbericht",
            resolutionType = "DIVIDEND_HIKE",
            requestedByInvestorName = activist.name
        )
        val msg = InvestorMessage(
            id = msgId,
            investorId = activist.id,
            investorName = activist.name,
            dayIndex = state.date.totalDaysElapsed,
            dateFormatted = state.date.formatGerman(),
            subjectDe = "Einberufung einer GAR-Hauptversammlung",
            bodyDe = "Im Namen institutioneller GAR-Aktionäre beantragen wir eine Abstimmung über eine Ausschüttung von 1,50 Credits je Aktie.",
            demandType = "DIVIDEND"
        )
        return state.copy(
            nextIdCounter = c2,
            shareholderMeetings = (state.shareholderMeetings + meeting).takeLast(20),
            investorMessages = (state.investorMessages + msg).takeLast(40)
        )
    }

    fun voteOnShareholderMeeting(state: SimulationState, meetingId: String, voteFor: Boolean): SimulationState {
        val meeting = state.shareholderMeetings.find { it.id == meetingId && !it.isConcluded } ?: return state
        val gar = state.garCompany() ?: return state
        val playerShares = state.personal.holdings["gar"]?.shares ?: 0L
        val freeFloat = (gar.totalShares - playerShares).coerceAtLeast(0L)
        val aiFor = (freeFloat * 0.62).toLong()
        val aiAgainst = freeFloat - aiFor

        val totalFor = aiFor + if (voteFor) playerShares else 0L
        val totalAgainst = aiAgainst + if (!voteFor) playerShares else 0L
        val passed = totalFor > totalAgainst

        var s = state.copy(
            shareholderMeetings = state.shareholderMeetings.map {
                if (it.id == meetingId) it.copy(
                    votesForShares = totalFor,
                    votesAgainstShares = totalAgainst,
                    playerVoted = true,
                    isConcluded = true,
                    outcomeDe = if (passed) "Angenommen (${(totalFor * 100 / gar.totalShares.coerceAtLeast(1L))}%)" else "Abgelehnt"
                ) else it
            }
        )
        if (passed && meeting.resolutionType == "DIVIDEND_HIKE") {
            s = MatchingEngine.executeGarDividend(s, 1.50)
        }
        return s
    }
}

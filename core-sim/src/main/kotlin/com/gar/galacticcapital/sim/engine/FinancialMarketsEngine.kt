package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*
import kotlin.math.max
import kotlin.math.sqrt

object FinancialMarketsEngine {

    // === BONDS ===
    fun buyBond(state: SimulationState, bondId: String, quantity: Long): SimulationState {
        if (quantity <= 0L) return state
        val bond = state.bonds[bondId] ?: return state
        if (bond.isDefaulted) return state
        val cost = bond.marketPrice * quantity
        if (state.personal.cash < cost) return state
        val existing = state.personal.bondPositions.find { it.bondId == bondId }
        val updatedPos = if (existing != null) {
            val totalQty = existing.quantity + quantity
            val avg = ((existing.quantity * existing.averagePrice) + cost) / totalQty
            state.personal.bondPositions.map { if (it.bondId == bondId) it.copy(quantity = totalQty, averagePrice = avg) else it }
        } else {
            state.personal.bondPositions + BondPosition(bondId, quantity, bond.marketPrice, state.date.totalDaysElapsed)
        }
        return state.copy(personal = state.personal.copy(cash = state.personal.cash - cost, bondPositions = updatedPos))
    }

    fun sellBond(state: SimulationState, bondId: String, quantity: Long): SimulationState {
        if (quantity <= 0L) return state
        val bond = state.bonds[bondId] ?: return state
        val existing = state.personal.bondPositions.find { it.bondId == bondId } ?: return state
        if (existing.quantity < quantity) return state
        val proceeds = bond.marketPrice * quantity
        val pnl = (bond.marketPrice - existing.averagePrice) * quantity
        val rem = existing.quantity - quantity
        val updatedPos = if (rem > 0L) {
            state.personal.bondPositions.map { if (it.bondId == bondId) it.copy(quantity = rem) else it }
        } else {
            state.personal.bondPositions.filterNot { it.bondId == bondId }
        }
        return state.copy(
            personal = state.personal.copy(
                cash = state.personal.cash + proceeds,
                bondPositions = updatedPos,
                realizedPnl = state.personal.realizedPnl + pnl
            )
        )
    }

    // === COMMODITIES ===
    fun tradeCommodity(
        state: SimulationState,
        type: CommodityType,
        units: Double,
        isBuy: Boolean,
        ownerType: OrderOwnerType
    ): SimulationState {
        if (ownerType !in setOf(OrderOwnerType.PLAYER_PRIVATE, OrderOwnerType.GAR_TREASURY) ||
            (ownerType == OrderOwnerType.GAR_TREASURY && state.commandOrganizationId != "gar")) return state
        if (!units.isFinite()) return state
        if (units <= 0.0) return state
        val market = state.commodities[type] ?: return state
        val value = units * market.galacticSpotPrice
        var s = state

        if (ownerType == OrderOwnerType.GAR_TREASURY) {
            if (isBuy) {
                if (s.gar.treasuryCash < value) return state
                s = AccountingEngine.postSimple(
                    s,
                    debitAccount = AccountingEngine.ACC_INVENTORY,
                    creditAccount = AccountingEngine.ACC_CASH,
                    amount = value,
                    descriptionDe = "GAR Rohstoffeinkauf: ${units.toInt()} ${type.unitDe} ${type.labelDe}",
                    categoryDe = "Rohstoffe"
                )
                val updatedMarket = market.copy(
                    garInventory = market.garInventory + units,
                    globalDemand = market.globalDemand + units * 2.0
                )
                s = s.copy(commodities = s.commodities + (type to updatedMarket))
            } else {
                if (market.garInventory < units) return state
                s = AccountingEngine.postSimple(
                    s,
                    debitAccount = AccountingEngine.ACC_CASH,
                    creditAccount = AccountingEngine.ACC_REV_TRADE,
                    amount = value,
                    descriptionDe = "GAR Rohstoffverkauf: ${units.toInt()} ${type.unitDe} ${type.labelDe}",
                    categoryDe = "Handel"
                )
                val updatedMarket = market.copy(
                    garInventory = market.garInventory - units,
                    globalSupply = market.globalSupply + units * 2.0
                )
                s = s.copy(commodities = s.commodities + (type to updatedMarket))
            }
        } else {
            if (isBuy) {
                if (s.personal.cash < value) return state
                val updatedMarket = market.copy(
                    privateInventory = market.privateInventory + units,
                    globalDemand = market.globalDemand + units * 1.5
                )
                s = s.copy(
                    personal = s.personal.copy(cash = s.personal.cash - value),
                    commodities = s.commodities + (type to updatedMarket)
                )
            } else {
                if (market.privateInventory < units) return state
                val updatedMarket = market.copy(
                    privateInventory = market.privateInventory - units,
                    globalSupply = market.globalSupply + units * 1.5
                )
                s = s.copy(
                    personal = s.personal.copy(cash = s.personal.cash + value),
                    commodities = s.commodities + (type to updatedMarket)
                )
            }
        }
        return s
    }

    // === OPTIONS ===
    fun calculateOptionPremium(spot: Double, strike: Double, daysToExpiry: Long, volatility: Double, kind: OptionKind): Double {
        val t = (daysToExpiry.coerceAtLeast(1L) / 360.0)
        val intrinsic = when (kind) {
            OptionKind.CALL -> max(0.0, spot - strike)
            OptionKind.PUT -> max(0.0, strike - spot)
        }
        val timeValue = spot * volatility * sqrt(t) * 0.42
        return (intrinsic + timeValue).coerceAtLeast(0.25)
    }

    fun buyOption(
        state: SimulationState,
        companyId: String,
        kind: OptionKind,
        strikePrice: Double,
        durationDays: Long,
        contracts: Long
    ): SimulationState {
        if (contracts <= 0L || durationDays <= 0L) return state
        val company = state.companies[companyId] ?: return state
        val premiumPerShare = calculateOptionPremium(company.currentPrice, strikePrice, durationDays, company.volatility * 6.0, kind)
        val totalPremium = premiumPerShare * contracts * 100.0
        if (state.personal.cash < totalPremium) return state

        val (optId, nextC) = state.nextId("opt")
        val pos = OptionPosition(
            id = optId,
            companyId = companyId,
            kind = kind,
            strikePrice = strikePrice,
            expiryDay = state.date.totalDaysElapsed + durationDays,
            contracts = contracts,
            premiumPaidPerShare = premiumPerShare,
            ownerType = OrderOwnerType.PLAYER_PRIVATE
        )
        return state.copy(
            nextIdCounter = nextC,
            personal = state.personal.copy(
                cash = state.personal.cash - totalPremium,
                optionPositions = state.personal.optionPositions + pos
            )
        )
    }

    fun exerciseOption(state: SimulationState, optionId: String): SimulationState {
        val pos = state.personal.optionPositions.find { it.id == optionId } ?: return state
        val company = state.companies[pos.companyId] ?: return state
        val intrinsicPerShare = when (pos.kind) {
            OptionKind.CALL -> max(0.0, company.currentPrice - pos.strikePrice)
            OptionKind.PUT -> max(0.0, pos.strikePrice - company.currentPrice)
        }
        val payout = intrinsicPerShare * pos.contracts * 100.0
        val costBasis = pos.premiumPaidPerShare * pos.contracts * 100.0
        return state.copy(
            personal = state.personal.copy(
                cash = state.personal.cash + payout,
                realizedPnl = state.personal.realizedPnl + (payout - costBasis),
                optionPositions = state.personal.optionPositions.filterNot { it.id == optionId }
            )
        )
    }

    // === FUTURES ===
    fun openFuture(
        state: SimulationState,
        commodity: CommodityType,
        side: OrderSide,
        units: Double,
        durationDays: Long
    ): SimulationState {
        if (units <= 0.0) return state
        val spot = state.commodities[commodity]?.galacticSpotPrice ?: commodity.basePrice
        val margin = units * spot * 0.20 // 20% initial margin
        if (state.personal.cash < margin) return state
        val (futId, nextC) = state.nextId("fut")
        val pos = FuturePosition(
            id = futId,
            commodity = commodity,
            side = side,
            units = units,
            entryPrice = spot,
            expiryDay = state.date.totalDaysElapsed + durationDays,
            marginLocked = margin,
            ownerType = OrderOwnerType.PLAYER_PRIVATE
        )
        return state.copy(
            nextIdCounter = nextC,
            personal = state.personal.copy(
                cash = state.personal.cash - margin,
                futurePositions = state.personal.futurePositions + pos
            )
        )
    }

    fun closeFuture(state: SimulationState, futureId: String): SimulationState {
        val pos = state.personal.futurePositions.find { it.id == futureId } ?: return state
        val spot = state.commodities[pos.commodity]?.galacticSpotPrice ?: pos.entryPrice
        val pnl = if (pos.side == OrderSide.BUY) (spot - pos.entryPrice) * pos.units else (pos.entryPrice - spot) * pos.units
        val returned = (pos.marginLocked + pnl).coerceAtLeast(0.0)
        return state.copy(
            personal = state.personal.copy(
                cash = state.personal.cash + returned,
                realizedPnl = state.personal.realizedPnl + pnl,
                futurePositions = state.personal.futurePositions.filterNot { it.id == futureId }
            )
        )
    }

    // === ETFs ===
    fun tradeEtf(state: SimulationState, etfId: String, units: Long, isBuy: Boolean): SimulationState {
        if (units <= 0L) return state
        val etf = state.etfs[etfId] ?: return state
        val value = units * etf.navPrice
        val held = state.personal.etfHoldings[etfId] ?: 0L
        return if (isBuy) {
            if (state.personal.cash < value) return state
            state.copy(
                personal = state.personal.copy(
                    cash = state.personal.cash - value,
                    etfHoldings = state.personal.etfHoldings + (etfId to (held + units))
                )
            )
        } else {
            if (held < units) return state
            val rem = held - units
            val newMap = if (rem > 0L) state.personal.etfHoldings + (etfId to rem) else state.personal.etfHoldings - etfId
            state.copy(
                personal = state.personal.copy(
                    cash = state.personal.cash + value,
                    etfHoldings = newMap
                )
            )
        }
    }

    // === CURRENCY / FX ===
    fun tradeCurrency(state: SimulationState, currencyCode: String, amountInForeign: Double, isBuy: Boolean): SimulationState {
        if (amountInForeign <= 0.0 || currencyCode == "CRED") return state
        val pair = state.currencies[currencyCode] ?: return state
        val creditValue = amountInForeign * pair.rateToRepublicCredit
        val held = state.personal.currencyBalances[currencyCode] ?: 0.0
        return if (isBuy) {
            if (state.personal.cash < creditValue) return state
            state.copy(
                personal = state.personal.copy(
                    cash = state.personal.cash - creditValue,
                    currencyBalances = state.personal.currencyBalances + (currencyCode to (held + amountInForeign))
                )
            )
        } else {
            if (held < amountInForeign) return state
            state.copy(
                personal = state.personal.copy(
                    cash = state.personal.cash + creditValue,
                    currencyBalances = state.personal.currencyBalances + (currencyCode to (held - amountInForeign))
                )
            )
        }
    }

    // === REAL ESTATE & SPACE STATIONS ===
    fun buyRealEstate(state: SimulationState, assetId: String, ownerType: OrderOwnerType): SimulationState {
        if (ownerType !in setOf(OrderOwnerType.PLAYER_PRIVATE, OrderOwnerType.GAR_TREASURY) ||
            (ownerType == OrderOwnerType.GAR_TREASURY && state.commandOrganizationId != "gar")) return state
        val asset = state.realEstate[assetId] ?: return state
        if (asset.ownerType != null) return state
        var s = state
        if (ownerType == OrderOwnerType.GAR_TREASURY) {
            if (s.gar.treasuryCash < asset.marketValue) return state
            s = AccountingEngine.postSimple(
                s,
                debitAccount = AccountingEngine.ACC_FLEET_FIXED,
                creditAccount = AccountingEngine.ACC_CASH,
                amount = asset.marketValue,
                descriptionDe = "GAR Immobilienerwerb: ${asset.name}",
                categoryDe = "Investition"
            )
            s = s.copy(realEstate = s.realEstate + (assetId to asset.copy(ownerType = OrderOwnerType.GAR_TREASURY)))
        } else {
            if (s.personal.cash < asset.marketValue) return state
            s = s.copy(
                personal = s.personal.copy(
                    cash = s.personal.cash - asset.marketValue,
                    realEstateIds = s.personal.realEstateIds + assetId
                ),
                realEstate = s.realEstate + (assetId to asset.copy(ownerType = OrderOwnerType.PLAYER_PRIVATE))
            )
        }
        return s
    }

    // === PRIVATE EQUITY ===
    fun investPrivateEquity(
        state: SimulationState,
        targetName: String,
        sector: SectorType,
        planetId: String,
        capital: Double
    ): SimulationState {
        if (capital < 500_000.0 || state.personal.cash < capital) return state
        val (peId, nextC) = state.nextId("pe")
        val deal = PrivateEquityDeal(
            id = peId,
            targetName = targetName,
            sector = sector,
            planetId = planetId,
            investedCapital = capital,
            ownershipPercent = (15.0 + (capital / 20_000_000.0) * 50.0).coerceAtMost(100.0),
            currentValuation = capital,
            annualCashYield = 0.08 + state.rng.nextDouble() * 0.06,
            acquiredDay = state.date.totalDaysElapsed,
            ownerType = OrderOwnerType.PLAYER_PRIVATE
        )
        return state.copy(
            nextIdCounter = nextC,
            personal = state.personal.copy(
                cash = state.personal.cash - capital,
                privateEquityStakes = state.personal.privateEquityStakes + deal
            )
        )
    }

    // === BANKING & INSURANCE ===
    fun foundBank(state: SimulationState, name: String, initialCapital: Double, ownerType: OrderOwnerType): SimulationState {
        if (ownerType !in setOf(OrderOwnerType.PLAYER_PRIVATE, OrderOwnerType.GAR_TREASURY) ||
            (ownerType == OrderOwnerType.GAR_TREASURY && state.commandOrganizationId != "gar")) return state
        if (!initialCapital.isFinite()) return state
        if (initialCapital < 2_000_000.0) return state
        var s = state
        if (ownerType == OrderOwnerType.GAR_TREASURY) {
            if (s.gar.treasuryCash < initialCapital) return state
            s = AccountingEngine.postSimple(
                s,
                debitAccount = AccountingEngine.ACC_INVESTMENTS,
                creditAccount = AccountingEngine.ACC_CASH,
                amount = initialCapital,
                descriptionDe = "Gründung GAR-Konzernbank: $name",
                categoryDe = "Investition"
            )
        } else {
            if (s.personal.cash < initialCapital) return state
            s = s.copy(personal = s.personal.copy(cash = s.personal.cash - initialCapital))
        }
        val (bankId, nextC) = s.nextId("bank")
        val bank = BankEntity(
            id = bankId,
            name = name,
            ownerType = ownerType,
            capitalReserve = initialCapital,
            customerDeposits = initialCapital * 2.5,
            baseInterestRate = s.baseCentralBankRate + 0.025,
            foundedDay = s.date.totalDaysElapsed
        )
        return s.copy(nextIdCounter = nextC, banks = s.banks + bank)
    }

    fun foundInsuranceCompany(state: SimulationState, name: String, reserveCapital: Double, ownerType: OrderOwnerType): SimulationState {
        if (ownerType !in setOf(OrderOwnerType.PLAYER_PRIVATE, OrderOwnerType.GAR_TREASURY) ||
            (ownerType == OrderOwnerType.GAR_TREASURY && state.commandOrganizationId != "gar")) return state
        if (!reserveCapital.isFinite()) return state
        if (reserveCapital < 1_500_000.0) return state
        var s = state
        if (ownerType == OrderOwnerType.GAR_TREASURY) {
            if (s.gar.treasuryCash < reserveCapital) return state
            s = AccountingEngine.postSimple(
                s,
                debitAccount = AccountingEngine.ACC_INVESTMENTS,
                creditAccount = AccountingEngine.ACC_CASH,
                amount = reserveCapital,
                descriptionDe = "Gründung GAR-Versicherungsgesellschaft: $name",
                categoryDe = "Investition"
            )
        } else {
            if (s.personal.cash < reserveCapital) return state
            s = s.copy(personal = s.personal.copy(cash = s.personal.cash - reserveCapital))
        }
        val (insId, nextC) = s.nextId("ins")
        val ins = InsuranceCompany(
            id = insId,
            name = name,
            ownerType = ownerType,
            reservePool = reserveCapital,
            foundedDay = s.date.totalDaysElapsed
        )
        return s.copy(nextIdCounter = nextC, insurers = s.insurers + ins)
    }

    fun takeLoan(
        state: SimulationState,
        lenderName: String,
        principal: Double,
        termDays: Int,
        borrowerType: OrderOwnerType,
        collateral: String
    ): SimulationState {
        if (borrowerType !in setOf(OrderOwnerType.PLAYER_PRIVATE, OrderOwnerType.GAR_TREASURY) ||
            (borrowerType == OrderOwnerType.GAR_TREASURY && state.commandOrganizationId != "gar")) return state
        if (!principal.isFinite()) return state
        if (principal <= 0.0 || termDays < 30) return state
        var s = state
        val rate = (s.baseCentralBankRate + 0.022).coerceIn(0.03, 0.18)
        val (loanId, nextC) = s.nextId("loan")
        val loan = LoanContract(
            id = loanId,
            lenderName = lenderName,
            bankId = null,
            borrowerName = if (borrowerType == OrderOwnerType.GAR_TREASURY) "GAR Konzern" else s.personal.commanderName,
            borrowerType = borrowerType,
            principalOriginal = principal,
            principalRemaining = principal,
            annualInterestRate = rate,
            termDays = termDays,
            startDay = s.date.totalDaysElapsed,
            collateralDescription = collateral
        )
        s = s.copy(nextIdCounter = nextC, loans = s.loans + loan)
        if (borrowerType == OrderOwnerType.GAR_TREASURY) {
            s = AccountingEngine.postSimple(
                s,
                debitAccount = AccountingEngine.ACC_CASH,
                creditAccount = AccountingEngine.ACC_LOANS,
                amount = principal,
                descriptionDe = "Kreditaufnahme bei $lenderName (${"%.1f".format(rate * 100)}% p.a.)",
                categoryDe = "Kredit"
            )
        } else {
            s = s.copy(
                personal = s.personal.copy(
                    cash = s.personal.cash + principal,
                    privateLoansOutstanding = s.personal.privateLoansOutstanding + principal
                )
            )
        }
        return s
    }

    fun insureShip(state: SimulationState, shipId: String): SimulationState {
        val ship = state.ships[shipId] ?: return state
        if (state.insurancePolicies.any { it.insuredAssetId == shipId && it.isActive }) return state
        val (polId, nextC) = state.nextId("pol")
        val coverage = ship.marketValue * 0.85
        val dailyPrem = (coverage * 0.045) / 360.0
        val policy = InsurancePolicy(
            id = polId,
            insurerId = state.insurers.firstOrNull()?.id ?: "corellia_insure",
            insuredAssetId = shipId,
            insuredAssetName = ship.name,
            policyTypeDe = "Flotten-Kaskoversicherung",
            coverageAmount = coverage,
            dailyPremium = dailyPrem,
            ownerType = OrderOwnerType.GAR_TREASURY
        )
        return state.copy(nextIdCounter = nextC, insurancePolicies = state.insurancePolicies + policy)
    }

    /**
     * Daily tick for all additional financial markets (commodities, bonds, ETFs, FX,
     * real estate rents, private equity yields, bank net interest, loans, insurance premiums, expiries).
     */
    fun tickDailyMarkets(state: SimulationState): SimulationState {
        var s = state
        val day = s.date.totalDaysElapsed

        // 1. Update Commodity spot prices from Supply/Demand balance
        val updatedCommodities = s.commodities.mapValues { (_, cm) ->
            val ratio = (cm.globalDemand / cm.globalSupply.coerceAtLeast(1000.0)).coerceIn(0.65, 1.55)
            val targetPrice = cm.type.basePrice * ratio
            val drift = (targetPrice - cm.galacticSpotPrice) * 0.08
            val noise = cm.galacticSpotPrice * s.rng.nextGaussian() * 0.008
            val newPrice = (cm.galacticSpotPrice + drift + noise).coerceIn(cm.type.basePrice * 0.45, cm.type.basePrice * 2.8)
            // Mean-revert supply/demand slightly toward equilibrium
            val newSupply = cm.globalSupply * 0.96 + 100_000.0 * 0.04
            val newDemand = cm.globalDemand * 0.96 + 100_000.0 * 0.04
            cm.copy(
                previousPrice = cm.galacticSpotPrice,
                galacticSpotPrice = newPrice,
                globalSupply = newSupply,
                globalDemand = newDemand,
                priceHistory = (cm.priceHistory + newPrice).takeLast(90)
            )
        }
        s = s.copy(commodities = updatedCommodities)

        // 2. Update ETFs from real constituent stock prices
        val updatedEtfs = s.etfs.mapValues { (_, etf) ->
            val members = etf.constituentCompanyIds.mapNotNull { s.companies[it] }.filter { it.isListed }
            val newNav = if (members.isNotEmpty()) {
                val avgRatio = members.map { it.currentPrice / it.ipoPrice.coerceAtLeast(1.0) }.average()
                (100.0 * avgRatio).coerceAtLeast(5.0)
            } else etf.navPrice
            etf.copy(previousNavPrice = etf.navPrice, navPrice = newNav)
        }
        s = s.copy(etfs = updatedEtfs)

        // 3. Update Bonds (yield vs central bank rate) & quarterly coupon payouts
        val updatedBonds = s.bonds.mapValues { (_, b) ->
            val rateSpread = b.couponRateAnnual - s.baseCentralBankRate
            val fair = b.faceValue * (1.0 + rateSpread * 2.5)
            val newPrice = (b.marketPrice + (fair - b.marketPrice) * 0.05).coerceIn(b.faceValue * 0.6, b.faceValue * 1.35)
            b.copy(marketPrice = newPrice)
        }
        s = s.copy(bonds = updatedBonds)

        if (day > 0L && day % 90L == 0L) {
            var couponTotal = 0.0
            for (pos in s.personal.bondPositions) {
                val b = s.bonds[pos.bondId] ?: continue
                if (!b.isDefaulted) {
                    couponTotal += pos.quantity * b.faceValue * (b.couponRateAnnual / 4.0)
                }
            }
            if (couponTotal > 0.0) {
                s = s.copy(personal = s.personal.copy(cash = s.personal.cash + couponTotal))
            }
        }

        // 4. Update FX Currencies
        val updatedFx = s.currencies.mapValues { (code, fx) ->
            if (code == "CRED") fx
            else {
                val delta = fx.rateToRepublicCredit * s.rng.nextGaussian() * 0.004
                val stabBias = (s.republicStability - 0.70) * -0.001
                val newRate = (fx.rateToRepublicCredit + delta + stabBias).coerceIn(0.25, 3.0)
                fx.copy(previousRate = fx.rateToRepublicCredit, rateToRepublicCredit = newRate, history = (fx.history + newRate).takeLast(60))
            }
        }
        s = s.copy(currencies = updatedFx)

        // 5. Real Estate daily net rent
        var privateRentNet = 0.0
        var garRentNet = 0.0
        s.realEstate.values.forEach { re ->
            val net = re.dailyRentIncome - re.dailyMaintenance
            when (re.ownerType) {
                OrderOwnerType.PLAYER_PRIVATE -> privateRentNet += net
                OrderOwnerType.GAR_TREASURY -> garRentNet += net
                else -> Unit
            }
        }
        if (privateRentNet != 0.0) {
            s = s.copy(personal = s.personal.copy(cash = (s.personal.cash + privateRentNet).coerceAtLeast(0.0)))
        }
        if (garRentNet > 0.0) {
            s = AccountingEngine.postSimple(s, AccountingEngine.ACC_CASH, AccountingEngine.ACC_REV_TRADE, garRentNet, "Tägliche Mieteinnahmen Raumstationen & Immobilien", "Handel")
        } else if (garRentNet < 0.0 && s.gar.treasuryCash >= -garRentNet) {
            s = AccountingEngine.postSimple(s, AccountingEngine.ACC_EXP_FLEET, AccountingEngine.ACC_CASH, -garRentNet, "Unterhalt GAR-Immobilien & Hauptquartier", "Betrieb")
        }

        // 6. Bank daily interest spread income & Loan amortization
        var bankProfitPrivate = 0.0
        var bankProfitGar = 0.0
        val updatedBanks = s.banks.map { b ->
            val dailySpread = (b.customerDeposits * 0.025) / 360.0
            if (b.ownerType == OrderOwnerType.GAR_TREASURY) bankProfitGar += dailySpread else bankProfitPrivate += dailySpread
            b.copy(capitalReserve = b.capitalReserve + dailySpread * 0.3)
        }
        s = s.copy(banks = updatedBanks)
        if (bankProfitPrivate > 0.0) s = s.copy(personal = s.personal.copy(cash = s.personal.cash + bankProfitPrivate))
        if (bankProfitGar > 0.0) {
            s = AccountingEngine.postSimple(s, AccountingEngine.ACC_CASH, AccountingEngine.ACC_REV_FINANCE, bankProfitGar, "Zinserträge GAR-Konzernbanken", "Finanzen")
        }

        // Loan daily interest & amortization
        val updatedLoans = mutableListOf<LoanContract>()
        for (loan in s.loans) {
            if (loan.principalRemaining <= 1.0 || loan.isDefaulted) continue
            val dailyInterest = loan.principalRemaining * (loan.annualInterestRate / 360.0)
            val dailyPrincipal = (loan.principalOriginal / loan.termDays.coerceAtLeast(1)).coerceAtMost(loan.principalRemaining)
            val payment = dailyInterest + dailyPrincipal
            if (loan.borrowerType == OrderOwnerType.GAR_TREASURY) {
                if (s.gar.treasuryCash >= payment) {
                    s = AccountingEngine.postSimple(s, AccountingEngine.ACC_EXP_INTEREST, AccountingEngine.ACC_CASH, dailyInterest, "Kreditzinsen (${loan.lenderName})", "Zinsen")
                    s = AccountingEngine.postSimple(s, AccountingEngine.ACC_LOANS, AccountingEngine.ACC_CASH, dailyPrincipal, "Kredittilgung (${loan.lenderName})", "Kredit")
                    updatedLoans += loan.copy(principalRemaining = (loan.principalRemaining - dailyPrincipal).coerceAtLeast(0.0))
                } else {
                    updatedLoans += loan.copy(isDefaulted = true)
                }
            } else {
                if (s.personal.cash >= payment) {
                    s = s.copy(
                        personal = s.personal.copy(
                            cash = s.personal.cash - payment,
                            privateLoansOutstanding = (s.personal.privateLoansOutstanding - dailyPrincipal).coerceAtLeast(0.0)
                        )
                    )
                    updatedLoans += loan.copy(principalRemaining = (loan.principalRemaining - dailyPrincipal).coerceAtLeast(0.0))
                } else {
                    updatedLoans += loan.copy(isDefaulted = true)
                }
            }
        }
        s = s.copy(loans = updatedLoans)

        // 7. Insurance daily premiums
        val totalInsPrem = s.insurancePolicies.filter { it.isActive }.sumOf { it.dailyPremium }
        if (totalInsPrem > 0.0 && s.gar.treasuryCash >= totalInsPrem) {
            s = AccountingEngine.postSimple(s, AccountingEngine.ACC_EXP_FLEET, AccountingEngine.ACC_CASH, totalInsPrem, "Tägliche Flotten-Versicherungsprämien", "Betrieb")
        }

        // 8. Auto-settle expired Options & Futures
        val expiredOpts = s.personal.optionPositions.filter { it.expiryDay <= day }
        for (opt in expiredOpts) {
            s = exerciseOption(s, opt.id)
        }
        val expiredFuts = s.personal.futurePositions.filter { it.expiryDay <= day }
        for (fut in expiredFuts) {
            s = closeFuture(s, fut.id)
        }

        return s
    }
}

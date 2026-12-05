package com.gar.galacticcapital.sim.engine

import com.gar.galacticcapital.sim.model.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Real price-time priority Limit Order Book & Matching Engine.
 * Supports Market, Limit, Stop-Loss, Take-Profit, Trailing-Stop, partial fills,
 * cancellations, spread/slippage, short selling, leveraged margin trading,
 * OTC block trades, corporate actions, automated trading strategies, and technical indicators.
 */
object MatchingEngine {

    private const val COMMISSION_RATE = 0.001 // 0.1% brokerage fee

    fun initializeExchange(state: SimulationState): SimulationState {
        if (state.exchangeInitialized) return state
        val maker = mutableMapOf<String, Long>()
        val retail = mutableMapOf<String, Long>()
        for ((id, company) in state.companies) {
            val issued = (state.personal.holdings[id]?.shares ?: 0L) +
                (state.gar.treasuryHoldings[id]?.shares ?: 0L) +
                state.aiInvestors.values.sumOf { it.holdings[id] ?: 0L }
            val unallocated = (company.totalShares - issued).coerceAtLeast(0L)
            maker[id] = unallocated / 2
            retail[id] = unallocated - maker.getValue(id)
        }
        // Old synthetic quotes are regenerated from funded accounts.
        return state.copy(
            exchangeInitialized = true,
            marketMaker = state.marketMaker.copy(holdings = maker),
            retailAccount = state.retailAccount.copy(holdings = retail),
            openOrders = state.openOrders.filter { it.ownerType != OrderOwnerType.MARKET_MAKER && it.ownerType != OrderOwnerType.RETAIL_POOL }
        )
    }

    fun submitOrder(
        state: SimulationState,
        companyId: String,
        ownerId: String,
        ownerType: OrderOwnerType,
        side: OrderSide,
        type: OrderType,
        quantity: Long,
        limitPrice: Double? = null,
        triggerPrice: Double? = null,
        trailingPercent: Double? = null,
        isShortSell: Boolean = false,
        leverage: Double = 1.0
    ): SimulationState {
        if (quantity <= 0L || !leverage.isFinite() ||
            listOfNotNull(limitPrice, triggerPrice, trailingPercent).any { !it.isFinite() || it <= 0.0 }) return state
        if (type == OrderType.LIMIT && limitPrice == null) return state
        if (ownerType == OrderOwnerType.GAR_TREASURY && state.commandOrganizationId != "gar") return state
        if (ownerType == OrderOwnerType.MARKET_MAKER && ownerId != "market_maker" ||
            ownerType == OrderOwnerType.RETAIL_POOL && ownerId != "retail_pool") return state
        val company = state.companies[companyId] ?: return state
        if (!company.isListed || company.isBankrupt) return state

        val safeLeverage = leverage.coerceIn(1.0, 5.0)
        if (safeLeverage > 1.0 && (ownerType != OrderOwnerType.PLAYER_PRIVATE || side != OrderSide.BUY) ||
            isShortSell && (ownerType != OrderOwnerType.PLAYER_PRIVATE || side != OrderSide.SELL)) return state
        val estPrice = limitPrice ?: company.currentPrice

        // Pre-trade solvency & inventory checks (prevents unintended money/share creation!)
        if (!canSubmitOrder(state, company, ownerId, ownerType, side, quantity, estPrice, isShortSell, safeLeverage)) {
            return state
        }

        val (orderId, nextCounter) = state.nextId("ord")
        val order = Order(
            id = orderId,
            companyId = companyId,
            ownerId = ownerId,
            ownerType = ownerType,
            side = side,
            type = type,
            quantity = quantity,
            limitPrice = limitPrice,
            triggerPrice = triggerPrice,
            trailingPercent = trailingPercent,
            trailingAnchorPrice = if (type == OrderType.TRAILING_STOP) company.currentPrice else null,
            isShortSell = isShortSell,
            leverage = safeLeverage,
            createdDay = state.date.totalDaysElapsed,
            status = OrderStatus.OPEN
        )

        var s = state.copy(
            nextIdCounter = nextCounter,
            openOrders = state.openOrders + order
        )

        // Ensure market-maker liquidity exists for immediate execution if book is thin
        s = ensureMarketMakerDepth(s, companyId)
        // Run immediate matching for Market/Limit orders
        if (type == OrderType.MARKET || type == OrderType.LIMIT) {
            s = matchOrderBookForCompany(s, companyId)
        }
        return s
    }

    fun cancelOrder(state: SimulationState, orderId: String): SimulationState {
        val updated = state.openOrders.map {
            if (it.id == orderId && (it.status == OrderStatus.OPEN || it.status == OrderStatus.PARTIAL)) {
                it.copy(status = OrderStatus.CANCELLED)
            } else it
        }.filter { it.status == OrderStatus.OPEN || it.status == OrderStatus.PARTIAL }
        return state.copy(openOrders = updated)
    }

    fun reservedCashFor(state: SimulationState, ownerId: String, ownerType: OrderOwnerType): Double {
        return state.openOrders
            .filter {
                it.ownerId == ownerId && it.ownerType == ownerType &&
                    (it.status == OrderStatus.OPEN || it.status == OrderStatus.PARTIAL) &&
                    it.remainingQuantity > 0L
            }
            .sumOf { ord ->
                val refPrice = ord.limitPrice ?: state.companies[ord.companyId]?.currentPrice ?: 0.0
                val notional = ord.remainingQuantity * refPrice
                when {
                    ord.side == OrderSide.BUY -> notional / ord.leverage.coerceAtLeast(1.0) + notional * COMMISSION_RATE
                    ord.isShortSell -> notional * (0.50 + COMMISSION_RATE)
                    else -> 0.0
                }
            }
    }

    fun reservedSharesFor(state: SimulationState, ownerId: String, ownerType: OrderOwnerType, companyId: String): Long {
        return state.openOrders
            .filter {
                it.ownerId == ownerId && it.ownerType == ownerType && it.companyId == companyId &&
                    it.side == OrderSide.SELL && !it.isShortSell &&
                    (it.status == OrderStatus.OPEN || it.status == OrderStatus.PARTIAL)
            }
            .sumOf { it.remainingQuantity }
    }

    private fun canSubmitOrder(
        state: SimulationState,
        company: Company,
        ownerId: String,
        ownerType: OrderOwnerType,
        side: OrderSide,
        quantity: Long,
        estPrice: Double,
        isShortSell: Boolean,
        leverage: Double,
        includeReservations: Boolean = true
    ): Boolean {
        val notional = quantity * estPrice
        val requiredCash = notional / leverage + notional * COMMISSION_RATE
        val resCash = if (includeReservations) reservedCashFor(state, ownerId, ownerType) else 0.0
        val resShares = if (includeReservations) reservedSharesFor(state, ownerId, ownerType, company.id) else 0L
        return when (ownerType) {
            OrderOwnerType.PLAYER_PRIVATE -> {
                if (side == OrderSide.BUY) {
                    (state.personal.cash - resCash) >= requiredCash &&
                        (leverage <= 1.0 || state.marketMaker.cash - reservedCashFor(state, "market_maker", OrderOwnerType.MARKET_MAKER) >= notional - notional / leverage)
                } else if (isShortSell) {
                    val stockOnLoan = (state.marketMaker.holdings[company.id] ?: 0L) -
                        reservedSharesFor(state, "market_maker", OrderOwnerType.MARKET_MAKER, company.id)
                    (state.personal.cash - resCash) >= notional * (0.50 + COMMISSION_RATE) && stockOnLoan >= quantity
                } else {
                    ((state.personal.holdings[company.id]?.shares ?: 0L) - resShares) >= quantity
                }
            }
            OrderOwnerType.GAR_TREASURY -> {
                if (side == OrderSide.BUY) {
                    (state.gar.treasuryCash - resCash) >= requiredCash
                } else if (isShortSell) {
                    (state.gar.treasuryCash - resCash) >= notional * 0.50
                } else {
                    ((state.gar.treasuryHoldings[company.id]?.shares ?: 0L) - resShares) >= quantity
                }
            }
            OrderOwnerType.AI_INVESTOR -> {
                val inv = state.aiInvestors[ownerId] ?: return false
                if (side == OrderSide.BUY) (inv.cash - resCash) >= requiredCash
                else ((inv.holdings[company.id] ?: 0L) - resShares) >= quantity
            }
            OrderOwnerType.RETAIL_POOL, OrderOwnerType.MARKET_MAKER -> {
                val account = if (ownerType == OrderOwnerType.MARKET_MAKER) state.marketMaker else state.retailAccount
                if (side == OrderSide.BUY) account.cash - resCash >= requiredCash
                else (account.holdings[company.id] ?: 0L) - resShares >= quantity
            }
        }
    }

    /**
     * Provides realistic two-sided order book liquidity around current price
     * when organic orders are sparse, respecting realistic spread and volume.
     */
    fun ensureMarketMakerDepth(state: SimulationState, companyId: String): SimulationState {
        val company = state.companies[companyId] ?: return state
        if (!company.isListed || company.isBankrupt) return state
        val existing = state.openOrders.filter { it.companyId == companyId && it.type == OrderType.LIMIT }
        val existingBids = existing.count { it.side == OrderSide.BUY }
        val existingAsks = existing.count { it.side == OrderSide.SELL }
        if (existingBids >= 4 && existingAsks >= 4) return state

        var nextCounter = state.nextIdCounter
        val additions = mutableListOf<Order>()
        val baseSpread = (company.volatility * 0.12).coerceIn(0.0015, 0.012)
        val baseQty = (company.freeFloatShares / 800L).coerceIn(250L, 12_000L)
        val owner = "market_maker"
        val ownerType = OrderOwnerType.MARKET_MAKER
        var cash = state.marketMaker.cash - reservedCashFor(state, owner, ownerType)
        var shares = (state.marketMaker.holdings[companyId] ?: 0L) - reservedSharesFor(state, owner, ownerType, companyId)
        for (level in 1..4) {
            val step = baseSpread * level
            val bidPrice = (company.currentPrice * (1.0 - step)).coerceAtLeast(0.05)
            val askPrice = company.currentPrice * (1.0 + step)
            val buyQty = minOf(baseQty * level, (cash / (bidPrice * (1 + COMMISSION_RATE))).toLong())
            val sellQty = minOf(baseQty * level, shares)
            if (level > existingBids && buyQty > 0) {
                additions += Order("mm_${nextCounter++}", companyId, owner, ownerType, OrderSide.BUY,
                    OrderType.LIMIT, buyQty, limitPrice = bidPrice, createdDay = state.date.totalDaysElapsed)
                cash -= buyQty * bidPrice * (1 + COMMISSION_RATE)
            }
            if (level > existingAsks && sellQty > 0) {
                additions += Order("mm_${nextCounter++}", companyId, owner, ownerType, OrderSide.SELL,
                    OrderType.LIMIT, sellQty, limitPrice = askPrice, createdDay = state.date.totalDaysElapsed)
                shares -= sellQty
            }
        }
        return state.copy(nextIdCounter = nextCounter, openOrders = state.openOrders + additions)
    }

    /**
     * Evaluates Stop-Loss, Take-Profit, and Trailing-Stop triggers against latest prices.
     */
    fun processConditionalOrders(state: SimulationState): SimulationState {
        val triggeredCompanies = mutableSetOf<String>()
        val updatedOrders = state.openOrders.map { order ->
            val price = state.companies[order.companyId]?.currentPrice ?: return@map order
            when (order.type) {
                OrderType.STOP_LOSS -> {
                    val trig = order.triggerPrice ?: return@map order
                    val hit = (order.side == OrderSide.SELL && price <= trig) || (order.side == OrderSide.BUY && price >= trig)
                    if (hit) {
                        triggeredCompanies += order.companyId
                        order.copy(type = OrderType.MARKET)
                    } else order
                }
                OrderType.TAKE_PROFIT -> {
                    val trig = order.triggerPrice ?: return@map order
                    val hit = (order.side == OrderSide.SELL && price >= trig) || (order.side == OrderSide.BUY && price <= trig)
                    if (hit) {
                        triggeredCompanies += order.companyId
                        order.copy(type = OrderType.MARKET)
                    } else order
                }
                OrderType.TRAILING_STOP -> {
                    val pct = (order.trailingPercent ?: 0.05).coerceIn(0.01, 0.50)
                    val anchor = order.trailingAnchorPrice ?: price
                    if (order.side == OrderSide.SELL) {
                        val newAnchor = max(anchor, price)
                        val stopLevel = newAnchor * (1.0 - pct)
                        if (price <= stopLevel) {
                            triggeredCompanies += order.companyId
                            order.copy(type = OrderType.MARKET, trailingAnchorPrice = newAnchor)
                        } else order.copy(trailingAnchorPrice = newAnchor)
                    } else {
                        val newAnchor = min(anchor, price)
                        val stopLevel = newAnchor * (1.0 + pct)
                        if (price >= stopLevel) {
                            triggeredCompanies += order.companyId
                            order.copy(type = OrderType.MARKET, trailingAnchorPrice = newAnchor)
                        } else order.copy(trailingAnchorPrice = newAnchor)
                    }
                }
                else -> order
            }
        }

        var s = state.copy(openOrders = updatedOrders)
        for (cid in triggeredCompanies) {
            s = ensureMarketMakerDepth(s, cid)
            s = matchOrderBookForCompany(s, cid)
        }
        return s
    }

    /**
     * Core price-time priority matching loop for a single company's order book.
     */
    fun matchOrderBookForCompany(state: SimulationState, companyId: String): SimulationState {
        var s = state
        val company = s.companies[companyId] ?: return s
        val ordersById = s.openOrders.associateBy { it.id }.toMutableMap()

        val bids = ordersById.values
            .filter { it.companyId == companyId && it.side == OrderSide.BUY && (it.type == OrderType.MARKET || it.type == OrderType.LIMIT) && it.remainingQuantity > 0 }
            .sortedWith(
                compareByDescending<Order> { if (it.type == OrderType.MARKET) Double.MAX_VALUE else (it.limitPrice ?: 0.0) }
                    .thenBy { it.createdDay }
                    .thenBy { it.id.substringAfterLast('_').toLongOrNull() ?: Long.MAX_VALUE }
            ).toMutableList()

        val asks = ordersById.values
            .filter { it.companyId == companyId && it.side == OrderSide.SELL && (it.type == OrderType.MARKET || it.type == OrderType.LIMIT) && it.remainingQuantity > 0 }
            .sortedWith(
                compareBy<Order> { if (it.type == OrderType.MARKET) 0.0 else (it.limitPrice ?: Double.MAX_VALUE) }
                    .thenBy { it.createdDay }
                    .thenBy { it.id.substringAfterLast('_').toLongOrNull() ?: Long.MAX_VALUE }
            ).toMutableList()

        var lastPrice = company.currentPrice
        var dayHigh = company.dayHigh
        var dayLow = company.dayLow
        var dayVol = company.dayVolume
        var totalVol = company.totalMarketVolume
        val newExecutions = mutableListOf<TradeExecution>()

        var bi = 0
        var ai = 0
        while (bi < bids.size && ai < asks.size) {
            val buy = ordersById[bids[bi].id] ?: break
            val sell = ordersById[asks[ai].id] ?: break
            if (buy.remainingQuantity <= 0L) { bi++; continue }
            if (sell.remainingQuantity <= 0L) { ai++; continue }

            // Prevent self-matching between the exact same non-MM owner
            if (buy.ownerId == sell.ownerId && buy.ownerType == sell.ownerType) {
                ai++; continue
            }

            val buyPrice = if (buy.type == OrderType.MARKET) Double.MAX_VALUE else (buy.limitPrice ?: 0.0)
            val sellPrice = if (sell.type == OrderType.MARKET) 0.0 else (sell.limitPrice ?: Double.MAX_VALUE)

            if (buyPrice < sellPrice) break

            // Execution price: resting limit price (price-time priority)
            val execPrice = when {
                buy.type == OrderType.MARKET && sell.type == OrderType.LIMIT -> sell.limitPrice ?: lastPrice
                sell.type == OrderType.MARKET && buy.type == OrderType.LIMIT -> buy.limitPrice ?: lastPrice
                buy.type == OrderType.LIMIT && sell.type == OrderType.LIMIT -> {
                    val priority = compareBy<Order> { it.createdDay }.thenBy {
                        it.id.substringAfterLast('_').toLongOrNull() ?: Long.MAX_VALUE
                    }
                    if (priority.compare(buy, sell) <= 0) buy.limitPrice ?: lastPrice else sell.limitPrice ?: lastPrice
                }
                else -> lastPrice
            }.coerceAtLeast(0.05)

            val fillQty = min(buy.remainingQuantity, sell.remainingQuantity)
            if (fillQty <= 0L) break

            // Settle both sides (re-check affordability at actual execution price)
            val settled = settleTrade(s, company, buy, sell, fillQty, execPrice)
            if (settled == null) {
                // Cancel the side that could no longer afford/deliver
                if (!canSubmitOrder(s, company, buy.ownerId, buy.ownerType, OrderSide.BUY, fillQty, execPrice, false, buy.leverage, includeReservations = false)) {
                    ordersById[buy.id] = buy.copy(status = OrderStatus.CANCELLED)
                    bi++
                } else {
                    ordersById[sell.id] = sell.copy(status = OrderStatus.CANCELLED)
                    ai++
                }
                continue
            }
            s = settled

            val newBuyFilled = buy.filledQuantity + fillQty
            val newSellFilled = sell.filledQuantity + fillQty
            ordersById[buy.id] = buy.copy(
                filledQuantity = newBuyFilled,
                status = if (newBuyFilled >= buy.quantity) OrderStatus.FILLED else OrderStatus.PARTIAL
            )
            ordersById[sell.id] = sell.copy(
                filledQuantity = newSellFilled,
                status = if (newSellFilled >= sell.quantity) OrderStatus.FILLED else OrderStatus.PARTIAL
            )

            val (trId, nextCounter) = s.nextId("trd")
            s = s.copy(nextIdCounter = nextCounter)
            newExecutions += TradeExecution(
                id = trId,
                companyId = companyId,
                ticker = company.ticker,
                buyOrderId = buy.id,
                sellOrderId = sell.id,
                buyerId = buy.ownerId,
                buyerType = buy.ownerType,
                sellerId = sell.ownerId,
                sellerType = sell.ownerType,
                quantity = fillQty,
                price = execPrice,
                dayIndex = s.date.totalDaysElapsed
            )

            lastPrice = execPrice
            dayHigh = max(dayHigh, execPrice)
            dayLow = min(dayLow, execPrice)
            dayVol += fillQty
            totalVol += fillQty

            if (newBuyFilled >= buy.quantity) bi++
            if (newSellFilled >= sell.quantity) ai++
        }

        // Unfilled market orders expire to avoid stale infinite-price orders
        val cleanedOrders = ordersById.values.filter { o ->
            if (o.companyId == companyId && o.type == OrderType.MARKET && o.remainingQuantity > 0L) false
            else o.status == OrderStatus.OPEN || o.status == OrderStatus.PARTIAL
        }

        val updatedCompany = s.companies.getValue(companyId).copy(
            currentPrice = lastPrice,
            dayHigh = dayHigh,
            dayLow = dayLow,
            dayVolume = dayVol,
            totalMarketVolume = totalVol
        )

        return s.copy(
            companies = s.companies + (companyId to updatedCompany),
            openOrders = cleanedOrders,
            tradeHistory = (s.tradeHistory + newExecutions).takeLast(1_500)
        )
    }

    private fun settleTrade(
        state: SimulationState,
        company: Company,
        buy: Order,
        sell: Order,
        qty: Long,
        price: Double
    ): SimulationState? {
        var s = state
        val gross = qty * price
        val fee = gross * COMMISSION_RATE

        // Verify & apply BUYER
        when (buy.ownerType) {
            OrderOwnerType.PLAYER_PRIVATE -> {
                val marginReq = (gross / buy.leverage) + fee
                if (s.personal.cash < marginReq) return null
                val newCash = s.personal.cash - marginReq
                if (buy.leverage > 1.0) {
                    val borrowed = gross - gross / buy.leverage
                    val funding = s.marketMaker.cash - reservedCashFor(s, "market_maker", OrderOwnerType.MARKET_MAKER)
                    if (funding < borrowed) return null
                    val (mpId, nextC) = s.nextId("mgn")
                    val mp = MarginPosition(
                        id = mpId,
                        ownerId = buy.ownerId,
                        ownerType = OrderOwnerType.PLAYER_PRIVATE,
                        companyId = company.id,
                        quantity = qty,
                        entryPrice = price,
                        leverage = buy.leverage,
                        borrowedAmount = borrowed,
                        marginLocked = gross / buy.leverage,
                        openedDay = s.date.totalDaysElapsed,
                        backedByExchange = true
                    )
                    s = s.copy(
                        nextIdCounter = nextC,
                        personal = s.personal.copy(cash = newCash),
                        marginPositions = s.marginPositions + mp,
                        marketMaker = s.marketMaker.copy(cash = s.marketMaker.cash - borrowed)
                    )
                } else {
                    val cur = s.personal.holdings[company.id]
                    val totalShares = (cur?.shares ?: 0L) + qty
                    val avgCost = if (cur != null) ((cur.shares * cur.averageCostBasis) + gross) / totalShares else price
                    val updatedHoldings = s.personal.holdings + (company.id to StockHolding(company.id, totalShares, avgCost))
                    s = s.copy(personal = s.personal.copy(cash = newCash, holdings = updatedHoldings))
                }
            }
            OrderOwnerType.GAR_TREASURY -> {
                val totalCost = gross + fee
                if (s.gar.treasuryCash < totalCost) return null
                s = AccountingEngine.postSimple(
                    s,
                    debitAccount = AccountingEngine.ACC_INVESTMENTS,
                    creditAccount = AccountingEngine.ACC_CASH,
                    amount = totalCost,
                    descriptionDe = "GAR Treasury Wertpapierkauf: $qty× ${company.ticker} @ ${"%.2f".format(price)} Cr",
                    categoryDe = "Investition"
                )
                val cur = s.gar.treasuryHoldings[company.id]
                val totalShares = (cur?.shares ?: 0L) + qty
                val avgCost = if (cur != null) ((cur.shares * cur.averageCostBasis) + gross) / totalShares else price
                val updatedHoldings = s.gar.treasuryHoldings + (company.id to StockHolding(company.id, totalShares, avgCost))
                s = s.copy(gar = s.gar.copy(treasuryHoldings = updatedHoldings))
            }
            OrderOwnerType.AI_INVESTOR -> {
                val inv = s.aiInvestors[buy.ownerId] ?: return null
                if (inv.cash < gross + fee) return null
                val newH = inv.holdings + (company.id to ((inv.holdings[company.id] ?: 0L) + qty))
                s = s.copy(aiInvestors = s.aiInvestors + (inv.id to inv.copy(cash = inv.cash - gross - fee, holdings = newH)))
            }
            OrderOwnerType.RETAIL_POOL, OrderOwnerType.MARKET_MAKER -> {
                s = settleMarketParticipant(s, buy.ownerType, company.id, qty, -gross - fee) ?: return null
            }
        }

        // Verify & apply SELLER
        when (sell.ownerType) {
            OrderOwnerType.PLAYER_PRIVATE -> {
                if (sell.isShortSell) {
                    val collateral = gross * 0.50
                    if (s.personal.cash < collateral + fee) return null
                    val available = (s.marketMaker.holdings[company.id] ?: 0L) -
                        reservedSharesFor(s, "market_maker", OrderOwnerType.MARKET_MAKER, company.id)
                    if (available < qty) return null
                    s = settleMarketParticipant(s, OrderOwnerType.MARKET_MAKER, company.id, -qty, 0.0) ?: return null
                    val (spId, nextC) = s.nextId("shrt")
                    val sp = ShortPosition(
                        id = spId,
                        ownerId = sell.ownerId,
                        ownerType = OrderOwnerType.PLAYER_PRIVATE,
                        companyId = company.id,
                        quantity = qty,
                        entryPrice = price,
                        collateralLocked = collateral,
                        openedDay = s.date.totalDaysElapsed,
                        backedByExchange = true
                    )
                    s = s.copy(
                        nextIdCounter = nextC,
                        personal = s.personal.copy(cash = s.personal.cash - collateral - fee),
                        shortPositions = s.shortPositions + sp
                    )
                } else {
                    val cur = s.personal.holdings[company.id] ?: return null
                    if (cur.shares < qty) return null
                    val remaining = cur.shares - qty
                    val pnl = (price - cur.averageCostBasis) * qty - fee
                    val newHoldings = if (remaining > 0L) {
                        s.personal.holdings + (company.id to cur.copy(shares = remaining))
                    } else {
                        s.personal.holdings - company.id
                    }
                    s = s.copy(
                        personal = s.personal.copy(
                            cash = s.personal.cash + gross - fee,
                            holdings = newHoldings,
                            realizedPnl = s.personal.realizedPnl + pnl
                        )
                    )
                }
            }
            OrderOwnerType.GAR_TREASURY -> {
                val cur = s.gar.treasuryHoldings[company.id] ?: return null
                if (cur.shares < qty) return null
                val remaining = cur.shares - qty
                val proceeds = gross - fee
                val costBasis = cur.averageCostBasis * qty
                val newHoldings = if (remaining > 0L) {
                    s.gar.treasuryHoldings + (company.id to cur.copy(shares = remaining))
                } else {
                    s.gar.treasuryHoldings - company.id
                }
                s = s.copy(gar = s.gar.copy(treasuryHoldings = newHoldings))
                val (jeId, nextC) = s.nextId("je")
                val gain = proceeds - costBasis
                val lines = buildList {
                    add(JournalLine(AccountingEngine.ACC_CASH, debit = proceeds))
                    add(JournalLine(AccountingEngine.ACC_INVESTMENTS, credit = costBasis))
                    if (gain >= 0.0) {
                        add(JournalLine(AccountingEngine.ACC_REV_FINANCE, credit = gain))
                    } else {
                        add(JournalLine(AccountingEngine.ACC_EXP_INTEREST, debit = abs(gain)))
                    }
                }
                val entry = JournalEntry(
                    id = jeId,
                    dayIndex = s.date.totalDaysElapsed,
                    dateFormatted = s.date.formatGerman(),
                    descriptionDe = "GAR Treasury Wertpapierverkauf: $qty× ${company.ticker} @ ${"%.2f".format(price)} Cr",
                    categoryDe = "Investition",
                    lines = lines
                )
                s = s.copy(nextIdCounter = nextC, gar = AccountingEngine.postJournalEntry(s.gar, entry))
            }
            OrderOwnerType.AI_INVESTOR -> {
                val inv = s.aiInvestors[sell.ownerId] ?: return null
                val held = inv.holdings[company.id] ?: 0L
                if (held < qty) return null
                val rem = held - qty
                val newH = if (rem > 0L) inv.holdings + (company.id to rem) else inv.holdings - company.id
                s = s.copy(aiInvestors = s.aiInvestors + (inv.id to inv.copy(cash = inv.cash + gross - fee, holdings = newH)))
            }
            OrderOwnerType.RETAIL_POOL, OrderOwnerType.MARKET_MAKER -> {
                s = settleMarketParticipant(s, sell.ownerType, company.id, -qty, gross - fee) ?: return null
            }
        }

        return s.copy(brokerageFees = s.brokerageFees + 2 * fee)
    }

    private fun settleMarketParticipant(
        state: SimulationState, type: OrderOwnerType, companyId: String, deltaShares: Long, deltaCash: Double
    ): SimulationState? {
        val marketMaker = type == OrderOwnerType.MARKET_MAKER
        val original = if (marketMaker) state.marketMaker else state.retailAccount
        val cash = original.cash + deltaCash
        val shares = (original.holdings[companyId] ?: 0L) + deltaShares
        if (!cash.isFinite() || cash < 0.0 || shares < 0L) return null
        val updated = original.copy(cash = cash, holdings = original.holdings + (companyId to shares))
        return if (marketMaker) state.copy(marketMaker = updated) else state.copy(retailAccount = updated)
    }

    fun closeShortPosition(state: SimulationState, shortId: String): SimulationState {
        val pos = state.shortPositions.find { it.id == shortId } ?: return state
        val company = state.companies[pos.companyId] ?: return state
        val pnl = (pos.entryPrice - company.currentPrice) * pos.quantity
        val returnedCash = pos.collateralLocked + pnl
        var settled = state
        if (pos.backedByExchange) {
            val available = (state.retailAccount.holdings[company.id] ?: 0L) -
                reservedSharesFor(state, "retail_pool", OrderOwnerType.RETAIL_POOL, company.id)
            val spendable = state.personal.cash - reservedCashFor(state, "player", OrderOwnerType.PLAYER_PRIVATE)
            if (available < pos.quantity || spendable + returnedCash < 0.0) return state
            settled = settleMarketParticipant(settled, OrderOwnerType.RETAIL_POOL, company.id, -pos.quantity,
                company.currentPrice * pos.quantity) ?: return state
            settled = settleMarketParticipant(settled, OrderOwnerType.MARKET_MAKER, company.id, pos.quantity, 0.0) ?: return state
        }
        val privateCredit = if (pos.backedByExchange) returnedCash else returnedCash.coerceAtLeast(0.0)
        return settled.copy(
            personal = settled.personal.copy(cash = settled.personal.cash + privateCredit,
                realizedPnl = settled.personal.realizedPnl + pnl),
            shortPositions = settled.shortPositions.filterNot { it.id == shortId }
        )
    }

    fun closeMarginPosition(state: SimulationState, marginId: String): SimulationState {
        val pos = state.marginPositions.find { it.id == marginId } ?: return state
        val company = state.companies[pos.companyId] ?: return state
        val currentValue = pos.quantity * company.currentPrice
        val equityReturned = (currentValue - pos.borrowedAmount).coerceAtLeast(0.0)
        val pnl = equityReturned - pos.marginLocked
        var settled = state
        if (pos.backedByExchange) {
            val spendable = state.marketMaker.cash - reservedCashFor(state, "market_maker", OrderOwnerType.MARKET_MAKER)
            if (spendable < equityReturned) return state
            settled = settleMarketParticipant(state, OrderOwnerType.MARKET_MAKER, company.id, pos.quantity, -equityReturned)
                ?: return state
        }
        return settled.copy(
            personal = settled.personal.copy(cash = settled.personal.cash + equityReturned,
                realizedPnl = settled.personal.realizedPnl + pnl),
            marginPositions = settled.marginPositions.filterNot { it.id == marginId }
        )
    }

    fun checkMarginLiquidations(state: SimulationState): SimulationState {
        var s = state
        val toLiquidate = s.marginPositions.filter { pos ->
            val price = s.companies[pos.companyId]?.currentPrice ?: pos.entryPrice
            val currentVal = pos.quantity * price
            val equity = currentVal - pos.borrowedAmount
            equity < currentVal * pos.maintenanceMarginRatio
        }
        for (pos in toLiquidate) {
            s = closeMarginPosition(s, pos.id)
        }
        return s
    }

    /**
     * Executes an OTC block trade directly with an institutional counterparty.
     */
    fun executeOtcBlockTrade(
        state: SimulationState,
        companyId: String,
        ownerType: OrderOwnerType,
        side: OrderSide,
        quantity: Long,
        discountOrPremiumPercent: Double = 0.02
    ): SimulationState {
        val company = state.companies[companyId] ?: return state
        if (quantity < 1_000L || !company.isListed || company.isBankrupt ||
            !discountOrPremiumPercent.isFinite() || discountOrPremiumPercent !in 0.0..0.25 ||
            ownerType !in setOf(OrderOwnerType.PLAYER_PRIVATE, OrderOwnerType.GAR_TREASURY) ||
            (ownerType == OrderOwnerType.GAR_TREASURY && state.commandOrganizationId != "gar")) return state
        val otcPrice = if (side == OrderSide.BUY) {
            company.currentPrice * (1.0 + discountOrPremiumPercent)
        } else {
            company.currentPrice * (1.0 - discountOrPremiumPercent)
        }
        val (buyId, c1) = state.nextId("otc_b")
        val (sellId, c2) = state.copy(nextIdCounter = c1).nextId("otc_s")
        val buyOrder = Order(buyId, companyId, if (side == OrderSide.BUY) "player" else "market_maker", if (side == OrderSide.BUY) ownerType else OrderOwnerType.MARKET_MAKER, OrderSide.BUY, OrderType.LIMIT, quantity, limitPrice = otcPrice, createdDay = state.date.totalDaysElapsed)
        val sellOrder = Order(sellId, companyId, if (side == OrderSide.SELL) "player" else "market_maker", if (side == OrderSide.SELL) ownerType else OrderOwnerType.MARKET_MAKER, OrderSide.SELL, OrderType.LIMIT, quantity, limitPrice = otcPrice, createdDay = state.date.totalDaysElapsed)

        if (!canSubmitOrder(state, company, buyOrder.ownerId, buyOrder.ownerType, OrderSide.BUY, quantity, otcPrice, false, 1.0) ||
            !canSubmitOrder(state, company, sellOrder.ownerId, sellOrder.ownerType, OrderSide.SELL, quantity, otcPrice, false, 1.0)) return state
        val settled = settleTrade(state.copy(nextIdCounter = c2), company, buyOrder, sellOrder, quantity, otcPrice)
            ?: return state
        val (trId, c3) = settled.nextId("trd")
        val exec = TradeExecution(
            id = trId,
            companyId = companyId,
            ticker = company.ticker,
            buyOrderId = buyId,
            sellOrderId = sellId,
            buyerId = buyOrder.ownerId,
            buyerType = buyOrder.ownerType,
            sellerId = sellOrder.ownerId,
            sellerType = sellOrder.ownerType,
            quantity = quantity,
            price = otcPrice,
            dayIndex = settled.date.totalDaysElapsed,
            isOtc = true
        )
        return settled.copy(
            nextIdCounter = c3,
            tradeHistory = (settled.tradeHistory + exec).takeLast(1_500)
        )
    }

    /**
     * Corporate Actions for GAR: Dividend payout, Stock Split, Capital Increase, Share Buyback.
     */
    /** Returns the credited sellers only if the entire tender can settle. */
    internal fun settleTenderSellers(state: SimulationState, companyId: String, shares: Long, price: Double): SimulationState? {
        var outstanding = shares
        var result = state
        val participants = listOf("market_maker" to OrderOwnerType.MARKET_MAKER, "retail_pool" to OrderOwnerType.RETAIL_POOL)
        for ((id, type) in participants) {
            val account = if (type == OrderOwnerType.MARKET_MAKER) result.marketMaker else result.retailAccount
            val offered = ((account.holdings[companyId] ?: 0L) - reservedSharesFor(result, id, type, companyId)).coerceAtLeast(0)
            val filled = minOf(outstanding, offered)
            if (filled > 0) result = settleMarketParticipant(result, type, companyId, -filled, filled * price) ?: return null
            outstanding -= filled
        }
        for (investor in state.aiInvestors.values) {
            if (outstanding == 0L) break
            val held = investor.holdings[companyId] ?: 0L
            val available = (held - reservedSharesFor(result, investor.id, OrderOwnerType.AI_INVESTOR, companyId)).coerceAtLeast(0)
            val filled = minOf(outstanding, available)
            if (filled == 0L) continue
            val updated = investor.copy(cash = investor.cash + filled * price, holdings = investor.holdings + (companyId to held - filled))
            result = result.copy(aiInvestors = result.aiInvestors + (investor.id to updated))
            outstanding -= filled
        }
        return result.takeIf { outstanding == 0L }
    }

    fun executeGarDividend(state: SimulationState, dividendPerShare: Double): SimulationState {
        val gar = state.garCompany() ?: return state
        if (state.commandOrganizationId != "gar" || !dividendPerShare.isFinite() || dividendPerShare <= 0.0) return state
        val makerShares = state.marketMaker.holdings["gar"] ?: 0L
        val retailShares = state.retailAccount.holdings["gar"] ?: 0L
        val treasuryShares = state.gar.treasuryHoldings["gar"]?.shares ?: 0L
        val marginShares = state.marginPositions.filter { it.companyId == "gar" && it.backedByExchange }.sumOf { it.quantity }
        val allShares = makerShares + retailShares + treasuryShares + marginShares + (state.personal.holdings["gar"]?.shares ?: 0L) +
            state.aiInvestors.values.sumOf { it.holdings["gar"] ?: 0L }
        if (allShares != gar.totalShares) return state
        val totalPayout = (gar.totalShares - treasuryShares) * dividendPerShare
        if (state.gar.treasuryCash < totalPayout) return state

        var s = AccountingEngine.postSimple(
            state,
            debitAccount = AccountingEngine.ACC_RETAINED,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = totalPayout,
            descriptionDe = "GAR Dividendenausschüttung: ${"%.2f".format(dividendPerShare)} Cr/Aktie",
            categoryDe = "Dividende"
        )
        val playerShares = s.personal.holdings["gar"]?.shares ?: 0L
        val playerDiv = (playerShares + marginShares) * dividendPerShare
        s = s.copy(
            personal = s.personal.copy(
                cash = s.personal.cash + playerDiv,
                totalDividendsReceived = s.personal.totalDividendsReceived + playerDiv
            )
        )
        // Distribute to AI investors who hold GAR
        val updatedAi = s.aiInvestors.mapValues { (_, inv) ->
            val held = inv.holdings["gar"] ?: 0L
            if (held > 0L) inv.copy(
                cash = inv.cash + held * dividendPerShare,
                trustInPlayer = (inv.trustInPlayer + 0.03).coerceAtMost(1.0)
            ) else inv
        }
        return s.copy(
            aiInvestors = updatedAi,
            marketMaker = s.marketMaker.copy(cash = s.marketMaker.cash + makerShares * dividendPerShare),
            retailAccount = s.retailAccount.copy(cash = s.retailAccount.cash + retailShares * dividendPerShare)
        )
    }

    fun executeGarStockSplit(state: SimulationState, ratio: Int): SimulationState {
        if (state.commandOrganizationId != "gar" || ratio !in 2..10) return state
        val gar = state.garCompany() ?: return state
        if (gar.totalShares > Long.MAX_VALUE / ratio ||
            state.openOrders.any { it.companyId == "gar" && it.quantity > Long.MAX_VALUE / ratio }) return state
        val updatedGar = gar.copy(
            candles = gar.candles.map { it.copy(open = it.open / ratio, high = it.high / ratio, low = it.low / ratio,
                close = it.close / ratio, volume = it.volume * ratio) },
            dayVolume = gar.dayVolume * ratio,
            totalMarketVolume = gar.totalMarketVolume * ratio,
            totalShares = gar.totalShares * ratio,
            freeFloatShares = gar.freeFloatShares * ratio,
            currentPrice = gar.currentPrice / ratio,
            previousClosePrice = gar.previousClosePrice / ratio,
            dayHigh = gar.dayHigh / ratio,
            dayLow = gar.dayLow / ratio
        )
        val playerH = state.personal.holdings["gar"]
        val updatedPersonal = if (playerH != null) {
            state.personal.copy(
                holdings = state.personal.holdings + ("gar" to playerH.copy(
                    shares = playerH.shares * ratio,
                    averageCostBasis = playerH.averageCostBasis / ratio
                ))
            )
        } else state.personal
        val updatedAi = state.aiInvestors.mapValues { (_, inv) ->
            val held = inv.holdings["gar"] ?: 0L
            if (held > 0L) inv.copy(holdings = inv.holdings + ("gar" to held * ratio)) else inv
        }
        return state.copy(
            companies = state.companies + ("gar" to updatedGar),
            personal = updatedPersonal,
            aiInvestors = updatedAi,
            marketMaker = state.marketMaker.copy(holdings = state.marketMaker.holdings + ("gar" to (state.marketMaker.holdings["gar"] ?: 0L) * ratio)),
            retailAccount = state.retailAccount.copy(holdings = state.retailAccount.holdings + ("gar" to (state.retailAccount.holdings["gar"] ?: 0L) * ratio)),
            gar = state.gar.copy(treasuryHoldings = state.gar.treasuryHoldings.mapValues { (id, holding) ->
                if (id == "gar") holding.copy(shares = holding.shares * ratio, averageCostBasis = holding.averageCostBasis / ratio) else holding
            }),
            openOrders = state.openOrders.map {
                if (it.companyId == "gar") it.copy(quantity = it.quantity * ratio, filledQuantity = it.filledQuantity * ratio,
                    limitPrice = it.limitPrice?.div(ratio), triggerPrice = it.triggerPrice?.div(ratio),
                    trailingAnchorPrice = it.trailingAnchorPrice?.div(ratio)) else it
            },
            shortPositions = state.shortPositions.map {
                if (it.companyId == "gar") it.copy(quantity = it.quantity * ratio, entryPrice = it.entryPrice / ratio) else it
            },
            marginPositions = state.marginPositions.map {
                if (it.companyId == "gar") it.copy(quantity = it.quantity * ratio, entryPrice = it.entryPrice / ratio) else it
            }
        )
    }

    fun executeGarCapitalIncrease(state: SimulationState, newShares: Long, issuePrice: Double): SimulationState {
        if (state.commandOrganizationId != "gar" || newShares <= 0L || !issuePrice.isFinite() || issuePrice <= 0.1) return state
        val gar = state.garCompany() ?: return state
        val proceeds = newShares * issuePrice
        if (!proceeds.isFinite() || newShares > Long.MAX_VALUE - gar.totalShares ||
            state.retailAccount.cash - reservedCashFor(state, "retail_pool", OrderOwnerType.RETAIL_POOL) < proceeds) return state
        var s = settleMarketParticipant(state, OrderOwnerType.RETAIL_POOL, "gar", newShares, -proceeds) ?: return state
        s = AccountingEngine.postSimple(
            s,
            debitAccount = AccountingEngine.ACC_CASH,
            creditAccount = AccountingEngine.ACC_SHARE_CAPITAL,
            amount = proceeds,
            descriptionDe = "GAR Kapitalerhöhung: +$newShares Aktien @ ${"%.2f".format(issuePrice)} Cr",
            categoryDe = "Kapitalerhöhung"
        )
        val updatedGar = s.garCompany()!!.copy(
            totalShares = gar.totalShares + newShares,
            freeFloatShares = gar.freeFloatShares + newShares
        )
        return s.copy(companies = s.companies + ("gar" to updatedGar))
    }

    fun executeGarShareBuyback(state: SimulationState, sharesToRetire: Long): SimulationState {
        val gar = state.garCompany() ?: return state
        if (state.commandOrganizationId != "gar" || sharesToRetire <= 0L || sharesToRetire >= gar.freeFloatShares) return state
        val cost = sharesToRetire * gar.currentPrice
        if (state.gar.treasuryCash < cost) return state
        val sellers = settleTenderSellers(state, "gar", sharesToRetire, gar.currentPrice) ?: return state
        var s = AccountingEngine.postSimple(
            sellers,
            debitAccount = AccountingEngine.ACC_SHARE_CAPITAL,
            creditAccount = AccountingEngine.ACC_CASH,
            amount = cost,
            descriptionDe = "GAR Aktienrückkauf: $sharesToRetire Aktien @ ${"%.2f".format(gar.currentPrice)} Cr",
            categoryDe = "Aktienrückkauf"
        )
        val updatedGar = s.garCompany()!!.copy(
            totalShares = gar.totalShares - sharesToRetire,
            freeFloatShares = gar.freeFloatShares - sharesToRetire
        )
        s = s.copy(companies = s.companies + ("gar" to updatedGar))
        return InvestorAiEngine.reactToCompanyEvent(s, "gar", sentimentDelta = 0.08)
    }

    /**
     * Player private capital injection into GAR (strictly booked in both private and GAR ledger).
     */
    fun injectPrivateCapitalIntoGar(state: SimulationState, amount: Double): SimulationState {
        if (state.commandOrganizationId != "gar" || !amount.isFinite()) return state
        if (amount <= 0.0 || state.personal.cash < amount) return state
        val gar = state.garCompany() ?: return state
        val newShares = (amount / gar.currentPrice).toLong().coerceAtLeast(1L)
        var s = state.copy(
            personal = state.personal.copy(
                cash = state.personal.cash - amount,
                totalCapitalInjectedToGar = state.personal.totalCapitalInjectedToGar + amount
            )
        )
        s = AccountingEngine.postSimple(
            s,
            debitAccount = AccountingEngine.ACC_CASH,
            creditAccount = AccountingEngine.ACC_SHARE_CAPITAL,
            amount = amount,
            descriptionDe = "Kapitaleinlage durch Oberbefehlshaber (+$newShares GAR-Aktien)",
            categoryDe = "Kapitalerhöhung"
        )
        val cur = s.personal.holdings["gar"]
        val totalPlayerShares = (cur?.shares ?: 0L) + newShares
        val avgCost = if (cur != null) ((cur.shares * cur.averageCostBasis) + amount) / totalPlayerShares else gar.currentPrice
        val updatedGar = s.garCompany()!!.copy(totalShares = gar.totalShares + newShares)
        return s.copy(
            personal = s.personal.copy(holdings = s.personal.holdings + ("gar" to StockHolding("gar", totalPlayerShares, avgCost))),
            companies = s.companies + ("gar" to updatedGar)
        )
    }

    /**
     * Runs active automated trading strategies (DCA, Momentum, Mean-Reversion, Grid).
     */
    fun runAutoStrategies(state: SimulationState): SimulationState {
        var s = state
        val day = s.date.totalDaysElapsed
        val updatedStrategies = mutableListOf<AutoTradingStrategy>()
        for (strat in s.autoStrategies) {
            if (!strat.isActive || (day - strat.lastExecutedDay) < strat.intervalDays) {
                updatedStrategies += strat
                continue
            }
            val comp = s.companies[strat.companyId]
            if (comp == null || !comp.isListed) {
                updatedStrategies += strat
                continue
            }
            val qty = (strat.budgetPerExecution / comp.currentPrice).toLong().coerceAtLeast(1L)
            val candles = comp.candles
            val sma = if (candles.size >= 10) candles.takeLast(10).map { it.close }.average() else comp.currentPrice

            when (strat.type) {
                AutoStrategyType.DCA -> {
                    s = submitOrder(s, comp.id, "player", strat.ownerType, OrderSide.BUY, OrderType.MARKET, qty)
                }
                AutoStrategyType.MOMENTUM -> {
                    if (comp.currentPrice > sma * 1.015) {
                        s = submitOrder(s, comp.id, "player", strat.ownerType, OrderSide.BUY, OrderType.MARKET, qty)
                    } else if (comp.currentPrice < sma * 0.985) {
                        s = submitOrder(s, comp.id, "player", strat.ownerType, OrderSide.SELL, OrderType.MARKET, qty)
                    }
                }
                AutoStrategyType.MEAN_REVERSION -> {
                    if (comp.currentPrice < sma * 0.97) {
                        s = submitOrder(s, comp.id, "player", strat.ownerType, OrderSide.BUY, OrderType.MARKET, qty)
                    } else if (comp.currentPrice > sma * 1.03) {
                        s = submitOrder(s, comp.id, "player", strat.ownerType, OrderSide.SELL, OrderType.MARKET, qty)
                    }
                }
                AutoStrategyType.GRID -> {
                    if (strat.lowerThreshold > 0.0 && comp.currentPrice <= strat.lowerThreshold) {
                        s = submitOrder(s, comp.id, "player", strat.ownerType, OrderSide.BUY, OrderType.MARKET, qty)
                    } else if (strat.upperThreshold > 0.0 && comp.currentPrice >= strat.upperThreshold) {
                        s = submitOrder(s, comp.id, "player", strat.ownerType, OrderSide.SELL, OrderType.MARKET, qty)
                    }
                }
            }
            updatedStrategies += strat.copy(lastExecutedDay = day)
        }
        return s.copy(autoStrategies = updatedStrategies)
    }

    /**
     * End-of-day candle finalization, market-maker refresh, and index recalculation.
     */
    fun finalizeTradingDay(state: SimulationState): SimulationState {
        val day = state.date.totalDaysElapsed
        val updatedCompanies = state.companies.mapValues { (_, c) ->
            if (!c.isListed) {
                if (c.availableFromYear <= state.date.year) c.copy(isListed = true) else c
            } else {
                val candle = Candle(
                    dayIndex = day,
                    open = c.previousClosePrice,
                    high = max(c.dayHigh, max(c.previousClosePrice, c.currentPrice)),
                    low = min(c.dayLow, min(c.previousClosePrice, c.currentPrice)),
                    close = c.currentPrice,
                    volume = c.dayVolume
                )
                c.copy(
                    previousClosePrice = c.currentPrice,
                    dayHigh = c.currentPrice,
                    dayLow = c.currentPrice,
                    dayVolume = 0L,
                    candles = (c.candles + candle).takeLast(180)
                )
            }
        }

        // Recalculate sector & composite indices
        val updatedIndices = state.sectorIndices.map { idx ->
            val members = updatedCompanies.values.filter { it.isListed && (idx.sector == null || it.sector == idx.sector) }
            val avgRatio = if (members.isNotEmpty()) {
                members.map { it.currentPrice / it.ipoPrice.coerceAtLeast(1.0) }.average()
            } else 1.0
            val newVal = idx.baseValue * avgRatio
            idx.copy(
                previousValue = idx.currentValue,
                currentValue = newVal,
                history = (idx.history + newVal).takeLast(90)
            )
        }

        // Prune stale market-maker orders so book stays fresh around new prices
        val nonMmOrders = state.openOrders.filter { it.ownerType != OrderOwnerType.MARKET_MAKER }

        return state.copy(
            companies = updatedCompanies,
            sectorIndices = updatedIndices,
            openOrders = nonMmOrders
        )
    }

    fun getOrderBookSnapshot(state: SimulationState, companyId: String): OrderBookSnapshot {
        val company = state.companies[companyId]
        val refPrice = company?.currentPrice ?: 100.0
        val relevant = state.openOrders.filter { it.companyId == companyId && it.type == OrderType.LIMIT && it.remainingQuantity > 0 }

        val bids = relevant.filter { it.side == OrderSide.BUY && it.limitPrice != null }
            .groupBy { ((it.limitPrice!! * 100).toLong() / 100.0) }
            .map { (p, list) -> OrderBookLevel(p, list.sumOf { it.remainingQuantity }, list.size) }
            .sortedByDescending { it.price }
            .take(8)

        val asks = relevant.filter { it.side == OrderSide.SELL && it.limitPrice != null }
            .groupBy { ((it.limitPrice!! * 100).toLong() / 100.0) }
            .map { (p, list) -> OrderBookLevel(p, list.sumOf { it.remainingQuantity }, list.size) }
            .sortedBy { it.price }
            .take(8)

        val bestBid = bids.firstOrNull()?.price ?: (refPrice * 0.997)
        val bestAsk = asks.firstOrNull()?.price ?: (refPrice * 1.003)
        val spread = (bestAsk - bestBid).coerceAtLeast(0.0)
        val spreadPct = if (bestAsk > 0.0) (spread / bestAsk) * 100.0 else 0.0

        return OrderBookSnapshot(companyId, bids, asks, bestBid, bestAsk, spread, spreadPct)
    }

    fun computeTechnicalIndicators(candles: List<Candle>): TechnicalIndicators {
        val closes = candles.map { it.close }
        val n = closes.size
        val sma20 = MutableList<Double?>(n) { null }
        val ema12 = MutableList<Double?>(n) { null }
        val rsi14 = MutableList<Double?>(n) { null }
        val bbUpper = MutableList<Double?>(n) { null }
        val bbLower = MutableList<Double?>(n) { null }
        val macd = MutableList<Double?>(n) { null }

        if (n == 0) return TechnicalIndicators(sma20, ema12, rsi14, bbUpper, bbLower, macd)

        // EMA12 & EMA26 for MACD
        val k12 = 2.0 / 13.0
        val k26 = 2.0 / 27.0
        var e12 = closes[0]
        var e26 = closes[0]
        for (i in 0 until n) {
            e12 = if (i == 0) closes[0] else closes[i] * k12 + e12 * (1.0 - k12)
            e26 = if (i == 0) closes[0] else closes[i] * k26 + e26 * (1.0 - k26)
            ema12[i] = e12
            if (i >= 12) macd[i] = e12 - e26
        }

        // SMA20 + Bollinger Bands
        for (i in 0 until n) {
            if (i >= 19) {
                val window = closes.subList(i - 19, i + 1)
                val mean = window.average()
                val variance = window.map { (it - mean) * (it - mean) }.average()
                val sd = sqrt(variance)
                sma20[i] = mean
                bbUpper[i] = mean + 2.0 * sd
                bbLower[i] = (mean - 2.0 * sd).coerceAtLeast(0.0)
            }
        }

        // RSI14
        for (i in 14 until n) {
            var gains = 0.0
            var losses = 0.0
            for (j in (i - 13)..i) {
                val diff = closes[j] - closes[j - 1]
                if (diff > 0) gains += diff else losses -= diff
            }
            val avgGain = gains / 14.0
            val avgLoss = losses / 14.0
            rsi14[i] = if (avgLoss == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgGain / avgLoss))
        }

        return TechnicalIndicators(sma20, ema12, rsi14, bbUpper, bbLower, macd)
    }
}

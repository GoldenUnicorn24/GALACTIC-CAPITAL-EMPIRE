package com.gar.galacticcapital.sim.model

import kotlinx.serialization.Serializable

@Serializable
data class LlmEndpointConfig(
    val enabled: Boolean = false,
    val baseUrl: String = "https://api.openai.com/v1/chat/completions",
    val modelName: String = "llama3.1",
    val allowLocalHttp: Boolean = false
)

@Serializable
data class SimulationState(
    val schemaVersion: Int = 3,
    val saveSlotName: String = "Kampagne 22 VSY",
    val lastSavedEpochMs: Long = 0L,
    val date: GalacticDate = GalacticDate(),
    val rng: DeterministicRng = DeterministicRng(),
    val config: StartConfiguration = StartConfiguration(),
    val gameMode: GameMode = GameMode.SIMULATION,
    val allowOfflineProgression: Boolean = false,
    val savedSpeed: SimulationSpeed = SimulationSpeed.PAUSED,
    val llmConfig: LlmEndpointConfig = LlmEndpointConfig(),
    val nextIdCounter: Long = 10_000L,

    // Accounts & Corporate
    val personal: PersonalAccount = PersonalAccount(),
    val gar: GarCorporateState = GarCorporateState(),

    // Galactic Stock Market & Trading Engine
    val companies: Map<String, Company> = emptyMap(),
    val sectorIndices: List<SectorIndex> = emptyList(),
    val openOrders: List<Order> = emptyList(),
    val tradeHistory: List<TradeExecution> = emptyList(),
    val shortPositions: List<ShortPosition> = emptyList(),
    val marginPositions: List<MarginPosition> = emptyList(),
    val autoStrategies: List<AutoTradingStrategy> = emptyList(),
    val otcOffers: List<OtcBlockOffer> = emptyList(),

    // Additional Financial Markets
    val bonds: Map<String, Bond> = emptyMap(),
    val commodities: Map<CommodityType, CommodityMarket> = emptyMap(),
    val etfs: Map<String, EtfFund> = emptyMap(),
    val currencies: Map<String, CurrencyPair> = emptyMap(),
    val realEstate: Map<String, RealEstateAsset> = emptyMap(),
    val banks: List<BankEntity> = emptyList(),
    val insurers: List<InsuranceCompany> = emptyList(),
    val loans: List<LoanContract> = emptyList(),
    val insurancePolicies: List<InsurancePolicy> = emptyList(),

    // AI Investors & Governance
    val aiInvestors: Map<String, AiInvestor> = emptyMap(),
    val marketMaker: MarketParticipant = MarketParticipant(85_000_000.0),
    val retailAccount: MarketParticipant = MarketParticipant(45_000_000.0),
    val brokerageFees: Double = 0.0,
    val exchangeInitialized: Boolean = false,
    val retailPool: RetailInvestorPool = RetailInvestorPool(),
    val shareholderMeetings: List<ShareholderMeeting> = emptyList(),
    val investorMessages: List<InvestorMessage> = emptyList(),

    // Military, Fleet & Shipyards
    val shipClasses: Map<String, ShipClassSpec> = emptyMap(),
    val ships: Map<String, ShipInstance> = emptyMap(),
    val fleets: Map<String, Fleet> = emptyMap(),
    val shipyards: Map<String, Shipyard> = emptyMap(),
    val buildOrders: List<ShipBuildOrder> = emptyList(),
    val shipAuctions: List<ShipAuctionListing> = emptyList(),
    val battles: List<BattleRecord> = emptyList(),
    val career: CareerState? = null,
    val blueprints: Map<String, ProductBlueprint> = emptyMap(),
    val productFactories: Map<String, ProductFactory> = emptyMap(),
    val productionRuns: List<ProductionRun> = emptyList(),
    val deliveredProducts: Map<String, Map<String, Int>> = emptyMap(),
    val commandOrganizationId: String = "gar",
    val commandFaction: FactionId = FactionId.GAR,
    val hasMilitaryCommand: Boolean = true,
    val commandHomePlanetId: String = "coruscant",
    val organizationAccounts: Map<String, GarCorporateState> = emptyMap(),
    val shipConstructionLicenses: List<ShipConstructionLicense> = emptyList(),

    // Galaxy, Trade & Logistics
    val planets: Map<String, Planet> = emptyMap(),
    val hyperlanes: List<Hyperlane> = emptyList(),
    val regionalMarkets: Map<String, RegionalMarket> = emptyMap(),
    val tradeRoutes: List<TradeRoute> = emptyList(),
    val warehouses: List<Warehouse> = emptyMap<String, Warehouse>().values.toList(),
    val supplyContracts: List<SupplyContract> = emptyList(),

    // Politics, Diplomacy & Crises
    val republicStability: Double = 0.72,
    val senateApprovalForGar: Double = 0.68,
    val galacticInflationAnnual: Double = 0.024,
    val baseCentralBankRate: Double = 0.045,
    val politicalFactions: List<PoliticalFaction> = emptyList(),
    val senateBills: List<SenateBill> = emptyList(),
    val treaties: List<DiplomaticTreaty> = emptyList(),
    val crises: List<PoliticalCrisis> = emptyList(),

    // News, Command Staff, Research, Chronicle & Editor Audit
    val news: List<NewsArticle> = emptyList(),
    val staff: List<StaffAdvisor> = emptyList(),
    val staffRecommendations: List<StaffRecommendation> = emptyList(),
    val researchProjects: List<ResearchProject> = emptyList(),
    val chronicle: List<ChronicleEvent> = emptyList(),
    val editorAuditLog: List<EditorAuditEntry> = emptyList()
) {
    fun organizationAccount(id: String = commandOrganizationId): GarCorporateState? =
        if (id == "gar") gar else organizationAccounts[id]

    fun withOrganizationAccount(id: String, account: GarCorporateState): SimulationState {
        if (id == "gar") return copy(gar = account)
        val accounts = organizationAccounts + (id to account)
        val listing = companies[id] ?: return copy(organizationAccounts = accounts)
        val statement = com.gar.galacticcapital.sim.engine.AccountingEngine.computeStatements(account, date.totalDaysElapsed)
        val updated = listing.copy(cash = account.treasuryCash, totalAssets = statement.totalAssets,
            totalDebt = statement.totalLiabilities, quarterlyRevenue = statement.totalRevenue,
            quarterlyExpenses = statement.totalExpenses, quarterlyNetIncome = statement.netIncome)
        return copy(organizationAccounts = accounts, companies = companies + (id to updated))
    }

    fun nextId(prefix: String): Pair<String, Long> = "${prefix}_${nextIdCounter}" to (nextIdCounter + 1L)

    fun privateStockPortfolioValue(): Double {
        return personal.holdings.values.sumOf { h ->
            val price = companies[h.companyId]?.currentPrice ?: 0.0
            h.shares * price
        }
    }

    fun privateBondsValue(): Double {
        return personal.bondPositions.sumOf { pos ->
            val price = bonds[pos.bondId]?.marketPrice ?: 0.0
            pos.quantity * price
        }
    }

    fun privateEtfsValue(): Double {
        return personal.etfHoldings.entries.sumOf { (etfId, qty) ->
            val nav = etfs[etfId]?.navPrice ?: 0.0
            qty * nav
        }
    }

    fun privateRealEstateValue(): Double {
        return personal.realEstateIds.sumOf { id -> realEstate[id]?.marketValue ?: 0.0 }
    }

    fun privateEquityValue(): Double {
        return personal.privateEquityStakes
            .filter { it.ownerType == OrderOwnerType.PLAYER_PRIVATE }
            .sumOf { it.currentValuation }
    }

    fun personalTotalNetWorth(): Double {
        val fxValue = personal.currencyBalances.entries.sumOf { (code, amt) ->
            val rate = currencies[code]?.rateToRepublicCredit ?: 1.0
            amt * rate
        }
        val commodityValue = commodities.values.sumOf { it.privateInventory * it.galacticSpotPrice }
        val marginEquity = marginPositions.sumOf { (companies[it.companyId]?.currentPrice ?: it.entryPrice) * it.quantity - it.borrowedAmount }
        val shortEquity = shortPositions.sumOf { it.collateralLocked + (it.entryPrice - (companies[it.companyId]?.currentPrice ?: it.entryPrice)) * it.quantity }
        return personal.cash +
            privateStockPortfolioValue() +
            privateBondsValue() +
            privateEtfsValue() +
            privateRealEstateValue() +
            privateEquityValue() +
            fxValue +
            commodityValue + marginEquity + shortEquity -
            personal.privateLoansOutstanding
    }

    fun garCompany(): Company? = companies[gar.companyId]

    fun garMarketCap(): Double = garCompany()?.marketCap ?: 0.0

    fun garFleetBookValue(): Double =
        ships.values.filter { it.isPlayerControlled && it.status != ShipStatus.DESTROYED && it.status != ShipStatus.SCRAPPED }
            .sumOf { it.marketValue }

    fun garSubsidiariesMarketValue(): Double =
        gar.subsidiaryCompanyIds.sumOf { id -> companies[id]?.marketCap ?: 0.0 }

    fun garCorporateTotalAssets(): Double {
        val treasuryStocks = gar.treasuryHoldings.values.sumOf { h ->
            h.shares * (companies[h.companyId]?.currentPrice ?: 0.0)
        }
        val commoditiesVal = commodities.values.sumOf { it.garInventory * it.galacticSpotPrice }
        val shipyardVal = shipyards.values.filter { it.isGarOwned }.sumOf { it.marketValue }
        val garRealEstateVal = realEstate.values.filter { it.ownerType == OrderOwnerType.GAR_TREASURY }.sumOf { it.marketValue }
        return gar.treasuryCash + treasuryStocks + commoditiesVal + garFleetBookValue() + shipyardVal + garRealEstateVal
    }

    fun playerOwnershipOfGarPercent(): Double {
        val garComp = garCompany() ?: return 0.0
        val playerShares = personal.holdings[gar.companyId]?.shares ?: 0L
        if (garComp.totalShares <= 0L) return 0.0
        return (playerShares.toDouble() / garComp.totalShares.toDouble()) * 100.0
    }
}

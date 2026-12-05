package com.gar.galacticcapital.sim.data

import com.gar.galacticcapital.sim.engine.AccountingEngine
import com.gar.galacticcapital.sim.model.*

object SeedWorldBuilder {

    fun createNewWorld(config: StartConfiguration = StartConfiguration(), slotName: String = "Kampagne 22 VSY"): SimulationState {
        val rng = DeterministicRng(config.randomSeed)
        val startDate = GalacticDate(year = config.startYear, month = 1, day = 1, totalDaysElapsed = 0L)

        val companies = SeedCompanies.buildCompanies(config, rng)
        val shipClasses = SeedShipsAndPlanets.buildShipClasses()
        val planets = SeedShipsAndPlanets.buildPlanets()
        val hyperlanes = SeedShipsAndPlanets.buildHyperlanes()
        val shipyards = SeedShipsAndPlanets.buildInitialShipyards()

        // Personal account: strictly separated private cash & 60% GAR shares
        val garCompany = companies.getValue("gar")
        val playerGarShares = (garCompany.totalShares * (config.playerOwnershipPercent / 100.0)).toLong()
        val personal = PersonalAccount(
            commanderName = config.commanderName,
            cash = config.privateInitialCash,
            holdings = mapOf(
                "gar" to StockHolding("gar", playerGarShares, config.garIpoPrice)
            ),
            currencyBalances = mapOf("CRED" to 0.0, "MGN" to 0.0),
            watchlistCompanyIds = listOf("gar", "kdy", "rothana", "cec", "igbc", "tf", "blastech", "sienar", "rendili", "incom")
        )

        // Starter GAR fleet (NO Venators by default unless explicitly enabled in config!)
        val ships = mutableMapOf<String, ShipInstance>()
        fun addShip(id: String, serial: String, name: String, classId: String, fleetId: String, planetId: String, commander: String, isPlayer: Boolean = true, faction: FactionId = FactionId.GAR) {
            val spec = shipClasses.getValue(classId)
            ships[id] = ShipInstance(
                id = id,
                serialNumber = serial,
                name = name,
                classId = classId,
                ownerFaction = faction,
                isPlayerControlled = isPlayer,
                buildYear = config.startYear,
                manufacturerName = spec.manufacturerName,
                acquisitionCost = spec.baseCostCredits,
                marketValue = spec.baseCostCredits * 0.96,
                hullCondition = 1.0,
                crewCount = spec.crewRequired,
                commanderName = commander,
                dailyUpkeep = spec.dailyUpkeepCredits,
                fleetId = fleetId,
                locationPlanetId = planetId,
                status = ShipStatus.ACTIVE,
                serviceHistory = listOf("22 VSY: Indienststellung bei der Grand Army of the Republic")
            )
        }

        addShip("ship_gar_1", "GAR-ACC-001", "RAS Prosecutor", "acclamator_1", "fleet_1", "coruscant", "Kpt. Gilad Pellaeon")
        addShip("ship_gar_2", "GAR-ACC-002", "RAS Nivellation", "acclamator_1", "fleet_1", "coruscant", "Kpt. Terrinald Screed")
        addShip("ship_gar_3", "GAR-ARQ-001", "RAS Vigilant", "arquitens_light", "fleet_1", "coruscant", "Kmdr. Wolffe")
        addShip("ship_gar_4", "GAR-ARQ-002", "RAS Halcyon", "arquitens_light", "fleet_1", "coruscant", "Kmdr. Cody")
        addShip("ship_gar_5", "GAR-CON-001", "RAS Radiant VII-B", "consular_c70", "fleet_1", "coruscant", "Kpt. Antilles")
        addShip("ship_gar_6", "GAR-CR90-001", "RAS Corellian Spear", "cr90_corvette", "fleet_2", "anaxes", "Kpt. Tarkin")
        addShip("ship_gar_7", "GAR-FRT-001", "GAR Cargo Alpha", "action_vi", "fleet_log", "corellia", "Logistik-Offizier CT-4410")
        addShip("ship_gar_8", "GAR-FRT-002", "GAR Cargo Beta", "gr_75", "fleet_log", "kuat", "Logistik-Offizier CT-4412")
        addShip("ship_gar_9", "GAR-V19-SQ1", "Gold-Staffel (V-19)", "v19_torrent", "fleet_1", "coruscant", "Staffelführer Odd Ball")
        addShip("ship_gar_10", "GAR-YWG-SQ1", "Shadow-Staffel (Y-Wing)", "y_wing_btlb", "fleet_1", "coruscant", "Staffelführer Broadside")

        if (config.startWithVenators) {
            addShip("ship_gar_ven1", "GAR-VEN-001", "RAS Resolute", "venator_mk1", "fleet_1", "coruscant", "Admiral Wullf Yularen")
        }

        // Opposing CIS fleets for battle simulator & galactic conflicts
        addShip("ship_cis_1", "CIS-PRV-001", "Invisible Hand", "providence_carrier", "fleet_cis_1", "geonosis", "General Grievous", false, FactionId.CIS)
        addShip("ship_cis_2", "CIS-MUN-001", "Banking Sovereign", "munificent_frigate", "fleet_cis_1", "geonosis", "Admiral Trench", false, FactionId.CIS)
        addShip("ship_cis_3", "CIS-REC-001", "Separatist Fury", "recusant_light", "fleet_cis_1", "geonosis", "Taktikdroide T-14", false, FactionId.CIS)
        addShip("ship_cis_4", "CIS-LUC-001", "Saak'ak II", "lucrehulk_battleship", "fleet_cis_2", "raxus", "Kpt. Daultay Dofine", false, FactionId.CIS)
        addShip("ship_cis_5", "CIS-MUN-002", "Muunilinst Guard", "munificent_frigate", "fleet_cis_2", "raxus", "Taktikdroide T-29", false, FactionId.CIS)

        val fleets = mapOf(
            "fleet_1" to Fleet("fleet_1", "1. Kernwelten-Flotte (Open Circle)", FactionId.GAR, "Admiral Wullf Yularen", "coruscant", ships.values.filter { it.fleetId == "fleet_1" }.map { it.id }, groundTroopRegiments = 24, missionDe = "Kernwelten-Sicherung"),
            "fleet_2" to Fleet("fleet_2", "2. Sektor-Aufklärungsflotte", FactionId.GAR, "Kapitän Wilhuff Tarkin", "anaxes", ships.values.filter { it.fleetId == "fleet_2" }.map { it.id }, groundTroopRegiments = 8, missionDe = "Werft- und Routenschutz"),
            "fleet_log" to Fleet("fleet_log", "GAR Logistik-Konvoiflotte", FactionId.GAR, "General Brenn Halcyon", "corellia", ships.values.filter { it.fleetId == "fleet_log" }.map { it.id }, groundTroopRegiments = 2, missionDe = "Versorgungskonvois"),
            "fleet_cis_1" to Fleet("fleet_cis_1", "CIS Geonosis-Kampfgruppe", FactionId.CIS, "Admiral Trench", "geonosis", ships.values.filter { it.fleetId == "fleet_cis_1" }.map { it.id }, groundTroopRegiments = 40, missionDe = "Outer-Rim-Blockade"),
            "fleet_cis_2" to Fleet("fleet_cis_2", "CIS Raxus-Heimatflotte", FactionId.CIS, "General Grievous", "raxus", ships.values.filter { it.fleetId == "fleet_cis_2" }.map { it.id }, groundTroopRegiments = 35, missionDe = "Konföderations-Verteidigung")
        )

        // Initial GAR divisions
        val divisions = listOf(
            CorporateDivision(DivisionId.GAR_NAVY, 6_000_000.0, assetValue = ships.values.filter { it.isPlayerControlled }.sumOf { it.marketValue }, personnelCount = 240_000L, efficiencyRating = 0.88),
            CorporateDivision(DivisionId.GAR_GROUND, 4_500_000.0, assetValue = 12_000_000.0, personnelCount = 650_000L, efficiencyRating = 0.90),
            CorporateDivision(DivisionId.GAR_LOGISTICS, 2_500_000.0, assetValue = 6_000_000.0, personnelCount = 120_000L, efficiencyRating = 0.86),
            CorporateDivision(DivisionId.GAR_INDUSTRIES, 3_000_000.0, assetValue = 18_000_000.0, personnelCount = 95_000L, efficiencyRating = 0.87),
            CorporateDivision(DivisionId.GAR_CAPITAL, 2_000_000.0, assetValue = 5_000_000.0, personnelCount = 4_200L, efficiencyRating = 0.92),
            CorporateDivision(DivisionId.GAR_RESEARCH, 1_500_000.0, assetValue = 4_000_000.0, personnelCount = 18_000L, efficiencyRating = 0.89),
            CorporateDivision(DivisionId.GAR_INTELLIGENCE, 1_000_000.0, assetValue = 2_000_000.0, personnelCount = 14_000L, efficiencyRating = 0.85),
            CorporateDivision(DivisionId.GAR_TRADING, 1_500_000.0, assetValue = 3_000_000.0, personnelCount = 6_500L, efficiencyRating = 0.88),
            CorporateDivision(DivisionId.GAR_INFRASTRUCTURE, 2_000_000.0, assetValue = 10_000_000.0, personnelCount = 52_000L, efficiencyRating = 0.84)
        )

        // Opening Double-Entry Ledger for GAR
        val fleetBook = ships.values.filter { it.isPlayerControlled }.sumOf { it.marketValue }
        val shipyardBook = shipyards.values.filter { it.isGarOwned }.sumOf { it.marketValue }
        val garState = AccountingEngine.createOpeningGarState(
            initialCash = config.garInitialLiquidity,
            initialFleetAndFixedAssets = fleetBook + shipyardBook,
            divisions = divisions,
            dateFormatted = startDate.formatGerman()
        )

        // Sector Indices
        val sectorIndices = buildList {
            add(SectorIndex("idx_galactic_100", "Galactic 100 Composite", null, 1000.0, 1000.0, 1000.0, List(20) { 980.0 + it }))
            SectorType.entries.forEach { sec ->
                add(SectorIndex("idx_${sec.name.lowercase()}", "${sec.labelDe} Index", sec, 1000.0, 1000.0, 1000.0, List(20) { 990.0 + it * 0.5 }))
            }
        }

        // Commodities (12 trade goods)
        val commodities = CommodityType.entries.associateWith { c ->
            CommodityMarket(
                type = c,
                galacticSpotPrice = c.basePrice,
                previousPrice = c.basePrice,
                globalSupply = 100_000.0,
                globalDemand = 100_000.0,
                garInventory = when (c) {
                    CommodityType.DURASTEEL -> 2_400.0
                    CommodityType.REACTOR_COMPONENTS -> 180.0
                    CommodityType.ELECTRONICS -> 450.0
                    CommodityType.RARE_METALS -> 220.0
                    CommodityType.HYPERFUEL -> 1_800.0
                    CommodityType.BACTA -> 350.0
                    CommodityType.SPARE_PARTS -> 900.0
                    else -> 250.0
                },
                privateInventory = 0.0,
                priceHistory = List(20) { c.basePrice * (0.97 + (it / 20.0) * 0.03) }
            )
        }

        // Bonds (Government & Corporate)
        val bonds = listOf(
            Bond("bond_rep_10y", "Republikanische Kriegsanleihe 22 VSY (10J)", "rep_treasury", "Galaktische Republik", BondType.GOVERNMENT, 1_000.0, 0.048, 1_000.0, 3600L, "AA+"),
            Bond("bond_rep_5y", "Republikanische Schatzanweisung (5J)", "rep_treasury", "Galaktische Republik", BondType.GOVERNMENT, 1_000.0, 0.041, 1_000.0, 1800L, "AAA"),
            Bond("bond_alderaan", "Alderaan Friedens- & Aufbauanleihe", "alderaan", "Königshaus Alderaan", BondType.GOVERNMENT, 1_000.0, 0.036, 1_000.0, 2400L, "AAA"),
            Bond("bond_kdy", "Kuat Drive Yards Industrieanleihe", "kdy", "Kuat Drive Yards", BondType.CORPORATE, 1_000.0, 0.056, 1_000.0, 1800L, "AA"),
            Bond("bond_igbc", "IGBC Muunilinst Gold-Anleihe", "igbc", "InterGalactic Banking Clan", BondType.CORPORATE, 1_000.0, 0.052, 1_000.0, 2160L, "AA"),
            Bond("bond_cec", "Corellian Engineering Werftanleihe", "cec", "Corellian Engineering Corp.", BondType.CORPORATE, 1_000.0, 0.061, 1_000.0, 1440L, "A+"),
            Bond("bond_tf", "Trade Federation Frachtanleihe", "tf", "Trade Federation", BondType.CORPORATE, 1_000.0, 0.064, 1_000.0, 1440L, "A"),
            Bond("bond_cis_war", "CIS Konföderations-Rüstungsanleihe", "cis_senate", "Konföderation Unabhängiger Systeme", BondType.GOVERNMENT, 1_000.0, 0.078, 985.0, 1800L, "BBB")
        ).associateBy { it.id }

        // ETFs & Sector Funds
        val etfs = listOf(
            EtfFund("etf_gal100", "GAL100", "Galactic 100 Core ETF", null, companies.values.filter { it.isListed }.take(30).map { it.id }, 100.0, 100.0),
            EtfFund("etf_ship", "SHIP", "Galactic Shipbuilding & Yards ETF", SectorType.SHIPBUILDING, companies.values.filter { it.sector == SectorType.SHIPBUILDING && it.isListed }.map { it.id }, 150.0, 150.0),
            EtfFund("etf_def", "DEFE", "Republic Defense & Ordnance ETF", SectorType.DEFENSE, companies.values.filter { (it.sector == SectorType.DEFENSE || it.sector == SectorType.WEAPONS) && it.isListed }.map { it.id }, 125.0, 125.0),
            EtfFund("etf_bank", "BANK", "InterGalactic Banking & Finance ETF", SectorType.BANKING, companies.values.filter { it.sector == SectorType.BANKING && it.isListed }.map { it.id }, 180.0, 180.0),
            EtfFund("etf_res", "RESX", "Galactic Commodities & Energy ETF", SectorType.MINING, companies.values.filter { (it.sector == SectorType.MINING || it.sector == SectorType.ENERGY) && it.isListed }.map { it.id }, 110.0, 110.0)
        ).associateBy { it.id }

        // FX Currencies
        val currencies = listOf(
            CurrencyPair("CRED", "Republikanischer Credit (Leitwährung)", FactionId.REPUBLIC, 1.0, 1.0, 0.95, List(15) { 1.0 }),
            CurrencyPair("MGN", "Muunilinst Gold-Deckungsnote", FactionId.BANKING_CLAN, 1.42, 1.42, 0.92, List(15) { 1.40 + it * 0.001 }),
            CurrencyPair("CDAT", "CIS Konföderations-Datarie", FactionId.CIS, 0.78, 0.78, 0.72, List(15) { 0.80 - it * 0.001 }),
            CurrencyPair("WUP", "Hutt Wupiupi (Outer Rim)", FactionId.HUTT_CARTEL, 0.62, 0.62, 0.68, List(15) { 0.62 }),
            CurrencyPair("CCRN", "Corellianische Handelskrone", FactionId.REPUBLIC, 1.15, 1.15, 0.89, List(15) { 1.14 + it * 0.0005 })
        ).associateBy { it.code }

        // Real Estate & Space Stations
        val realEstate = listOf(
            RealEstateAsset("re_gar_hq", "GAR Oberkommando-Komplex Coruscant", RealEstateKind.HEADQUARTERS, "coruscant", OrderOwnerType.GAR_TREASURY, 12_000_000.0, 12_000_000.0, 0.0, 14_000.0, "station_hq"),
            RealEstateAsset("re_senate_tower", "Senatsdistrikt Finanz- & Handelsturm", RealEstateKind.TRADE_TOWER, "coruscant", null, 8_500_000.0, 8_500_000.0, 28_000.0, 7_500.0, "station_tower"),
            RealEstateAsset("re_denon_hub", "Denon Orbitaler Hyperraum-Umschlagknoten", RealEstateKind.ORBITAL_STATION, "denon", null, 14_000_000.0, 14_000_000.0, 48_000.0, 13_000.0, "station_orbital"),
            RealEstateAsset("re_kuat_dock", "Kuat Ring-Sektor 7 Wartungsstation", RealEstateKind.SHIPYARD_DOCK, "kuat", null, 16_500_000.0, 16_500_000.0, 56_000.0, 15_000.0, "station_shipyard"),
            RealEstateAsset("re_corellia_log", "Corellia Coronet Logistikzentrum", RealEstateKind.LOGISTICS_HUB, "corellia", null, 6_200_000.0, 6_200_000.0, 21_000.0, 5_500.0, "station_orbital"),
            RealEstateAsset("re_bespin_plat", "Bespin Plattform Aurek-9 (Tibanna)", RealEstateKind.MINING_COMPLEX, "bespin", null, 9_800_000.0, 9_800_000.0, 35_000.0, 9_000.0, "station_orbital")
        ).associateBy { it.id }

        // 105+ Individual Major AI Investors
        val aiInvestors = buildAiInvestors(companies, rng, playerGarShares)

        // Initial Trade Routes & Warehouses
        val tradeRoutes = listOf(
            TradeRoute("tr_1", "Corellia → Coruscant Durastahl-Express", "corellia", "coruscant", CommodityType.DURASTEEL, 350.0, listOf("ship_gar_7"), null, 4, 4, true),
            TradeRoute("tr_2", "Thyferra → Coruscant Bacta-Konvoi", "thyferra", "coruscant", CommodityType.BACTA, 80.0, listOf("ship_gar_8"), "fleet_2", 5, 5, true)
        )
        val warehouses = listOf(
            Warehouse("wh_coruscant", "coruscant", 50_000.0, mapOf(CommodityType.DURASTEEL to 1_200.0, CommodityType.BACTA to 200.0), 4_500.0),
            Warehouse("wh_anaxes", "anaxes", 40_000.0, mapOf(CommodityType.SPARE_PARTS to 800.0, CommodityType.HYPERFUEL to 1_000.0), 3_800.0)
        )

        // Politics & Galactic Senate
        val politicalFactions = listOf(
            PoliticalFaction("pf_loyalist", "Loyalisten-Komitee", 380, 0.82, "Erhalt der Republik, starke Verteidigung und Senatskontrolle"),
            PoliticalFaction("pf_militarist", "Republikanische Sicherheitsfraktion", 240, 0.90, "Aufrüstung der GAR, Kriegskredite und Flottenausbau"),
            PoliticalFaction("pf_commerce", "Kernwelten-Handelsblock", 210, 0.64, "Freihandel, niedrige Steuern, Unternehmensförderung"),
            PoliticalFaction("pf_pacifist", "Pazifistische Allianz (Alderaan/Mandalore)", 140, 0.38, "Friedensverhandlungen, Rüstungsbegrenzung, Diplomatie"),
            PoliticalFaction("pf_outerrim", "Outer-Rim-Koalition", 130, 0.52, "Infrastruktur im Outer Rim, faire Zölle, Konvoischutz")
        )
        val senateBills = listOf(
            SenateBill("bill_1", "GAR Flottenausbau-Kreditgesetz 22 VSY", "Bereitstellung von 15 Mio. Credits Kriegskredit für den Bau neuer Großkampfschiffe.", "Senatorin Padmé / Kanzlerbüro", "Rüstung & Finanzen", votingDay = 15L, warCreditAmount = 15_000_000.0, republicStabilityDelta = 0.02),
            SenateBill("bill_2", "Hyperraum-Handelsförderungsgesetz", "Senkung der Kernwelten-Zölle um 1% zur Stärkung der galaktischen Konjunktur.", "Kernwelten-Handelsblock", "Wirtschaft", votingDay = 30L, tariffDelta = -0.01, republicStabilityDelta = 0.03)
        )
        val treaties = listOf(
            DiplomaticTreaty("treaty_1", "Kuat-GAR Rahmenliefervertrag", FactionId.REPUBLIC, "Rüstungspartnerschaft", 0L, tradeBonusPercent = 5.0),
            DiplomaticTreaty("treaty_2", "Corellianisches Handels- & Eskortabkommen", FactionId.REPUBLIC, "Handelsabkommen", 0L, tradeBonusPercent = 4.0)
        )

        // 9 Command Staff Advisors
        val staff = StaffRole.entries.map { role ->
            StaffAdvisor(
                role = role,
                name = role.defaultName,
                loyalty = 0.88,
                competence = 0.91,
                delegatedAuthorityEnabled = false,
                delegationBudgetLimit = 1_500_000.0,
                lastBriefingDe = when (role) {
                    StaffRole.CFO -> "GAR-Startliquidität beträgt ${(config.garInitialLiquidity / 1_000_000.0).toInt()} Mio. Credits. Doppelte Buchführung aktiv, Verschuldung 0 Credits."
                    StaffRole.FLEET_ADMIRAL -> "Aufbauphase aktiv: Keine fertigen Venator-Zerstörer im Bestand. Empfehle sofortigen Ausbau über Kuat Drive Yards oder eigene Werft Anaxes."
                    StaffRole.ECONOMIC_ADVISOR -> "Galaktische Börsen stabil. Rüstungs- und Schiffbauwerte zeigen steigende Nachfrage durch die Krise im Outer Rim."
                    StaffRole.INTEL_CHIEF -> "CIS konzentriert Flottenverbände bei Geonosis und Raxus. Handelsföderation und Banking Clan erhöhen heimlich ihre Liquidität."
                    StaffRole.CHIEF_ANALYST -> "GAR-Aktie notiert zum Emissionspreis von ${config.garIpoPrice.toInt()} Credits. Free Float von ${100 - config.playerOwnershipPercent.toInt()}% wird aktiv von Großinvestoren beobachtet."
                    StaffRole.LOGISTICS_DIRECTOR -> "Zwei Nachschubrouten aktiv. Durastahl- und Reaktorkomponenten-Lager sollten vor Großbauprogrammen aufgestockt werden."
                    StaffRole.RESEARCH_DIRECTOR -> "Forschungsprogramme für Venator-Mk-II-Refit, Schildverstärkung und Hyperantrieb-Effizienz stehen zur Freigabe bereit."
                    StaffRole.IR_DIRECTOR -> "Über 100 galaktische Großinvestoren verfolgen den GAR-Börsengang. Regelmäßige Quartalsberichte stärken das Vertrauen."
                    StaffRole.POLITICAL_ADVISOR -> "Senatsmehrheit für den ersten Flottenkredit ist erreichbar. Eine stabile Republik verhindert autoritäre Notstandsgesetze."
                },
                lastBriefingDay = 0L
            )
        }

        // Research Projects
        val research = listOf(
            ResearchProject("res_venator_opt", "Venator-Bauzeitoptimierung", "Schiffbau", 3_500_000.0, 45, efficiencyBonus = 0.12),
            ResearchProject("res_shields", "Redundante Deflektorschilde Mk II", "Militärtechnik", 4_200_000.0, 50, efficiencyBonus = 0.10),
            ResearchProject("res_logistics", "Automatisierte Hyperraum-Logistik", "Logistik", 2_800_000.0, 35, efficiencyBonus = 0.10),
            ResearchProject("res_victory_accel", "Victory-Klasse Vorstudie (Alt-Timeline)", "Großkampfschiffe", 8_500_000.0, 90, unlocksShipClassId = "victory_1", efficiencyBonus = 0.08),
            ResearchProject("res_stealth", "Tarnfeld-Aufklärungsdoktrin", "Geheimdienst", 5_000_000.0, 60, unlocksShipClassId = "stealth_corvette", efficiencyBonus = 0.08)
        )

        // Opening News & Chronicle
        val openingNews = listOf(
            NewsArticle(
                id = "news_ipo_gar",
                dayIndex = 0L,
                dateFormatted = startDate.formatGerman(),
                titleDe = "Historischer Börsengang: Grand Army of the Republic (GAR) startet an der CGX",
                bodyDe = "Mit einem Emissionspreis von ${config.garIpoPrice.toInt()} Credits und einer Marktkapitalisierung von ${((config.garInitialShares * config.garIpoPrice) / 1_000_000.0).toInt()} Mio. Credits geht die Grand Army of the Republic heute an der Coruscant Galactic Exchange an die Börse. Der Oberbefehlshaber hält ${config.playerOwnershipPercent.toInt()}% der Anteile.",
                category = NewsCategory.AD_HOC,
                visibility = VisibilityLevel.PUBLIC,
                authorName = "HoloNet Financial News",
                affectedCompanyIds = listOf("gar", "kdy", "rothana"),
                sentimentImpact = 0.15,
                credibilityScore = 0.98,
                aiEvaluationDe = "Hohe Glaubwürdigkeit – starkes institutionelles Interesse an Rüstungs- und Werftwerten."
            ),
            NewsArticle(
                id = "news_cis_tensions",
                dayIndex = 0L,
                dateFormatted = startDate.formatGerman(),
                titleDe = "Spannungen im Outer Rim: CIS verstärkt Droidenproduktion auf Geonosis",
                bodyDe = "Geheimdienstberichte bestätigen massiv steigende Produktionszahlen bei Baktoid Armor Workshop und Hoersch-Kessel Drive. Anleger rechnen mit erhöhten Verteidigungsausgaben.",
                category = NewsCategory.POLITICAL,
                visibility = VisibilityLevel.PUBLIC,
                authorName = "Coruscant Strategic Monitor",
                affectedCompanyIds = listOf("baktoid", "hoersch_kessel", "gar", "blastech"),
                sentimentImpact = -0.05,
                credibilityScore = 0.90,
                aiEvaluationDe = "Geopolitische Unsicherheit stützt Verteidigungsaktien, belastet jedoch zivile Konsumwerte."
            )
        )

        val openingChronicle = listOf(
            ChronicleEvent(
                id = "chr_0",
                dayIndex = 0L,
                dateFormatted = startDate.formatGerman(),
                categoryDe = "Gründung",
                headlineDe = "Gründung & Börsengang der Grand Army of the Republic (22 VSY)",
                detailDe = "Startkapital GAR: ${(config.garInitialLiquidity / 1_000_000.0).toInt()} Mio. Cr | Privates Handelskapital: ${(config.privateInitialCash / 1_000_000.0).toInt()} Mio. Cr | Beteiligung: ${config.playerOwnershipPercent.toInt()}%."
            )
        )

        return SimulationState(
            saveSlotName = slotName,
            date = startDate,
            rng = rng,
            config = config,
            gameMode = config.gameMode,
            allowOfflineProgression = config.allowOfflineProgression,
            personal = personal,
            gar = garState,
            companies = companies,
            sectorIndices = sectorIndices,
            bonds = bonds,
            commodities = commodities,
            etfs = etfs,
            currencies = currencies,
            realEstate = realEstate,
            aiInvestors = aiInvestors,
            shipClasses = shipClasses,
            ships = ships,
            fleets = fleets,
            shipyards = shipyards,
            planets = planets,
            hyperlanes = hyperlanes,
            tradeRoutes = tradeRoutes,
            warehouses = warehouses,
            politicalFactions = politicalFactions,
            senateBills = senateBills,
            treaties = treaties,
            news = openingNews,
            staff = staff,
            researchProjects = research,
            chronicle = openingChronicle
        )
    }

    private fun buildAiInvestors(companies: Map<String, Company>, rng: DeterministicRng, playerGarShares: Long): Map<String, AiInvestor> {
        val named = listOf(
            Triple("San Hill", "muunilinst", FactionId.BANKING_CLAN),
            Triple("Nute Gunray", "cato_neimoidia", FactionId.TRADE_FEDERATION),
            Triple("Wat Tambor", "raxus", FactionId.CIS),
            Triple("Passel Argente", "coruscant", FactionId.CIS),
            Triple("Shu Mai", "felucia", FactionId.CIS),
            Triple("Wilhuff Tarkin", "eriadu", FactionId.REPUBLIC),
            Triple("Orson Krennic", "coruscant", FactionId.REPUBLIC),
            Triple("Bail Organa", "alderaan", FactionId.REPUBLIC),
            Triple("Mon Mothma", "chandrila", FactionId.REPUBLIC),
            Triple("Padmé Amidala", "naboo", FactionId.REPUBLIC),
            Triple("Kuat of Kuat", "kuat", FactionId.REPUBLIC),
            Triple("Baron Orman Tagge", "coruscant", FactionId.REPUBLIC),
            Triple("Lady Domina Tagge", "coruscant", FactionId.REPUBLIC),
            Triple("Raith Sienar", "lianna", FactionId.REPUBLIC),
            Triple("Walex Blissex", "rendili", FactionId.REPUBLIC),
            Triple("Lira Wessex", "kuat", FactionId.REPUBLIC),
            Triple("Lama Su", "kamino", FactionId.REPUBLIC),
            Triple("Taun We", "kamino", FactionId.REPUBLIC),
            Triple("Prinz Xizor", "coruscant", FactionId.INDEPENDENT),
            Triple("Jabba Desilijic Tiure", "nar_shaddaa", FactionId.HUTT_CARTEL),
            Triple("Gardulla Besadii", "nar_shaddaa", FactionId.HUTT_CARTEL),
            Triple("Herzogin Satine Kryze", "mandalore", FactionId.MANDALORE),
            Triple("Rush Clovis", "scipio", FactionId.BANKING_CLAN),
            Triple("Lott Dod", "cato_neimoidia", FactionId.TRADE_FEDERATION),
            Triple("Garm Bel Iblis", "corellia", FactionId.REPUBLIC),
            Triple("Mas Amedda", "coruscant", FactionId.REPUBLIC),
            Triple("Sly Moore", "coruscant", FactionId.REPUBLIC),
            Triple("Orn Free Taa", "ryloth", FactionId.REPUBLIC),
            Triple("Fang Zar", "coruscant", FactionId.REPUBLIC),
            Triple("Hego Damask Legacy Fund", "muunilinst", FactionId.BANKING_CLAN),
            Triple("Coruscant Sovereign Wealth", "coruscant", FactionId.REPUBLIC),
            Triple("Corellian Merchant Syndicate", "corellia", FactionId.REPUBLIC),
            Triple("Kuat Aristocratic Trust", "kuat", FactionId.REPUBLIC),
            Triple("Alderaan Civic Endowment", "alderaan", FactionId.REPUBLIC),
            Triple("Chandrila Pension Authority", "chandrila", FactionId.REPUBLIC),
            Triple("Scipio Reserve Capital", "scipio", FactionId.BANKING_CLAN),
            Triple("Sullustan Guild Investments", "sullust", FactionId.REPUBLIC),
            Triple("Mon Cala Maritime Capital", "mon_cala", FactionId.REPUBLIC),
            Triple("Fondor Industrial Partners", "fondor", FactionId.REPUBLIC),
            Triple("Corporate Sector Equity Fund", "bonadan", FactionId.CORPORATE_SECTOR)
        )

        val firstNames = listOf("Vane", "Kael", "Tarsis", "Seren", "Dax", "Liora", "Marek", "Valen", "Corin", "Nadia", "Brenn", "Talia", "Orin", "Sora", "Renn", "Cassian", "Alara", "Jarek", "Mira", "Torin")
        val lastNames = listOf("Voss", "Krell", "Halk", "Dorn", "Celchu", "Pellaeon", "Veers", "Motti", "Rieekan", "Dodonna", "Kast", "Bane-Vane", "Solusar", "Tion", "Sienar-Kast", "Naberrie", "Antilles", "Cracken", "Bel-Korr", "Vance")
        val planetIds = listOf("coruscant", "kuat", "corellia", "muunilinst", "alderaan", "cato_neimoidia", "naboo", "eriadu", "fondor", "sullust", "mon_cala", "lianna", "bonadan", "nar_shaddaa")
        val strategies = InvestorStrategy.entries
        val listedIds = companies.values.filter { it.isListed }.map { it.id }

        val result = mutableMapOf<String, AiInvestor>()
        val available = companies.mapValues { (id, company) ->
            (company.totalShares - if (id == "gar") playerGarShares else 0L).coerceAtLeast(0L) / 3
        }.toMutableMap()
        val totalCount = 105
        for (i in 0 until totalCount) {
            val (name, origin, faction) = if (i < named.size) {
                named[i]
            } else {
                val fn = firstNames[(i * 7) % firstNames.size]
                val ln = lastNames[(i * 11 + 3) % lastNames.size]
                val suffix = if (i % 3 == 0) " Capital" else if (i % 5 == 0) " Holdings" else ""
                Triple("$fn $ln$suffix", planetIds[i % planetIds.size], FactionId.entries[i % FactionId.entries.size])
            }
            val strat = strategies[i % strategies.size]
            val cash = 4_000_000.0 + rng.nextDouble() * 48_000_000.0
            val holdings = mutableMapOf<String, Long>()
            // Give each investor 3-6 initial stock positions
            val posCount = 3 + (i % 4)
            for (p in 0 until posCount) {
                val cid = listedIds[(i * 13 + p * 17) % listedIds.size]
                holdings[cid] = (holdings[cid] ?: 0L) + (500L + rng.nextInt(4_500)).toLong()
            }
            // Some investors hold GAR free float
            if (i % 3 == 0) {
                holdings["gar"] = (holdings["gar"] ?: 0L) + (2_500L + rng.nextInt(9_500)).toLong()
            }
            val initialHoldings = holdings.mapValues { (id, shares) ->
                val distributed = minOf(shares, available.getValue(id))
                available[id] = available.getValue(id) - distributed
                distributed
            }.filterValues { it > 0 }
            val trust = when (faction) {
                FactionId.REPUBLIC, FactionId.GAR -> 0.65 + rng.nextDouble() * 0.25
                FactionId.CIS -> 0.20 + rng.nextDouble() * 0.25
                else -> 0.45 + rng.nextDouble() * 0.30
            }
            val id = "inv_${i + 1}"
            result[id] = AiInvestor(
                id = id,
                name = name,
                originPlanetId = origin,
                factionId = faction,
                strategy = strat,
                cash = cash,
                riskAppetite = (0.25 + rng.nextDouble() * 0.70).coerceIn(0.15, 0.95),
                trustInPlayer = trust.coerceIn(0.05, 0.98),
                politicalInterestDe = when (faction) {
                    FactionId.REPUBLIC, FactionId.GAR -> "Stabile Republik & starke Verteidigung"
                    FactionId.CIS -> "Unabhängige Handelszonen & Deregulierung"
                    FactionId.BANKING_CLAN -> "Hohe Zinsmargen & Kreditnachfrage"
                    else -> "Profitable Handelsrouten & niedrige Zölle"
                },
                goalDe = when (strat) {
                    InvestorStrategy.DIVIDEND -> "Stabile Quartalsdividenden ≥ 3%"
                    InvestorStrategy.ACTIVIST -> "Einfluss auf Konzernstrategie & Aktienrückkäufe"
                    InvestorStrategy.DEFENSE_HAWK -> "Übergewichtung von Flotten- und Werftwerten"
                    InvestorStrategy.SHORT_SELLER -> "Profitieren von überbewerteten Krisenkonzernen"
                    else -> "Langfristiger galaktischer Vermögensaufbau"
                },
                holdings = initialHoldings,
                isHostile = faction == FactionId.CIS && strat == InvestorStrategy.ACTIVIST
            )
        }
        return result
    }
}

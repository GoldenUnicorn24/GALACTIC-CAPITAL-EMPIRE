package com.gar.galacticcapital.sim.data

import com.gar.galacticcapital.sim.model.*

object SeedCompanies {

    private data class CompanyTemplate(
        val id: String,
        val ticker: String,
        val name: String,
        val sector: SectorType,
        val exchange: ExchangeId,
        val faction: FactionId,
        val hqPlanet: String,
        val price: Double,
        val shares: Long,
        val cashRatio: Double,
        val debtRatio: Double,
        val margin: Double,
        val growth: Double,
        val divYield: Double,
        val availableYear: Int = -22,
        val altTimeline: Boolean = false,
        val logoKey: String = "logo_corp",
        val desc: String
    )

    fun buildCompanies(config: StartConfiguration, rng: DeterministicRng): Map<String, Company> {
        val list = mutableListOf<Company>()

        // 1. GAR – Grand Army of the Republic (Player majority-owned IPO)
        val garShares = config.garInitialShares
        val garPrice = config.garIpoPrice
        val garCash = config.garInitialLiquidity
        val garMarketCap = garShares * garPrice
        val playerShares = (garShares * (config.playerOwnershipPercent / 100.0)).toLong()
        list += Company(
            id = "gar",
            ticker = "GAR",
            name = "Grand Army of the Republic",
            sector = SectorType.DEFENSE,
            exchangeId = ExchangeId.CORUSCANT_GALACTIC,
            factionId = FactionId.GAR,
            headquartersPlanetId = "coruscant",
            descriptionDe = "Oberkommando und börsennotierter Verteidigungskonzern der Galaktischen Republik (Gründung & IPO 22 VSY).",
            availableFromYear = -22,
            isAltTimeline = true,
            logoAssetKey = "emblem_gar",
            customLogoPrimaryHex = 0xFF38BDF8,
            customLogoSecondaryHex = 0xFFDC2626,
            totalShares = garShares,
            freeFloatShares = (garShares - playerShares).coerceAtLeast(0L),
            currentPrice = garPrice,
            previousClosePrice = garPrice,
            ipoPrice = garPrice,
            cash = garCash,
            totalAssets = garCash + 80_000_000.0,
            totalDebt = 0.0,
            quarterlyRevenue = 18_500_000.0,
            quarterlyExpenses = 14_200_000.0,
            quarterlyNetIncome = 4_300_000.0,
            dividendYieldAnnual = 0.015,
            annualGrowthRate = 0.14,
            volatility = 0.028,
            creditRating = "AA-",
            reputation = 0.82,
            employeeCount = 1_200_000L,
            contractBacklog = 45_000_000.0,
            candles = initialCandles(garPrice, 0.022, rng)
        )

        val canonTemplates = listOf(
            // Major Canon Megacorps (Explicitly requested)
            CompanyTemplate("kdy", "KDY", "Kuat Drive Yards", SectorType.SHIPBUILDING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 412.5, 4_500_000L, 0.16, 0.22, 0.21, 0.11, 0.024, -22, false, "logo_kdy", "Größter Großkampfschiff-Hersteller der Galaxis; Entwickler der Venator- und Acclamator-Linien."),
            CompanyTemplate("rothana", "RHE", "Rothana Heavy Engineering", SectorType.SHIPBUILDING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "rothana", 268.0, 2_200_000L, 0.18, 0.19, 0.24, 0.15, 0.018, -22, false, "logo_rothana", "Spezialtochter für geheime GAR-Großprojekte, Acclamator-Transporter und AT-TE-Kampfläufer."),
            CompanyTemplate("cec", "CEC", "Corellian Engineering Corporation", SectorType.SHIPBUILDING, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 184.0, 3_600_000L, 0.15, 0.25, 0.17, 0.09, 0.026, -22, false, "logo_cec", "Legendärer Hersteller modularer Frachter (YT-Serie), Korvetten (CR90) und Zivilschiffe."),
            CompanyTemplate("igbc", "IGBC", "InterGalactic Banking Clan", SectorType.BANKING, ExchangeId.MUUNILINST_BOURSE, FactionId.BANKING_CLAN, "muunilinst", 620.0, 5_000_000L, 0.32, 0.45, 0.29, 0.08, 0.035, -22, false, "logo_igbc", "Dominierendes galaktisches Bankenkonsortium mit Hauptsitz auf Muunilinst und Scipio."),
            CompanyTemplate("tf", "TFED", "Trade Federation", SectorType.LOGISTICS, ExchangeId.CORUSCANT_GALACTIC, FactionId.TRADE_FEDERATION, "cato_neimoidia", 315.0, 4_200_000L, 0.22, 0.28, 0.18, 0.07, 0.030, -22, false, "logo_tf", "Mächtiges Handelskonsortium mit gewaltiger Lucrehulk-Frachter- und Kampfflotte."),
            CompanyTemplate("baktoid", "BAW", "Baktoid Armor Workshop", SectorType.DROIDS, ExchangeId.OUTER_RIM_FREE, FactionId.CIS, "geonosis", 142.0, 2_800_000L, 0.14, 0.30, 0.22, 0.13, 0.012, -22, false, "logo_baktoid", "Hersteller von B1/B2-Kampfdroiden, AAT-Panzern und schwerer CIS-Bodentechnik."),
            CompanyTemplate("blastech", "BLST", "BlasTech Industries", SectorType.WEAPONS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 196.0, 2_600_000L, 0.19, 0.18, 0.25, 0.12, 0.022, -22, false, "logo_blastech", "Führender Lieferant von DC-15-Blastergewehren und leichter Infanteriebewaffnung."),
            CompanyTemplate("sienar", "RSS", "Republic Sienar Systems", SectorType.SHIPBUILDING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "lianna", 228.0, 2_400_000L, 0.17, 0.21, 0.20, 0.13, 0.019, -22, false, "logo_sienar", "Fortschrittliche Raumjäger-, Ionenantriebs- und Aufklärungssysteme."),
            CompanyTemplate("techno_union", "TUNI", "Techno Union", SectorType.ELECTRONICS, ExchangeId.MUUNILINST_BOURSE, FactionId.CIS, "skako", 290.0, 3_400_000L, 0.20, 0.26, 0.23, 0.11, 0.021, -22, false, "logo_techno", "Technologie- und Industriekonglomerat mit gigantischen Fertigungskapazitäten."),
            CompanyTemplate("commerce_guild", "CMGD", "Commerce Guild", SectorType.MINING, ExchangeId.MUUNILINST_BOURSE, FactionId.CIS, "felucia", 244.0, 2_900_000L, 0.21, 0.24, 0.19, 0.08, 0.028, -22, false, "logo_guild", "Rohstoff- und Handelskonsortium für Bergbauwelten und Lieferketten."),
            CompanyTemplate("corp_alliance", "CORP", "Corporate Alliance", SectorType.LOGISTICS, ExchangeId.MUUNILINST_BOURSE, FactionId.CIS, "murkhana", 218.0, 2_700_000L, 0.18, 0.27, 0.18, 0.09, 0.024, -22, false, "logo_alliance", "Wirtschaftsallianz zahlreicher Großkonzerne mit eigenen Sicherheitsflotten."),
            CompanyTemplate("rendili", "REND", "Rendili StarDrive", SectorType.SHIPBUILDING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "rendili", 205.0, 2_100_000L, 0.15, 0.23, 0.19, 0.10, 0.022, -22, false, "logo_rendili", "Traditionswerft der Dreadnaught-Klasse und Mitentwickler der Victory-Klasse."),
            CompanyTemplate("hoersch_kessel", "HKD", "Hoersch-Kessel Drive", SectorType.SHIPBUILDING, ExchangeId.OUTER_RIM_FREE, FactionId.CIS, "kessel", 168.0, 1_900_000L, 0.14, 0.29, 0.21, 0.11, 0.015, -22, false, "logo_hkd", "Antriebs- und Schiffbaukonzern, bekannt für Recusant- und Munificent-Komponenten."),
            CompanyTemplate("incom", "INCM", "Incom Corporation", SectorType.SHIPBUILDING, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "fresno", 174.0, 1_850_000L, 0.20, 0.16, 0.22, 0.14, 0.016, -22, false, "logo_incom", "Raumjäger-Spezialist für Z-95 Headhunter und ARC-170-Koproduktion."),
            CompanyTemplate("sorosuub", "SORO", "SoroSuub Corporation", SectorType.MINING, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "sullust", 156.0, 2_500_000L, 0.17, 0.22, 0.17, 0.08, 0.025, -22, false, "logo_sorosuub", "Sullustanischer Mischkonzern für Bergbau, Elektronik, Schiffe und Konsumgüter."),

            // Additional Canon & Authentic Star Wars Corporations (85+ more -> 104 total!)
            CompanyTemplate("kuat_systems", "KSE", "Kuat Systems Engineering", SectorType.SHIPBUILDING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 232.0, 1_900_000L, 0.19, 0.17, 0.23, 0.13, 0.018, -22, false, "logo_kdy", "Entwickler der Jedi-Abfangjäger Delta-7, Eta-2 Actis und des V-Wing."),
            CompanyTemplate("subpro", "SUBP", "Subpro Corporation", SectorType.SHIPBUILDING, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 118.0, 1_400_000L, 0.16, 0.20, 0.19, 0.12, 0.015, -22, false, "logo_cec", "Raumjäger-Hersteller und Partner von Incom beim ARC-170 und Z-95."),
            CompanyTemplate("koensayr", "KOEN", "Koensayr Manufacturing", SectorType.SHIPBUILDING, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 136.0, 1_500_000L, 0.18, 0.19, 0.21, 0.13, 0.017, -22, false, "logo_corp", "Hersteller des robusten BTL-B Y-Wing-Bombers und schwerer Ionenantriebe."),
            CompanyTemplate("slayn_korpil", "SLKO", "Slayn & Korpil", SectorType.SHIPBUILDING, ExchangeId.OUTER_RIM_FREE, FactionId.INDEPENDENT, "mon_cala", 124.0, 1_100_000L, 0.21, 0.15, 0.20, 0.10, 0.016, -22, false, "logo_corp", "Verpinische Hochpräzisionswerft für Spezialjäger und modulare Schilde."),
            CompanyTemplate("mon_cala_shipyards", "MCSY", "Mon Calamari Shipyards", SectorType.SHIPBUILDING, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "mon_cala", 254.0, 2_000_000L, 0.20, 0.16, 0.22, 0.11, 0.020, -22, false, "logo_corp", "Meisterhafte Großraumschiffwerft mit führender Deflektorschild-Architektur."),
            CompanyTemplate("fondor_shipyards", "FOND", "Fondor Shipyards Guild", SectorType.SHIPBUILDING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "fondor", 276.0, 2_400_000L, 0.16, 0.24, 0.19, 0.10, 0.022, -22, false, "logo_corp", "Zweitgrößter orbitaler Werftkomplex der Kernwelten und Kolonien."),
            CompanyTemplate("bilbringi_yards", "BILB", "Bilbringi Fleet Yards", SectorType.SHIPBUILDING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "bilbringi", 164.0, 1_600_000L, 0.15, 0.22, 0.18, 0.09, 0.019, -22, false, "logo_corp", "Strategische Asteroidenwerft für schwere Reparaturen und Kreuzerbau."),
            CompanyTemplate("loronar", "LORO", "Loronar Corporation", SectorType.SHIPBUILDING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 112.0, 1_500_000L, 0.15, 0.25, 0.16, 0.08, 0.020, -22, false, "logo_corp", "Industriekonzern für mittelgroße Fregatten, Droiden und Sicherheitsausrüstung."),
            CompanyTemplate("mandalmotors", "MAND", "MandalMotors", SectorType.SHIPBUILDING, ExchangeId.OUTER_RIM_FREE, FactionId.MANDALORE, "mandalore", 192.0, 1_700_000L, 0.22, 0.18, 0.24, 0.11, 0.018, -22, false, "logo_mandalore", "Mandalorianische Rüstungs- und Raumschiffschmiede für Beskar-verstärkte Systeme."),
            CompanyTemplate("free_dac", "FDVE", "Free Dac Volunteers Engineering", SectorType.SHIPBUILDING, ExchangeId.OUTER_RIM_FREE, FactionId.CIS, "mon_cala", 188.0, 1_800_000L, 0.15, 0.28, 0.21, 0.12, 0.014, -22, false, "logo_cis", "Konstrukteure der Providence-Trägerzerstörer und Subjugator-Projekte."),
            CompanyTemplate("haor_chall", "HAOR", "Haor Chall Engineering", SectorType.DROIDS, ExchangeId.OUTER_RIM_FREE, FactionId.CIS, "charros", 132.0, 1_650_000L, 0.16, 0.24, 0.23, 0.12, 0.013, -22, false, "logo_cis", "Xi-Charrian-Hersteller von Vulture-Droidenjägern und Tri-Fightern."),
            CompanyTemplate("colla_designs", "COLL", "Colla Designs", SectorType.DROIDS, ExchangeId.OUTER_RIM_FREE, FactionId.CIS, "colla", 121.0, 1_300_000L, 0.17, 0.21, 0.22, 0.11, 0.015, -22, false, "logo_cis", "Entwickler der Droideka-Zerstörerdroiden und schwerer Kampfrobotik."),
            CompanyTemplate("cybot_galactica", "CYBT", "Cybot Galactica", SectorType.DROIDS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 162.0, 2_300_000L, 0.21, 0.18, 0.20, 0.09, 0.024, -22, false, "logo_corp", "Marktführer für Protokoll-, Verwaltungs- und medizinische Droiden."),
            CompanyTemplate("ind_automaton", "IAUT", "Industrial Automaton", SectorType.DROIDS, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "nubia", 178.0, 2_400_000L, 0.22, 0.17, 0.21, 0.10, 0.022, -22, false, "logo_corp", "Hersteller der R2- und R4-Astromech-Droidenserien für Flotte und Zivilluftfahrt."),
            CompanyTemplate("arakyd", "ARAK", "Arakyd Industries", SectorType.DROIDS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 145.0, 1_750_000L, 0.18, 0.20, 0.22, 0.11, 0.018, -22, false, "logo_corp", "Spezialist für Aufklärungsdroiden, Raketenwerfer und Zielerfassung."),
            CompanyTemplate("merr_sonn", "MSMN", "Merr-Sonn Munitions", SectorType.WEAPONS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 172.0, 2_100_000L, 0.18, 0.19, 0.24, 0.12, 0.020, -22, false, "logo_blastech", "Produzent von Thermaldetonatoren, Raketensystemen und Schiffsmunition."),
            CompanyTemplate("taim_bak", "TBAK", "Taim & Bak", SectorType.WEAPONS, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 148.0, 1_600_000L, 0.17, 0.18, 0.23, 0.11, 0.019, -22, false, "logo_blastech", "Lieferant schwerer Turbolaser-Batterien und Laserkanonen für Sternenzerstörer."),
            CompanyTemplate("czerka", "CZRK", "Czerka Arms & Mining", SectorType.WEAPONS, ExchangeId.OUTER_RIM_FREE, FactionId.CORPORATE_SECTOR, "bonadan", 138.0, 2_600_000L, 0.16, 0.26, 0.19, 0.08, 0.023, -22, false, "logo_corp", "Uralter Mischkonzern für Waffen, Bergbaukolonien und Söldnerlogistik."),
            CompanyTemplate("taggeco", "TAGG", "TaggeCo Holdings", SectorType.MINING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "tepras", 285.0, 3_100_000L, 0.24, 0.21, 0.19, 0.08, 0.029, -22, false, "logo_corp", "Einflussreiches Familienkonglomerat in Bergbau, Transport und Rüstungszulieferung."),
            CompanyTemplate("xucphra", "XUCP", "Xucphra Corporation", SectorType.BIOTECH, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "thyferra", 340.0, 1_900_000L, 0.28, 0.12, 0.31, 0.12, 0.032, -22, false, "logo_biotech", "Einer der beiden globalen Bacta-Monopolisten auf Thyferra."),
            CompanyTemplate("zaltin", "ZALT", "Zaltin Corporation", SectorType.BIOTECH, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "thyferra", 326.0, 1_850_000L, 0.27, 0.13, 0.30, 0.11, 0.031, -22, false, "logo_biotech", "Zweiter Bacta-Hauptproduzent mit Fokus auf militärische Notfallversorgung."),
            CompanyTemplate("biotech_ind", "BIOT", "BioTech Industries", SectorType.BIOTECH, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 154.0, 1_700_000L, 0.22, 0.16, 0.24, 0.10, 0.020, -22, false, "logo_biotech", "Kybernetik, Med-Bays und Feldlazarett-Ausrüstung für die GAR."),
            CompanyTemplate("kamino_cloning", "KCLN", "Kaminoan Cloning Facilities", SectorType.BIOTECH, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "kamino", 480.0, 1_500_000L, 0.30, 0.10, 0.34, 0.16, 0.015, -22, true, "logo_biotech", "Exklusive Genetik- und Klonproduktionsanlagen auf Tipoca City (Alternative Zeitlinie: Teilbörsengang)."),
            CompanyTemplate("bespin_tibanna", "BTIB", "Cloud City Tibanna Corp", SectorType.ENERGY, ExchangeId.OUTER_RIM_FREE, FactionId.INDEPENDENT, "bespin", 215.0, 1_600_000L, 0.23, 0.18, 0.26, 0.10, 0.028, -22, false, "logo_energy", "Hochreines Tibanna-Gas für Turbolaser und Hyperantriebskühlung."),
            CompanyTemplate("figg_assoc", "FIGG", "Figg & Associates Gasworks", SectorType.ENERGY, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "bespin", 128.0, 1_200_000L, 0.19, 0.21, 0.22, 0.09, 0.025, -22, false, "logo_energy", "Förderkonsortium für industrielle Tibanna-Plattformen im Anoat-Sektor."),
            CompanyTemplate("malastare_fuel", "MFUL", "Malastare Fuel Consortium", SectorType.ENERGY, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "malastare", 184.0, 2_200_000L, 0.20, 0.22, 0.21, 0.09, 0.027, -22, false, "logo_energy", "Hauptlieferant von Hyperraumtreibstoff für republikanische Kampfgruppen."),
            CompanyTemplate("kessel_coaxium", "KCOX", "Kessel Coaxium Syndicate", SectorType.ENERGY, ExchangeId.OUTER_RIM_FREE, FactionId.HUTT_CARTEL, "kessel", 262.0, 1_400_000L, 0.18, 0.29, 0.32, 0.13, 0.012, -22, false, "logo_energy", "Hochriskanter Abbau von Roh-Coaxium und Hyperraum-Treibstoffadditiven."),
            CompanyTemplate("corellia_chem", "CCHM", "Corellian Chemical Corp", SectorType.MINING, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 114.0, 1_900_000L, 0.18, 0.20, 0.17, 0.07, 0.026, -22, false, "logo_corp", "Industriechemikalien, Treibstoffraffinerien und Legierungskomponenten."),
            CompanyTemplate("durasteel_core", "DSTL", "Core Worlds Durasteel AG", SectorType.MINING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 142.0, 3_000_000L, 0.17, 0.23, 0.18, 0.09, 0.025, -22, true, "logo_corp", "Schmelzwerke für militärischen Schiffbau-Durastahl der Güteklasse A."),
            CompanyTemplate("mustafar_mining", "MUST", "Mustafar Mineral Extraction", SectorType.MINING, ExchangeId.OUTER_RIM_FREE, FactionId.CIS, "mustafar", 136.0, 1_500_000L, 0.15, 0.27, 0.23, 0.11, 0.016, -22, false, "logo_cis", "Lavabasierte Gewinnung seltener Metalle und hitzebeständiger Panzerlegierungen."),
            CompanyTemplate("mygeeto_crystal", "MYGC", "Mygeeto Crystal Guild", SectorType.MINING, ExchangeId.MUUNILINST_BOURSE, FactionId.BANKING_CLAN, "mygeeto", 294.0, 1_650_000L, 0.25, 0.19, 0.28, 0.10, 0.026, -22, false, "logo_igbc", "Abbau von Nova-Kristallen für Hochleistungs-Turbolaser und Sensoren."),
            CompanyTemplate("ubrikkian", "UBRK", "Ubrikkian Industries", SectorType.CONSUMER, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 94.0, 2_100_000L, 0.19, 0.18, 0.15, 0.06, 0.028, -22, false, "logo_corp", "Repulsorlift-Fahrzeuge, Lufttaxis und zivile Mobilitätssysteme."),
            CompanyTemplate("gallofree", "GALL", "Gallofree Yards Inc.", SectorType.SHIPBUILDING, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "allo", 86.0, 1_350_000L, 0.14, 0.28, 0.15, 0.07, 0.018, -22, false, "logo_corp", "Hersteller mittlerer Truppen- und Nachschubtransporter (GR-Serie)."),
            CompanyTemplate("nubia_star", "NUBI", "Nubia Star Drives", SectorType.SHIPBUILDING, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "naboo", 198.0, 1_500_000L, 0.21, 0.16, 0.22, 0.09, 0.022, -22, false, "logo_corp", "Präzisions-Hyperantriebe, Luxusyachten und diplomatische Kurierschiffe."),
            CompanyTemplate("theed_palace", "THED", "Theed Palace Space Vessel Eng.", SectorType.SHIPBUILDING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "naboo", 165.0, 1_100_000L, 0.24, 0.12, 0.20, 0.08, 0.021, -22, false, "logo_corp", "N-1-Raumjäger und hochglanzverchromte Diplomatenschiffe aus Naboo."),
            CompanyTemplate("alderaan_royal", "ALDR", "Alderaan Royal Bank & Trust", SectorType.BANKING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "alderaan", 310.0, 2_400_000L, 0.34, 0.32, 0.22, 0.06, 0.036, -22, true, "logo_bank", "Konservative AAA-Kernweltenbank mit Fokus auf Staatsanleihen und Wiederaufbau."),
            CompanyTemplate("coruscant_bank", "CFBK", "Coruscant Federal Reserve Bank", SectorType.BANKING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 385.0, 3_200_000L, 0.36, 0.38, 0.24, 0.07, 0.034, -22, true, "logo_bank", "Führende Geschäfts- und Investitionsbank des Republikanischen Kernsektors."),
            CompanyTemplate("aargau_bank", "AARG", "Bank of Aargau", SectorType.BANKING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 274.0, 1_900_000L, 0.33, 0.35, 0.25, 0.07, 0.033, -22, false, "logo_bank", "Diskrete Tresor- und Edelmetallbank des Aargau-Finanzplatzes."),
            CompanyTemplate("scipio_vaults", "SCIP", "Scipio Vault Holdings", SectorType.BANKING, ExchangeId.MUUNILINST_BOURSE, FactionId.BANKING_CLAN, "scipio", 295.0, 2_100_000L, 0.35, 0.36, 0.26, 0.08, 0.030, -22, false, "logo_igbc", "Betreiber der größten galaktischen Sicherheits- und Reservetresore."),
            CompanyTemplate("corellia_insure", "CINS", "Corellian Maritime & Fleet Ins.", SectorType.BANKING, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 148.0, 1_800_000L, 0.29, 0.25, 0.20, 0.08, 0.031, -22, true, "logo_bank", "Rückversicherer für Handelskonvois, Raumstationen und Kriegsschiffe."),
            CompanyTemplate("holonet_media", "HNET", "HoloNet Galactic News Corp", SectorType.ELECTRONICS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 210.0, 2_800_000L, 0.22, 0.19, 0.24, 0.09, 0.023, -22, false, "logo_tech", "Betreiber der galaktischen HoloNet-Relais und Nachrichtenkanäle."),
            CompanyTemplate("fabritech", "FABR", "Fabritech Sensor Systems", SectorType.ELECTRONICS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 168.0, 1_700_000L, 0.20, 0.17, 0.23, 0.11, 0.019, -22, false, "logo_tech", "Langstrecken-Sensoren, Zielcomputer und elektronische Kampfführung."),
            CompanyTemplate("microaxial", "MICR", "MicroAxial Hyperdrives", SectorType.ELECTRONICS, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 182.0, 1_600_000L, 0.19, 0.18, 0.24, 0.12, 0.018, -22, false, "logo_tech", "Klasse-1-Hyperraumantriebe und Navigationscomputer."),
            CompanyTemplate("novaldex", "NVDX", "Novaldex Power Systems", SectorType.ENERGY, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 156.0, 1_750_000L, 0.18, 0.20, 0.22, 0.11, 0.020, -22, false, "logo_energy", "Schildgeneratoren und Fusionsreaktoren für Großkampfschiffe."),
            CompanyTemplate("chempat", "CHMP", "Chempat Defender Shields", SectorType.ELECTRONICS, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 149.0, 1_450_000L, 0.19, 0.18, 0.23, 0.12, 0.017, -22, false, "logo_tech", "Militärische Deflektorschilde für Kreuzer, Fregatten und Raumjäger."),
            CompanyTemplate("sfs_alt", "SFS", "Sienar Fleet Systems", SectorType.SHIPBUILDING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "lianna", 240.0, 2_000_000L, 0.18, 0.20, 0.23, 0.14, 0.016, -19, true, "logo_sienar", "Nachfolge- und Rüstungssparte für fortschrittliche Abfangjäger (verfügbar ab 19 VSY)."),
            CompanyTemplate("kuat_entalla", "KENT", "Kuat-Entalla Naval Propulsion", SectorType.SHIPBUILDING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 190.0, 1_500_000L, 0.17, 0.21, 0.21, 0.13, 0.018, -20, true, "logo_kdy", "Schwerantriebs-Konsortium für Victory- und Großträgerprojekte (ab 20 VSY)."),
            CompanyTemplate("xizor_trans", "XZTR", "Xizor Transport Systems", SectorType.LOGISTICS, ExchangeId.CORUSCANT_GALACTIC, FactionId.INDEPENDENT, "falleen", 174.0, 2_100_000L, 0.21, 0.22, 0.20, 0.10, 0.021, -22, false, "logo_corp", "Hochleistungs-Frachtlogistik entlang der Perlemianischen Handelsroute."),
            CompanyTemplate("corellia_freight", "CFRT", "Corellian Star Freighters", SectorType.LOGISTICS, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 122.0, 2_400_000L, 0.19, 0.23, 0.17, 0.08, 0.025, -22, true, "logo_cec", "Großflotte aus Action-VI- und YT-Frachtern für zivile und militärische Routen."),
            CompanyTemplate("eriadu_manuf", "ERDM", "Eriadu Manufacturing Shipyards", SectorType.SHIPBUILDING, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "eriadu", 144.0, 1_800_000L, 0.16, 0.24, 0.18, 0.10, 0.019, -22, false, "logo_corp", "Rüstungs- und Schwerindustrie des Seswenna-Sektors unter Tarkin-Einfluss."),
            CompanyTemplate("anaxes_naval", "ANAX", "Anaxes Naval Arsenal", SectorType.DEFENSE, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "anaxes", 208.0, 1_650_000L, 0.20, 0.17, 0.21, 0.11, 0.020, -22, true, "logo_gar", "Flottenstützpunkt-Ausrüster, Ausbildungsakademien und Wartungsdocks."),
            CompanyTemplate("carida_defense", "CRDA", "Carida Military Contractors", SectorType.DEFENSE, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "carida", 158.0, 1_550_000L, 0.18, 0.19, 0.20, 0.11, 0.019, -22, true, "logo_gar", "Bodentruppen-Logistik, Panzerung und Gefechtsfeld-Trainingssysteme."),
            CompanyTemplate("chandrila_agri", "CHAG", "Chandrila Agri-Exports", SectorType.CONSUMER, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "chandrila", 98.0, 2_300_000L, 0.22, 0.15, 0.15, 0.06, 0.032, -22, true, "logo_corp", "Lebensmittelversorgung für die Kernwelten und Feldrationen für die GAR."),
            CompanyTemplate("naboo_plasma", "NBPL", "Naboo Plasma Energy Corp", SectorType.ENERGY, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "naboo", 162.0, 1_700_000L, 0.24, 0.14, 0.23, 0.09, 0.027, -22, false, "logo_energy", "Export von hochreinem Naboo-Plasma für zivile und militärische Reaktoren."),
            CompanyTemplate("ryloth_ryll", "RYLL", "Ryloth Ryll & Pharma AG", SectorType.BIOTECH, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "ryloth", 118.0, 1_400_000L, 0.18, 0.23, 0.22, 0.09, 0.020, -22, true, "logo_biotech", "Legal regulierte Ryll-Verarbeitung für medizinische Schmerzmittel."),
            CompanyTemplate("kashyyyk_bio", "KSHY", "Kashyyyk Timber & Bio-Alloys", SectorType.MINING, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "kashyyyk", 104.0, 1_500_000L, 0.20, 0.16, 0.18, 0.07, 0.024, -22, true, "logo_corp", "Wroshyr-Verbundstoffe und nachhaltige Werkstoffe aus dem Mid Rim."),
            CompanyTemplate("utapau_ports", "UTAP", "Utapau Sinkhole Port Authority", SectorType.REAL_ESTATE, ExchangeId.OUTER_RIM_FREE, FactionId.INDEPENDENT, "utapau", 116.0, 1_300_000L, 0.21, 0.20, 0.19, 0.07, 0.028, -22, true, "logo_station", "Tiefenhafen-Logistik und neutrale Betankungsdocks im Outer Rim."),
            CompanyTemplate("coruscant_reit", "CREI", "Coruscant Orbital Real Estate", SectorType.REAL_ESTATE, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 245.0, 2_800_000L, 0.19, 0.34, 0.22, 0.06, 0.041, -22, true, "logo_station", "Wolkenkratzer im Senatsdistrikt, Orbitalplattformen und Handelstürme."),
            CompanyTemplate("denon_stations", "DNST", "Denon Hyperlane Stations", SectorType.REAL_ESTATE, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "denon", 178.0, 2_000_000L, 0.20, 0.30, 0.20, 0.07, 0.038, -22, true, "logo_station", "Knotenpunkt-Raumstationen am Kreuzungspunkt von Hydian Way & Corellian Run."),
            CompanyTemplate("hosnian_trust", "HOSN", "Hosnian Prime Infrastructure", SectorType.REAL_ESTATE, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "hosnian_prime", 164.0, 1_900_000L, 0.21, 0.28, 0.19, 0.07, 0.035, -22, true, "logo_station", "Raumhäfen, Energienetze und Verwaltungszentren der Kernwelten."),
            CompanyTemplate("nar_shaddaa_ex", "NSHD", "Nar Shaddaa Freeports Ltd.", SectorType.REAL_ESTATE, ExchangeId.OUTER_RIM_FREE, FactionId.HUTT_CARTEL, "nar_shaddaa", 134.0, 1_800_000L, 0.17, 0.31, 0.24, 0.09, 0.022, -22, true, "logo_hutt", "Freihäfen, Lagerhallen und unregulierte Umschlagplätze im Hutt-Raum."),
            CompanyTemplate("hutt_shipping", "HSHP", "Nal Hutta Mercantile Fleet", SectorType.LOGISTICS, ExchangeId.OUTER_RIM_FREE, FactionId.HUTT_CARTEL, "nar_shaddaa", 142.0, 1_950_000L, 0.18, 0.26, 0.21, 0.08, 0.019, -22, true, "logo_hutt", "Frachtrouten durch den Hutt-Raum mit bewaffnetem Begleitschutz."),
            CompanyTemplate("csa_espos", "CSAE", "CSA Security & Logistics", SectorType.DEFENSE, ExchangeId.OUTER_RIM_FREE, FactionId.CORPORATE_SECTOR, "bonadan", 166.0, 2_100_000L, 0.20, 0.22, 0.20, 0.09, 0.024, -22, false, "logo_corp", "Private Sicherheitskräfte, Gefechtskorvetten und Handelskonvois der CSA."),
            CompanyTemplate("bonadan_heavy", "BONA", "Bonadan Heavy Industries", SectorType.MINING, ExchangeId.OUTER_RIM_FREE, FactionId.CORPORATE_SECTOR, "bonadan", 128.0, 2_200_000L, 0.16, 0.25, 0.18, 0.08, 0.023, -22, false, "logo_corp", "Großindustrie- und Schmelzkomplexe des Corporate Sectors."),
            CompanyTemplate("yag_dhul_nav", "YAGD", "Yag'Dhul Astrogation Systems", SectorType.ELECTRONICS, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "yag_dhul", 189.0, 1_400_000L, 0.23, 0.14, 0.26, 0.11, 0.020, -22, false, "logo_tech", "Givin-Mathematiker entwickeln präziseste Hyperraum-Navigationskarten."),
            CompanyTemplate("taris_rebuild", "TARS", "Taris Reconstruction Corp", SectorType.REAL_ESTATE, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "taris", 88.0, 1_900_000L, 0.17, 0.29, 0.16, 0.10, 0.018, -22, true, "logo_station", "Städtebau, Raumhäfen und Industriezonen auf dem wiederaufgebauten Taris."),
            CompanyTemplate("onderon_metal", "ONDR", "Onderon Alloy Works", SectorType.MINING, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "onderon", 108.0, 1_450_000L, 0.18, 0.21, 0.18, 0.08, 0.022, -22, true, "logo_corp", "Hochfeste Legierungen für Truppentransporter und Bodenfahrzeuge."),
            CompanyTemplate("raxus_salvage", "RAXS", "Raxus Salvage & Recycling", SectorType.MINING, ExchangeId.OUTER_RIM_FREE, FactionId.CIS, "raxus", 96.0, 1_700_000L, 0.16, 0.24, 0.19, 0.09, 0.017, -22, true, "logo_cis", "Rückgewinnung von Durastahl und Reaktorkernen aus Schlachtfeldern."),
            CompanyTemplate("serenno_wealth", "SERN", "Serenno Aristocratic Fund", SectorType.BANKING, ExchangeId.MUUNILINST_BOURSE, FactionId.CIS, "serenno", 332.0, 1_800_000L, 0.34, 0.22, 0.25, 0.08, 0.032, -22, true, "logo_cis", "Vermögensverwaltung der Großen Häuser von Serenno."),
            CompanyTemplate("pantora_trade", "PANT", "Pantora Moon Trading Co.", SectorType.LOGISTICS, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "pantora", 112.0, 1_350_000L, 0.20, 0.19, 0.18, 0.09, 0.023, -22, true, "logo_corp", "Handelsgesellschaft des Sujimis-Sektors mit stabilen Republik-Verträgen."),
            CompanyTemplate("christophsis_cr", "CHRS", "Christophsis Crystal Works", SectorType.MINING, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "christophsis", 146.0, 1_500_000L, 0.19, 0.20, 0.22, 0.10, 0.021, -22, true, "logo_corp", "Kristallgewinnung für Präzisionsoptik, Holografie und Zielsysteme."),
            CompanyTemplate("umbara_tech", "UMBR", "Umbaran Shadow Tech", SectorType.ELECTRONICS, ExchangeId.OUTER_RIM_FREE, FactionId.INDEPENDENT, "umbara", 224.0, 1_250_000L, 0.21, 0.18, 0.28, 0.14, 0.012, -22, true, "logo_tech", "Hochentwickelte Tarn-, Plasma- und Kampffeld-Sensorik aus dem Geisternebel."),
            CompanyTemplate("saleucami_agri", "SALC", "Saleucami Caldera Farms", SectorType.CONSUMER, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "saleucami", 82.0, 1_600_000L, 0.20, 0.17, 0.15, 0.06, 0.029, -22, true, "logo_corp", "Nahrungsmittel- und Wasserversorgung für Outer-Rim-Garnisonen."),
            CompanyTemplate("geonosis_found", "GEOF", "Geonosian Sonic Foundries", SectorType.WEAPONS, ExchangeId.OUTER_RIM_FREE, FactionId.CIS, "geonosis", 138.0, 1_900_000L, 0.15, 0.28, 0.24, 0.12, 0.011, -22, false, "logo_cis", "Schallwaffen, Droiden-Gießereien und unterirdische Fertigungslinien."),
            CompanyTemplate("tatooine_water", "TATM", "Tatooine Moisture & Salvage", SectorType.CONSUMER, ExchangeId.OUTER_RIM_FREE, FactionId.HUTT_CARTEL, "tatooine", 48.0, 1_100_000L, 0.17, 0.24, 0.14, 0.05, 0.015, -22, true, "logo_hutt", "Feuchtigkeitsfarm-Ausstattung, Ersatzteile und Wüstenlogistik."),
            CompanyTemplate("kamino_armor", "KARM", "Kaminoan Plastoid Systems", SectorType.WEAPONS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "kamino", 176.0, 1_400_000L, 0.22, 0.14, 0.25, 0.14, 0.018, -22, true, "logo_gar", "Phase-I- und Phase-II-Klonrüstungen sowie Umweltschutzsysteme."),
            CompanyTemplate("kuat_munitions", "KMUN", "Kuat Orbital Munitions", SectorType.WEAPONS, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 162.0, 1_750_000L, 0.18, 0.20, 0.23, 0.12, 0.020, -22, true, "logo_kdy", "Protonentorpedos, Erschütterungsraketen und schwere Bordmunition."),
            CompanyTemplate("corellia_optics", "COPT", "Corellian Targeting Optics", SectorType.ELECTRONICS, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 134.0, 1_400_000L, 0.20, 0.17, 0.22, 0.11, 0.019, -22, true, "logo_tech", "Feuerleitrechner und holografische Taktikdisplays."),
            CompanyTemplate("rendili_reactors", "RRCT", "Rendili Hypermatter Reactors", SectorType.ENERGY, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "rendili", 194.0, 1_600_000L, 0.19, 0.21, 0.23, 0.11, 0.021, -22, true, "logo_rendili", "Hauptreaktoren für Kreuzer, Fregatten und Großkampfschiffe."),
            CompanyTemplate("coruscant_med", "CMED", "Coruscant MedTech Group", SectorType.BIOTECH, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 172.0, 2_000_000L, 0.23, 0.16, 0.22, 0.09, 0.024, -22, true, "logo_biotech", "Krankenhausfregatten-Ausrüstung, Bacta-Tanks und Chirurgiedroiden."),
            CompanyTemplate("sullust_electronics", "SELC", "Sullust Microelectronics", SectorType.ELECTRONICS, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "sullust", 126.0, 1_650_000L, 0.19, 0.19, 0.20, 0.10, 0.021, -22, true, "logo_sorosuub", "Schiffselektronik, Datenkerne und Verschlüsselungshardware."),
            CompanyTemplate("muun_credit", "MCRD", "Muunilinst Sovereign Credit", SectorType.BANKING, ExchangeId.MUUNILINST_BOURSE, FactionId.BANKING_CLAN, "muunilinst", 342.0, 2_500_000L, 0.35, 0.40, 0.26, 0.08, 0.034, -22, true, "logo_igbc", "Anleihen-Emissionshaus und Großkreditgeber für ganze Sternensysteme."),
            CompanyTemplate("neimoidia_ins", "NINS", "Neimoidian Cargo Assurance", SectorType.BANKING, ExchangeId.MUUNILINST_BOURSE, FactionId.TRADE_FEDERATION, "cato_neimoidia", 158.0, 1_750_000L, 0.28, 0.27, 0.21, 0.07, 0.029, -22, true, "logo_tf", "Transportversicherung für Großkonvois entlang der Kernrouten."),
            CompanyTemplate("fondor_alloys", "FALL", "Fondor Hull Plating Works", SectorType.MINING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "fondor", 138.0, 1_900_000L, 0.17, 0.22, 0.19, 0.10, 0.022, -22, true, "logo_corp", "Schwere Durastahl- und Quadanium-Panzerplatten für Großkampfschiffe."),
            CompanyTemplate("alderaan_pharma", "APHR", "Alderaan Humanitarian Pharma", SectorType.BIOTECH, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "alderaan", 166.0, 1_600_000L, 0.25, 0.13, 0.21, 0.08, 0.027, -22, true, "logo_biotech", "Impfstoffe, Feldmedizin und humanitäre Hilfsgüter."),
            CompanyTemplate("mandalore_forge", "MFRG", "Keldabe Beskar & Alloys", SectorType.MINING, ExchangeId.OUTER_RIM_FREE, FactionId.MANDALORE, "mandalore", 288.0, 1_100_000L, 0.24, 0.14, 0.29, 0.10, 0.020, -22, true, "logo_mandalore", "Speziallegierungen und seltene Panzerungsmaterialien aus Mandalore."),
            CompanyTemplate("coruscant_food", "CFOD", "Galactic Provisions Corp", SectorType.CONSUMER, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 92.0, 3_000_000L, 0.20, 0.18, 0.14, 0.06, 0.031, -22, true, "logo_corp", "Massenversorgung von Großstädten und Militärbasen mit Lebensmitteln."),
            CompanyTemplate("corellia_ship_lease", "CSHL", "Corellian Fleet Leasing AG", SectorType.LOGISTICS, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 144.0, 1_700_000L, 0.22, 0.33, 0.20, 0.09, 0.029, -22, true, "logo_cec", "Verleih und Leasing von Frachtern, Tankern und Begleitkorvetten."),
            CompanyTemplate("kuat_drydock", "KDRY", "Kuat Orbital Drydock Services", SectorType.REAL_ESTATE, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 218.0, 1_850_000L, 0.19, 0.26, 0.22, 0.10, 0.028, -22, true, "logo_kdy", "Vermietung von Großwerftplätzen und Schnellreparaturdocks."),
            CompanyTemplate("outer_rim_convoy", "ORCV", "Outer Rim Convoy Security", SectorType.DEFENSE, ExchangeId.OUTER_RIM_FREE, FactionId.INDEPENDENT, "eriadu", 108.0, 1_450_000L, 0.18, 0.21, 0.19, 0.10, 0.018, -22, true, "logo_corp", "Private Geleitschutzflotten gegen Piraten und Handelsblockaden."),
            CompanyTemplate("felucia_bio", "FELB", "Felucia Botanical Extracts", SectorType.BIOTECH, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "felucia", 114.0, 1_300_000L, 0.20, 0.18, 0.21, 0.09, 0.021, -22, true, "logo_biotech", "Exotische medizinische Extrakte und biologische Wirkstoffe."),
            CompanyTemplate("boz_pity_logistics", "BOZL", "Boz Pity Staging & Depot", SectorType.LOGISTICS, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "boz_pity", 96.0, 1_250_000L, 0.18, 0.22, 0.17, 0.08, 0.020, -22, true, "logo_corp", "Nachschubdepots und militärische Umschlagknoten im Mid Rim."),
            CompanyTemplate("lianna_systems", "LIAN", "Lianna Orbital Systems", SectorType.ELECTRONICS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "lianna", 152.0, 1_650_000L, 0.20, 0.19, 0.21, 0.10, 0.021, -22, true, "logo_sienar", "Kommunikationssatelliten und orbitale Feuerleitnetzwerke."),
            CompanyTemplate("chandrila_finance", "CHFN", "Chandrila Civic Bonds & Trust", SectorType.BANKING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "chandrila", 196.0, 1_800_000L, 0.31, 0.28, 0.20, 0.06, 0.035, -22, true, "logo_bank", "Finanzierung von Infrastruktur- und Friedensprojekten im Kern."),
            CompanyTemplate("hyperlane_tolls", "HYPT", "Hydian Way Toll & Relay Corp", SectorType.REAL_ESTATE, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "denon", 236.0, 2_200_000L, 0.24, 0.26, 0.26, 0.07, 0.039, -22, true, "logo_station", "Navigationsbojen, Hyperraum-Relais und Mautstationen entlang des Hydian Way."),
            CompanyTemplate("corellia_arms", "CARM", "Corellian Arms & Munitions", SectorType.WEAPONS, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 132.0, 1_550_000L, 0.18, 0.19, 0.22, 0.11, 0.020, -22, true, "logo_blastech", "Schiffsbewaffnung, Flakbatterien und mobile Feldartillerie."),
            CompanyTemplate("republic_spares", "RSPR", "Republic Fleet Spares Supply", SectorType.LOGISTICS, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "anaxes", 118.0, 1_900_000L, 0.19, 0.20, 0.18, 0.11, 0.022, -22, true, "logo_gar", "Standardisierte Ersatzteile für Acclamator-, Venator- und Jägerflotten."),
            CompanyTemplate("sullust_fuel", "SFUL", "Sullust Geothermal & Fuel", SectorType.ENERGY, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "sullust", 136.0, 1_750_000L, 0.19, 0.21, 0.20, 0.09, 0.025, -22, true, "logo_energy", "Energieversorgung und Treibstoffraffinerien für den Rimma Trade Route."),
            CompanyTemplate("mon_cala_shields", "MCSH", "Dac Deflector Technologies", SectorType.ELECTRONICS, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "mon_cala", 184.0, 1_400_000L, 0.22, 0.15, 0.25, 0.12, 0.019, -22, true, "logo_tech", "Redundante Schildemitter und Energieverteilungssysteme."),
            CompanyTemplate("eriadu_bank", "EBNK", "Seswenna Sector Bank", SectorType.BANKING, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "eriadu", 172.0, 1_650_000L, 0.30, 0.31, 0.21, 0.08, 0.030, -22, true, "logo_bank", "Handelsbank des Seswenna-Sektors mit starker Rüstungskredit-Sparte."),
            CompanyTemplate("cato_luxury", "CLUX", "Neimoidian Luxury & Consumer", SectorType.CONSUMER, ExchangeId.MUUNILINST_BOURSE, FactionId.TRADE_FEDERATION, "cato_neimoidia", 148.0, 1_800_000L, 0.22, 0.18, 0.19, 0.07, 0.028, -22, true, "logo_tf", "Zivile Konsumgüter, Luxuswaren und gehobene Dienstleistungen."),
            CompanyTemplate("coruscant_droids", "CDRD", "Corellia-Coruscant Droid Works", SectorType.DROIDS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 140.0, 1_700_000L, 0.19, 0.20, 0.20, 0.10, 0.021, -22, true, "logo_corp", "Logistik-, Wartungs- und Ladedroiden für Raumhäfen und Werften."),
            CompanyTemplate("kessel_security", "KSEC", "Kessel Sector Escort Services", SectorType.DEFENSE, ExchangeId.OUTER_RIM_FREE, FactionId.INDEPENDENT, "kessel", 102.0, 1_200_000L, 0.17, 0.23, 0.20, 0.09, 0.016, -22, true, "logo_corp", "Bewaffnete Frachterbegleitung im gefährlichen Kessel-Sektor."),
            CompanyTemplate("bilbringi_steel", "BSTL", "Bilbringi Asteroid Mining", SectorType.MINING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "bilbringi", 128.0, 1_850_000L, 0.18, 0.22, 0.19, 0.09, 0.023, -22, true, "logo_corp", "Direktversorgung der Bilbringi-Werften mit Erz und seltenen Metallen."),
            CompanyTemplate("naboo_consumer", "NBCS", "Naboo Artisan & Consumer Co.", SectorType.CONSUMER, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "naboo", 112.0, 1_600_000L, 0.23, 0.14, 0.18, 0.07, 0.029, -22, true, "logo_corp", "Hochwertige Konsumgüter, Textilien und Kunsthandwerk aus dem Chommell-Sektor."),
            CompanyTemplate("rothana_ordnance", "RORD", "Rothana Heavy Ordnance", SectorType.WEAPONS, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "rothana", 192.0, 1_500_000L, 0.19, 0.18, 0.25, 0.14, 0.017, -22, true, "logo_rothana", "Schwere Artilleriegeschütze (SPHA-T) und Schiffs-Hauptbatterien."),
            CompanyTemplate("gar_logistics_pub", "GLOG", "Galactic Core Logistics AG", SectorType.LOGISTICS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 134.0, 2_100_000L, 0.20, 0.22, 0.18, 0.09, 0.024, -22, true, "logo_corp", "Ziviler Großlogistiker für Lieferketten zwischen Kernwelten und Mid Rim."),
            CompanyTemplate("perlemian_bank", "PBNK", "Perlemian Trade Bank", SectorType.BANKING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "lianna", 214.0, 1_900_000L, 0.31, 0.30, 0.22, 0.07, 0.032, -22, true, "logo_bank", "Finanzierung von Handelsflotten entlang der Perlemianischen Route."),
            CompanyTemplate("rimma_energy", "RMEN", "Rimma Route Fuel Depots", SectorType.ENERGY, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "yag_dhul", 142.0, 1_650_000L, 0.19, 0.22, 0.20, 0.09, 0.025, -22, true, "logo_energy", "Tankstationen und Treibstoffspeicher entlang der Rimma-Handelsroute."),
            CompanyTemplate("core_insure_re", "CIRE", "Galactic Reinsurance Syndicate", SectorType.BANKING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 248.0, 2_000_000L, 0.33, 0.26, 0.23, 0.07, 0.034, -22, true, "logo_bank", "Rückversicherung für Großwerften, Staatsanleihen und Raumflotten."),
            CompanyTemplate("outer_rim_med", "ORMD", "Outer Rim Medical Relief", SectorType.BIOTECH, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "pantora", 98.0, 1_400_000L, 0.21, 0.17, 0.18, 0.09, 0.020, -22, true, "logo_biotech", "Mobile Lazarette und Versorgungskonvois für Krisengebiete."),
            CompanyTemplate("cis_reactor_works", "CSRW", "Confederate Reactor Works", SectorType.ENERGY, ExchangeId.MUUNILINST_BOURSE, FactionId.CIS, "raxus", 156.0, 1_750_000L, 0.17, 0.25, 0.22, 0.11, 0.016, -22, true, "logo_cis", "Reaktormodule für Munificent-Fregatten und Lucrehulk-Schlachtschiffe."),
            CompanyTemplate("republic_comms", "RCOM", "Republic Tactical Comms", SectorType.ELECTRONICS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "anaxes", 164.0, 1_550_000L, 0.21, 0.16, 0.24, 0.12, 0.019, -22, true, "logo_tech", "Militärische Subraum-Verschlüsselung und Flotten-Kommandokonsolen."),
            CompanyTemplate("kuat_housing", "KHSG", "Kuat Orbital Habitats REIT", SectorType.REAL_ESTATE, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 154.0, 1_900_000L, 0.18, 0.31, 0.20, 0.06, 0.038, -22, true, "logo_station", "Wohn- und Ingenieursstationen entlang des Kuat-Orbitalrings."),
            CompanyTemplate("corellia_consumer", "CCON", "Corellian Consumer Goods", SectorType.CONSUMER, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 106.0, 2_200_000L, 0.20, 0.18, 0.16, 0.07, 0.028, -22, true, "logo_corp", "Haushaltselektronik, Zivilausrüstung und Genussmittel aus Corellia."),
            CompanyTemplate("mandalore_security", "MSEC", "Mandalorian Tactical Advisors", SectorType.DEFENSE, ExchangeId.OUTER_RIM_FREE, FactionId.MANDALORE, "mandalore", 174.0, 1_150_000L, 0.24, 0.15, 0.26, 0.11, 0.018, -22, true, "logo_mandalore", "Elite-Ausbildung, Sicherheitsverträge und Spezialeinsatzausrüstung."),
            CompanyTemplate("thyferra_logistics", "THYL", "Thyferra Cold-Chain Shipping", SectorType.LOGISTICS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "thyferra", 168.0, 1_500_000L, 0.22, 0.19, 0.22, 0.10, 0.024, -22, true, "logo_biotech", "Spezialisierte Bacta-Tanker und medizinische Expresslogistik."),
            CompanyTemplate("scipio_bonds", "SCBD", "Scipio Fixed Income Corp", SectorType.BANKING, ExchangeId.MUUNILINST_BOURSE, FactionId.BANKING_CLAN, "scipio", 228.0, 1_850_000L, 0.33, 0.34, 0.22, 0.07, 0.035, -22, true, "logo_igbc", "Anleihenhandel und Liquiditätsbereitstellung im Muunilinst-Finanzsystem."),
            CompanyTemplate("sienar_sensors", "SSNS", "Sienar Advanced Optics", SectorType.ELECTRONICS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "lianna", 176.0, 1_450_000L, 0.20, 0.17, 0.24, 0.12, 0.018, -22, true, "logo_sienar", "Langstrecken-Zielerfassung und Aufklärungs-Scanner für Jäger."),
            CompanyTemplate("fondor_weapons", "FWPN", "Fondor Heavy Turbolasers", SectorType.WEAPONS, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "fondor", 166.0, 1_600_000L, 0.18, 0.20, 0.23, 0.11, 0.019, -22, true, "logo_blastech", "Schwere Hauptgeschütze und Punktverteidigungs-Laser für Großkampfschiffe."),
            CompanyTemplate("coruscant_robotics", "CRBT", "Coruscant Industrial Robotics", SectorType.DROIDS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 152.0, 1_800_000L, 0.20, 0.19, 0.21, 0.10, 0.020, -22, true, "logo_corp", "Automatisierte Werftroboter und Bau-Droiden für Großprojekte."),
            CompanyTemplate("hyperlane_freight", "HYPF", "Galactic Rim Freighters", SectorType.LOGISTICS, ExchangeId.OUTER_RIM_FREE, FactionId.INDEPENDENT, "eriadu", 104.0, 1_900_000L, 0.18, 0.24, 0.17, 0.08, 0.022, -22, true, "logo_corp", "Massenfrachttransport zwischen Mid Rim und Outer Rim."),
            CompanyTemplate("kuat_capital", "KCAP", "Kuat Industrial Capital", SectorType.BANKING, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 264.0, 1_950_000L, 0.30, 0.28, 0.24, 0.09, 0.031, -22, true, "logo_kdy", "Projektfinanzierung für Großwerften und militärische Beschaffungsprogramme."),
            CompanyTemplate("santhe_corp", "SNTH", "Santhe Corporation", SectorType.BANKING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "lianna", 252.0, 2_200_000L, 0.28, 0.21, 0.22, 0.09, 0.029, -22, false, "logo_sienar", "Finanz- und Industrieholding aus Lianna mit Beteiligungen an Sienar."),
            CompanyTemplate("kuat_drive_leasing", "KDYL", "Kuat Capital Ship Leasing", SectorType.LOGISTICS, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "kuat", 188.0, 1_700_000L, 0.21, 0.29, 0.21, 0.10, 0.027, -22, true, "logo_kdy", "Finanzierungsleasing für Fregatten, Träger und Begleitschiffe."),
            CompanyTemplate("corellia_mining", "CMNG", "Corellian Asteroid Extraction", SectorType.MINING, ExchangeId.CORELLIAN_MERCANTILE, FactionId.REPUBLIC, "corellia", 119.0, 1_850_000L, 0.18, 0.21, 0.19, 0.08, 0.024, -22, true, "logo_cec", "Abbau von Durastahl-Erzen im Corellianischen System."),
            CompanyTemplate("coruscant_energy", "CENG", "Coruscant Grid & Fusion Corp", SectorType.ENERGY, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 204.0, 2_900_000L, 0.22, 0.25, 0.19, 0.06, 0.036, -22, true, "logo_energy", "Planetare Energieversorgung für die gesamte Ecumenopolis Coruscant."),
            CompanyTemplate("baktoid_fleet", "BFOT", "Baktoid Fleet Ordnance", SectorType.WEAPONS, ExchangeId.OUTER_RIM_FREE, FactionId.CIS, "geonosis", 154.0, 1_800_000L, 0.15, 0.28, 0.23, 0.12, 0.014, -22, false, "logo_baktoid", "Schwere Schiffsgeschütze und Raketensysteme für CIS-Kriegsschiffe."),
            CompanyTemplate("cato_shipbrokers", "CSHB", "Neimoidian Shipbrokers Guild", SectorType.LOGISTICS, ExchangeId.MUUNILINST_BOURSE, FactionId.TRADE_FEDERATION, "cato_neimoidia", 162.0, 1_600_000L, 0.23, 0.22, 0.21, 0.08, 0.026, -22, true, "logo_tf", "Vermittlung, Versteigerung und Handel gebrauchter Großfrachter."),
            CompanyTemplate("republic_medical", "RMED", "Republic Field Medicine Corp", SectorType.BIOTECH, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 148.0, 1_650_000L, 0.22, 0.15, 0.22, 0.11, 0.021, -22, true, "logo_biotech", "Klon-Medizinpakete, mobile Bacta-Einheiten und Lazarettmodule."),
            CompanyTemplate("anaxes_electronics", "AELC", "Anaxes Fleet Telemetry", SectorType.ELECTRONICS, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "anaxes", 158.0, 1_500_000L, 0.20, 0.17, 0.23, 0.11, 0.019, -22, true, "logo_tech", "Taktische Radar- und Gefechtsfeld-Aufklärungssysteme der Republik."),
            CompanyTemplate("alderaan_ships", "ALDS", "Alderaan Diplomatic Yards", SectorType.SHIPBUILDING, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "alderaan", 172.0, 1_300_000L, 0.24, 0.14, 0.20, 0.08, 0.024, -22, true, "logo_corp", "Konsularkreuzer, Korvetten und zivile Forschungsschiffe."),
            CompanyTemplate("sullust_freight", "SFRT", "Sullustan Rim Transport", SectorType.LOGISTICS, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "sullust", 126.0, 1_800_000L, 0.19, 0.21, 0.18, 0.09, 0.023, -22, true, "logo_sorosuub", "Zuverlässige Frachtrouten zwischen Sullust, Eriadu und Corellia."),
            CompanyTemplate("muun_insurance", "MINS", "Muunilinst Sovereign Assurance", SectorType.BANKING, ExchangeId.MUUNILINST_BOURSE, FactionId.BANKING_CLAN, "muunilinst", 276.0, 2_000_000L, 0.34, 0.30, 0.24, 0.08, 0.032, -22, true, "logo_igbc", "Großrisiko- und Kriegsversicherungen für galaktische Konzerne."),
            CompanyTemplate("coruscant_consumer", "CCMG", "Core Worlds Retail Holdings", SectorType.CONSUMER, ExchangeId.CORUSCANT_GALACTIC, FactionId.REPUBLIC, "coruscant", 118.0, 2_700_000L, 0.21, 0.19, 0.16, 0.07, 0.030, -22, true, "logo_corp", "Galaktische Handelsketten und Zivilversorgung in den Kernwelten."),
            CompanyTemplate("kamino_hydro", "KHYD", "Kamino Deep-Sea Energy", SectorType.ENERGY, ExchangeId.OUTER_RIM_FREE, FactionId.REPUBLIC, "kamino", 132.0, 1_350_000L, 0.22, 0.16, 0.21, 0.10, 0.022, -22, true, "logo_energy", "Gezeitenkraftwerke und Energieversorgung für tipocanische Anlagen."),
            CompanyTemplate("fondor_logistics", "FLOG", "Fondor Heavy Tug & Salvage", SectorType.LOGISTICS, ExchangeId.KUAT_INDUSTRIAL, FactionId.REPUBLIC, "fondor", 114.0, 1_600_000L, 0.18, 0.22, 0.19, 0.09, 0.022, -22, true, "logo_corp", "Bergungsschlepper und Werftlogistik für beschädigte Großkampfschiffe.")
        )

        canonTemplates.forEach { t ->
            val mcap = t.price * t.shares
            val totalAssets = mcap * (1.15 + t.debtRatio)
            val cash = totalAssets * t.cashRatio
            val debt = totalAssets * t.debtRatio
            val qRev = (mcap * 0.09) * (0.85 + rng.nextDouble() * 0.30)
            val qNet = qRev * t.margin
            val qExp = qRev - qNet
            val listed = t.availableYear <= config.startYear
            list += Company(
                id = t.id,
                ticker = t.ticker,
                name = t.name,
                sector = t.sector,
                exchangeId = t.exchange,
                factionId = t.faction,
                headquartersPlanetId = t.hqPlanet,
                descriptionDe = t.desc,
                availableFromYear = t.availableYear,
                isAltTimeline = t.altTimeline,
                isListed = listed,
                logoAssetKey = t.logoKey,
                customLogoPrimaryHex = t.faction.colorHex,
                totalShares = t.shares,
                freeFloatShares = (t.shares * 0.65).toLong(),
                currentPrice = t.price,
                previousClosePrice = t.price,
                ipoPrice = t.price,
                cash = cash,
                totalAssets = totalAssets,
                totalDebt = debt,
                quarterlyRevenue = qRev,
                quarterlyExpenses = qExp,
                quarterlyNetIncome = qNet,
                dividendYieldAnnual = t.divYield,
                annualGrowthRate = t.growth,
                volatility = 0.018 + rng.nextDouble() * 0.022,
                creditRating = when {
                    t.debtRatio < 0.18 -> "AA"
                    t.debtRatio < 0.28 -> "A"
                    else -> "BBB"
                },
                reputation = 0.65 + rng.nextDouble() * 0.25,
                employeeCount = (t.shares / 18L).coerceAtLeast(8_000L),
                candles = initialCandles(t.price, 0.020, rng)
            )
        }

        return list.associateBy { it.id }
    }

    private fun initialCandles(currentPrice: Double, vol: Double, rng: DeterministicRng): List<Candle> {
        val count = 30
        val prices = DoubleArray(count + 1)
        prices[count] = currentPrice
        for (i in count - 1 downTo 0) {
            val step = 1.0 + rng.nextGaussian() * vol * 0.6
            prices[i] = (prices[i + 1] / step.coerceIn(0.92, 1.08)).coerceAtLeast(1.0)
        }
        val candles = mutableListOf<Candle>()
        for (i in 0 until count) {
            val open = prices[i]
            val close = prices[i + 1]
            val high = maxOf(open, close) * (1.0 + rng.nextDouble() * vol * 0.5)
            val low = minOf(open, close) * (1.0 - rng.nextDouble() * vol * 0.5).coerceAtLeast(0.5)
            val volume = (15_000L + rng.nextInt(85_000)).toLong()
            candles += Candle(
                dayIndex = (i - count).toLong(),
                open = open,
                high = high,
                low = low,
                close = close,
                volume = volume
            )
        }
        return candles
    }
}

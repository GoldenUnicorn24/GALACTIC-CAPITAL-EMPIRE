package com.gar.galacticcapital.sim.data

import com.gar.galacticcapital.sim.model.*

object SeedShipsAndPlanets {

    fun buildShipClasses(): Map<String, ShipClassSpec> {
        val base = listOf(
            // === REPUBLIC / GAR CAPITAL SHIPS ===
            spec("venator_mk1", "Venator-Klasse Sternenzerstörer", "Mk I (Standard)", ShipCategory.STAR_DESTROYER, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -22, false, 1137.0, 5_900_000.0, 14_500.0, 45, 7400, 420, 20000.0, 92.0, 88.0, 84.0, 62.0, "ship_venator", "Rückgrat der republikanischen Flotte: Schlachtschiff und Großträger in einem."),
            spec("venator_command", "Venator-Klasse Sternenzerstörer", "Kommando-Variante", ShipCategory.STAR_DESTROYER, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -21, false, 1137.0, 6_800_000.0, 16_500.0, 52, 7800, 360, 18000.0, 98.0, 95.0, 88.0, 60.0, "ship_venator", "Verstärkte Kommandobrücke, verbesserte Langstreckensensoren und Flotten-C2."),
            spec("venator_carrier", "Venator-Klasse Sternenzerstörer", "Träger-Ausbau", ShipCategory.CARRIER, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -21, true, 1137.0, 6_200_000.0, 15_000.0, 48, 7200, 540, 22000.0, 82.0, 86.0, 80.0, 63.0, "ship_venator", "Erweiterte Hangardecks für maximale Raumjäger-Projektion."),
            spec("venator_mk2", "Venator-Klasse Sternenzerstörer", "Mk II (Refit)", ShipCategory.STAR_DESTROYER, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -20, true, 1155.0, 7_400_000.0, 17_800.0, 55, 7600, 440, 21000.0, 108.0, 98.0, 94.0, 64.0, "ship_venator", "Modernisierte SPHA-T-Bauchbatterie und verbesserte Reaktorpanzerung."),
            spec("acclamator_1", "Acclamator I-Klasse", "Angriffstransporter", ShipCategory.ASSAULT_TRANSPORT, "rothana", "Rothana Heavy Engineering", FactionId.REPUBLIC, -22, false, 752.0, 2_900_000.0, 7_200.0, 28, 700, 80, 11250.0, 54.0, 62.0, 64.0, 68.0, "ship_acclamator", "Erstes Großschiff der GAR; landefähig, transportiert bis zu 16.000 Klontruppen."),
            spec("acclamator_2", "Acclamator II-Klasse", "Schwere Fregatte", ShipCategory.FRIGATE, "rothana", "Rothana Heavy Engineering", FactionId.REPUBLIC, -21, false, 752.0, 3_450_000.0, 8_400.0, 32, 850, 48, 6000.0, 72.0, 70.0, 72.0, 66.0, "ship_acclamator", "Umgerüsteter Acclamator mit verstärkter Orbital- und Schiffsbewaffnung."),
            spec("acclamator_carrier", "Acclamator-Klasse", "Jägerträger-Umbau", ShipCategory.CARRIER, "rothana", "Rothana Heavy Engineering", FactionId.REPUBLIC, -22, true, 752.0, 3_100_000.0, 7_600.0, 30, 780, 156, 8000.0, 48.0, 60.0, 60.0, 67.0, "ship_acclamator", "Übergangsträger der frühen Aufbauphase bis zur Indienststellung der Venatoren."),
            spec("acclamator_hospital", "Acclamator-Klasse", "Lazarettschiff", ShipCategory.CIVILIAN, "rothana", "Rothana Heavy Engineering", FactionId.REPUBLIC, -22, true, 752.0, 2_750_000.0, 6_500.0, 26, 650, 24, 9000.0, 20.0, 68.0, 58.0, 68.0, "ship_acclamator", "Fliegendes Großlazarett mit Bacta-Stationen für Frontsektoren."),
            spec("arquitens_light", "Arquitens-Klasse", "Leichter Kreuzer", ShipCategory.CRUISER, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -22, false, 325.0, 1_450_000.0, 3_600.0, 18, 100, 6, 3500.0, 42.0, 46.0, 44.0, 78.0, "ship_arquitens", "Schneller leichter Kreuzer für Patrouillen, Konvoischutz und Aufklärung."),
            spec("arquitens_command", "Arquitens-Klasse", "Kommandokreuzer", ShipCategory.CRUISER, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -20, false, 325.0, 1_850_000.0, 4_200.0, 21, 130, 8, 3000.0, 48.0, 54.0, 50.0, 76.0, "ship_arquitens", "Verbesserter Arquitens mit verstärktem Sensor-Array und Vierlings-Turbolasern."),
            spec("consular_base", "Consular-Klasse", "Raumkreuzer", ShipCategory.CORVETTE, "cec", "Corellian Engineering Corporation", FactionId.REPUBLIC, -22, false, 115.0, 480_000.0, 1_100.0, 10, 9, 0, 1200.0, 14.0, 24.0, 22.0, 82.0, "ship_consular", "Diplomatischer Kurierkreuzer der Galaktischen Republik."),
            spec("consular_c70", "Consular-Klasse (Charger c70)", "Kriegs-Refit", ShipCategory.CORVETTE, "cec", "Corellian Engineering Corporation", FactionId.REPUBLIC, -22, false, 138.0, 690_000.0, 1_650.0, 12, 16, 2, 950.0, 28.0, 32.0, 30.0, 84.0, "ship_consular", "Bewaffnete Militärvariante mit Zwillings-Turbolasern und verstärkten Schilden."),
            spec("victory_1", "Victory I-Klasse Sternenzerstörer", "Standard (ab 19 VSY)", ShipCategory.STAR_DESTROYER, "rendili", "Rendili StarDrive", FactionId.REPUBLIC, -19, false, 900.0, 6_400_000.0, 15_800.0, 50, 5200, 24, 8100.0, 112.0, 94.0, 96.0, 52.0, "ship_victory", "Schwerer Raketen- und Turbolaser-Sternenzerstörer, entworfen von Walex Blissex."),
            spec("victory_2", "Victory II-Klasse Sternenzerstörer", "Raumüberlegenheit (ab 18 VSY)", ShipCategory.STAR_DESTROYER, "rendili", "Rendili StarDrive", FactionId.REPUBLIC, -18, false, 900.0, 7_100_000.0, 16_900.0, 54, 5400, 24, 8100.0, 118.0, 102.0, 98.0, 58.0, "ship_victory", "Verbesserte Ionenkanonen und stärkere Tiefraum-Antriebe."),
            spec("dreadnaught_heavy", "Dreadnaught-Klasse", "Schwerer Kreuzer", ShipCategory.CRUISER, "rendili", "Rendili StarDrive", FactionId.REPUBLIC, -22, false, 600.0, 2_400_000.0, 6_800.0, 26, 16000, 12, 9000.0, 64.0, 66.0, 74.0, 54.0, "ship_cruiser", "Bewährter, stark gepanzerter Schwerer Kreuzer mit hohem Personalbedarf."),
            spec("dreadnaught_auto", "Dreadnaught-Klasse", "Automatisiert (Katana-Standard)", ShipCategory.CRUISER, "rendili", "Rendili StarDrive", FactionId.REPUBLIC, -21, true, 600.0, 2_950_000.0, 5_200.0, 29, 2200, 12, 9000.0, 66.0, 68.0, 74.0, 56.0, "ship_cruiser", "Vollvernetzte Automatisierung reduziert Besatzung und laufende Kosten drastisch."),
            spec("pelta_medical", "Pelta-Klasse", "Lazarettfregatte", ShipCategory.FRIGATE, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -22, false, 282.0, 1_150_000.0, 2_700.0, 16, 900, 4, 4200.0, 18.0, 42.0, 40.0, 72.0, "ship_frigate", "Versorgungs- und Lazarettfregatte der Republik."),
            spec("pelta_command", "Pelta-Klasse", "Kommandofregatte", ShipCategory.FRIGATE, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -21, false, 282.0, 1_380_000.0, 3_200.0, 18, 950, 6, 3600.0, 34.0, 48.0, 46.0, 73.0, "ship_frigate", "Gefechtsvariante mit taktischem Lagezentrum und verstärkter Punktverteidigung."),
            spec("carrack_cruiser", "Carrack-Klasse", "Leichter Kreuzer", ShipCategory.CRUISER, "damorian", "Damorian / KDY", FactionId.REPUBLIC, -22, false, 350.0, 1_620_000.0, 3_900.0, 20, 1090, 4, 3500.0, 52.0, 50.0, 56.0, 82.0, "ship_arquitens", "Extrem schneller Anti-Korvetten- und Eskortkreuzer."),
            spec("cr90_corvette", "CR90 Corellian Corvette", "Blockadebrecher", ShipCategory.CORVETTE, "cec", "Corellian Engineering Corporation", FactionId.REPUBLIC, -22, false, 150.0, 760_000.0, 1_800.0, 12, 46, 0, 3000.0, 26.0, 30.0, 28.0, 88.0, "ship_consular", "Vielseitige schnelle Korvette für Eskorte, Diplomatie und Blockadedurchbruch."),
            spec("cr90_gunship", "CR90 Corellian Corvette", "Kanonenboot-Refit", ShipCategory.CORVETTE, "cec", "Corellian Engineering Corporation", FactionId.REPUBLIC, -21, true, 150.0, 920_000.0, 2_150.0, 14, 64, 0, 1800.0, 36.0, 35.0, 34.0, 86.0, "ship_consular", "Zusätzliche Vierlingslaser und Raketenwerfer gegen Droidenjäger."),
            spec("dp20_gunship", "DP20 Corellian Gunship", "Schweres Kanonenboot", ShipCategory.CORVETTE, "cec", "Corellian Engineering Corporation", FactionId.REPUBLIC, -22, false, 120.0, 880_000.0, 2_100.0, 13, 91, 0, 300.0, 42.0, 34.0, 36.0, 87.0, "ship_consular", "Reines Kampfschiff mit enormer Feuerkraft im Verhältnis zur Größe."),
            spec("hammerhead_corvette", "Sphyrna-Klasse Hammerhead", "Korvette", ShipCategory.CORVETTE, "cec", "Corellian Engineering Corporation", FactionId.REPUBLIC, -22, false, 116.0, 640_000.0, 1_550.0, 11, 35, 0, 2200.0, 24.0, 32.0, 38.0, 80.0, "ship_consular", "Verstärkter Bugrahmen, beliebt bei planetaren Verteidigungsflotten."),
            spec("praetor_mk1", "Praetor Mark I-Klasse", "Schlachtkreuzer", ShipCategory.DREADNOUGHT, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -20, false, 4800.0, 24_000_000.0, 58_000.0, 110, 42000, 120, 45000.0, 210.0, 200.0, 195.0, 44.0, "ship_victory", "Gigantischer Schlachtkreuzer der Kernwelten-Sektorflotten."),
            spec("mandator_2", "Mandator II-Klasse", "Sternendreadnought", ShipCategory.DREADNOUGHT, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -20, false, 8000.0, 42_000_000.0, 95_000.0, 150, 85000, 240, 80000.0, 310.0, 290.0, 300.0, 38.0, "ship_victory", "Mächtigster Dreadnought der Republik zur Verteidigung von Kuat und Coruscant."),
            spec("invincible_dread", "Invincible-Klasse", "Dreadnought (Altbestand)", ShipCategory.DREADNOUGHT, "rendili", "Rendili StarDrive", FactionId.REPUBLIC, -22, false, 2011.0, 5_200_000.0, 14_000.0, 46, 23000, 36, 18000.0, 84.0, 78.0, 86.0, 42.0, "ship_cruiser", "Veralteter aber schwer gepanzerter Großkreuzer der Sektorflotten."),
            spec("procurator_bc", "Procurator-Klasse", "Schlachtkreuzer", ShipCategory.DREADNOUGHT, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -22, false, 2500.0, 11_500_000.0, 26_000.0, 75, 19000, 72, 24000.0, 138.0, 132.0, 130.0, 48.0, "ship_victory", "Schwerer Schlachtkreuzer der Kuat-Sektorverteidigung."),
            spec("stealth_corvette", "IPV-2C Stealth-Korvette", "Tarn-Prototyp", ShipCategory.CORVETTE, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -21, false, 99.0, 2_250_000.0, 4_800.0, 24, 12, 0, 200.0, 32.0, 36.0, 28.0, 92.0, "ship_consular", "Hochgeheimer Prototyp mit Tarnfeldgenerator für Geheimdienst-Operationen."),
            spec("secutor_carrier", "Secutor-Klasse", "Schwerer Sternenzerstörer-Träger", ShipCategory.CARRIER, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -19, false, 2200.0, 12_800_000.0, 29_000.0, 82, 20000, 680, 32000.0, 130.0, 142.0, 136.0, 50.0, "ship_venator", "Überschwerer Flottenträger als Weiterentwicklung der Venator-Doktrin."),

            // === CIS / SEPARATIST CAPITAL SHIPS ===
            spec("providence_carrier", "Providence-Klasse", "Träger/Zerstörer", ShipCategory.STAR_DESTROYER, "free_dac", "Free Dac Volunteers Engineering", FactionId.CIS, -22, false, 1088.0, 5_600_000.0, 13_200.0, 42, 600, 240, 18000.0, 90.0, 92.0, 82.0, 64.0, "ship_providence", "Flaggschiff-Klasse der CIS mit hoher Feuerkraft und großer Droidenjäger-Kapazität."),
            spec("providence_dread", "Providence-Klasse", "Dreadnought (2177m)", ShipCategory.DREADNOUGHT, "free_dac", "Free Dac Volunteers Engineering", FactionId.CIS, -20, false, 2177.0, 13_500_000.0, 28_000.0, 78, 1200, 480, 36000.0, 165.0, 160.0, 150.0, 56.0, "ship_providence", "Vergrößerte Kommandovariante nach Vorbild der Invisible Hand / Invincible."),
            spec("munificent_frigate", "Munificent-Klasse", "Sternenfregatte", ShipCategory.FRIGATE, "hoersch_kessel", "Hoersch-Kessel Drive", FactionId.CIS, -22, false, 825.0, 2_600_000.0, 5_800.0, 25, 200, 48, 8000.0, 76.0, 64.0, 52.0, 66.0, "ship_munificent", "Kampf- und Kommunikationsfregatte des InterGalactic Banking Clan."),
            spec("munificent_comms", "Munificent-Klasse", "HoloNet-Störfregatte", ShipCategory.FRIGATE, "hoersch_kessel", "Hoersch-Kessel Drive", FactionId.CIS, -21, true, 825.0, 2_950_000.0, 6_400.0, 28, 220, 36, 7000.0, 72.0, 70.0, 54.0, 66.0, "ship_munificent", "Spezialisiert auf elektronische Kampfführung und Subraum-Blockaden."),
            spec("recusant_light", "Recusant-Klasse", "Leichter Zerstörer", ShipCategory.CRUISER, "hoersch_kessel", "Hoersch-Kessel Drive", FactionId.CIS, -22, false, 1187.0, 3_200_000.0, 6_900.0, 28, 300, 120, 6500.0, 86.0, 56.0, 50.0, 68.0, "ship_recusant", "Kostengünstiger, feuerstarker Zerstörer der Commerce Guild in Schwarmtaktik."),
            spec("recusant_dread", "Recusant-Klasse", "Dreadnought-Variante", ShipCategory.DREADNOUGHT, "hoersch_kessel", "Hoersch-Kessel Drive", FactionId.CIS, -20, false, 2400.0, 9_800_000.0, 20_500.0, 64, 650, 240, 14000.0, 158.0, 118.0, 112.0, 58.0, "ship_recusant", "Schwere Großausführung der Recusant-Linie für Liniengefechte."),
            spec("lucrehulk_battleship", "Lucrehulk-Klasse", "Schlachtschiff", ShipCategory.DREADNOUGHT, "hoersch_kessel", "Hoersch-Kessel Drive", FactionId.CIS, -22, false, 3170.0, 16_500_000.0, 34_000.0, 88, 300, 1500, 120000.0, 148.0, 178.0, 170.0, 36.0, "ship_lucrehulk", "Umgerüsteter gigantischer Handelsföderations-Frachter mit enormen Schilden und Jägerhangars."),
            spec("lucrehulk_freighter", "Lucrehulk-Klasse", "LH-3210 Frachter", ShipCategory.FREIGHTER, "hoersch_kessel", "Hoersch-Kessel Drive", FactionId.TRADE_FEDERATION, -22, false, 3170.0, 11_200_000.0, 19_000.0, 70, 150, 120, 500000.0, 42.0, 120.0, 130.0, 34.0, "ship_lucrehulk", "Größtes ziviles Massenfrachtschiff der Galaxis."),
            spec("lucrehulk_droid_ctrl", "Lucrehulk-Klasse", "Droidenkontrollschiff", ShipCategory.CARRIER, "hoersch_kessel", "Hoersch-Kessel Drive", FactionId.CIS, -22, false, 3170.0, 17_800_000.0, 36_000.0, 92, 350, 1500, 95000.0, 142.0, 185.0, 172.0, 35.0, "ship_lucrehulk", "Zentraler Kommandoknoten für planetare Droidenarmeen."),
            spec("subjugator_heavy", "Subjugator-Klasse", "Schwerer Kreuzer (Malevolence)", ShipCategory.DREADNOUGHT, "free_dac", "Free Dac Volunteers Engineering", FactionId.CIS, -21, false, 4845.0, 29_500_000.0, 62_000.0, 120, 900, 180, 30000.0, 245.0, 220.0, 210.0, 46.0, "ship_providence", "Experimenteller Ionenimpuls-Schlachtkreuzer der Konföderation."),
            spec("captor_munitions", "Captor-Klasse", "Schwerer Munitionskreuzer", ShipCategory.CRUISER, "kdy", "Kuat / Trade Federation", FactionId.CIS, -22, false, 950.0, 2_850_000.0, 6_100.0, 26, 280, 96, 25000.0, 58.0, 62.0, 60.0, 58.0, "ship_cruiser", "Bewaffneter Nachschub- und Trägerkreuzer."),
            spec("hardcell_transport", "Hardcell-Klasse", "Interstellarer Transporter", ShipCategory.ASSAULT_TRANSPORT, "techno_union", "Techno Union", FactionId.CIS, -22, false, 220.0, 620_000.0, 1_400.0, 11, 40, 0, 8500.0, 16.0, 26.0, 28.0, 74.0, "ship_freighter", "Techno-Union-Truppen- und Treibstofftransporter."),
            spec("diamond_cruiser", "Diamond-Klasse", "Kreuzer", ShipCategory.CRUISER, "commerce_guild", "Commerce Guild", FactionId.CIS, -22, false, 290.0, 980_000.0, 2_200.0, 15, 60, 12, 4200.0, 32.0, 38.0, 36.0, 72.0, "ship_frigate", "Kompakter Begleit- und Patrouillenkreuzer der Commerce Guild."),
            spec("c9979_lander", "C-9979 Landungsschiff", "Invasionstransporter", ShipCategory.ASSAULT_TRANSPORT, "haor_chall", "Haor Chall Engineering", FactionId.CIS, -22, false, 210.0, 540_000.0, 1_200.0, 10, 88, 0, 12000.0, 18.0, 24.0, 30.0, 62.0, "ship_freighter", "Standard-Landungsschiff der Handelsföderation für AATs und Droiden."),

            // === GOZANTI & MULTI-FACTION ESCORTS ===
            spec("gozanti_cruiser", "Gozanti-Klasse", "Bewaffneter Frachter", ShipCategory.FREIGHTER, "cec", "Corellian Engineering Corporation", FactionId.INDEPENDENT, -22, false, 63.8, 280_000.0, 640.0, 7, 12, 4, 1500.0, 14.0, 18.0, 20.0, 78.0, "ship_gozanti", "Robuster leichter Frachter und Jägerträger für bis zu 4 angekoppelte Raumjäger."),
            spec("gozanti_assault", "Gozanti-Klasse", "Militär-Träger", ShipCategory.CORVETTE, "cec", "Corellian Engineering Corporation", FactionId.REPUBLIC, -21, false, 63.8, 360_000.0, 820.0, 8, 18, 4, 900.0, 20.0, 22.0, 24.0, 79.0, "ship_gozanti", "Militärisch aufgerüsteter Gozanti für Konvoischutz und Systempatrouillen."),
            spec("gozanti_cis", "Gozanti-Klasse", "CIS-Variante", ShipCategory.CORVETTE, "cec", "Corellian Engineering Corporation", FactionId.CIS, -22, false, 63.8, 310_000.0, 700.0, 7, 10, 4, 1100.0, 18.0, 20.0, 22.0, 78.0, "ship_gozanti", "Mit Droiden-Kontrollmodul und externen Vulture-Halterungen."),

            // === REPUBLIC STARFIGHTERS, BOMBERS & GUNSHIPS ===
            spec("v19_torrent", "V-19 Torrent", "Raumjäger", ShipCategory.STARFIGHTER, "slayn_korpil", "Slayn & Korpil", FactionId.REPUBLIC, -22, false, 6.0, 65_000.0, 160.0, 3, 1, 0, 0.0, 14.0, 10.0, 10.0, 94.0, "ship_v19", "Erster Standard-Raumjäger der Klontruppen in der frühen Phase der Klonkriege."),
            spec("v19_longrange", "V-19 Torrent", "Langstrecken-Hyperantrieb", ShipCategory.STARFIGHTER, "slayn_korpil", "Slayn & Korpil", FactionId.REPUBLIC, -21, true, 6.2, 82_000.0, 195.0, 3, 1, 0, 0.0, 15.0, 12.0, 11.0, 93.0, "ship_starfighter", "Mit integriertem Klasse-1-Hyperantrieb für unabhängige Aufklärung."),
            spec("arc_170", "ARC-170 Sternenjäger", "Schwerer Aufklärungsjäger", ShipCategory.STARFIGHTER, "incom", "Incom / Subpro", FactionId.REPUBLIC, -21, false, 12.7, 155_000.0, 380.0, 5, 3, 0, 0.0, 28.0, 22.0, 22.0, 88.0, "ship_arc170", "Schwerer Dreisitzer-Raumjäger mit Heckgeschütz, Torpedos und eigenem Hyperantrieb."),
            spec("arc_170_recon", "ARC-170 Sternenjäger", "Langstrecken-Aufklärer", ShipCategory.STARFIGHTER, "incom", "Incom / Subpro", FactionId.REPUBLIC, -20, true, 12.7, 172_000.0, 410.0, 5, 3, 0, 0.0, 24.0, 24.0, 22.0, 90.0, "ship_arc170", "Verstärkte Sensorik für tiefe Aufklärungsflüge im Separatistengebiet."),
            spec("z95_clone", "Z-95 Headhunter (Klon-Variante)", "Mehrzweckjäger", ShipCategory.STARFIGHTER, "incom", "Incom / Subpro", FactionId.REPUBLIC, -22, false, 16.7, 78_000.0, 185.0, 3, 1, 0, 0.0, 17.0, 13.0, 12.0, 92.0, "ship_starfighter", "Bewährter und wartungsarmer Raumjäger der GAR-Luftwaffe."),
            spec("z95_af4", "Z-95-AF4 Headhunter", "Zivil-/Sektorvariante", ShipCategory.STARFIGHTER, "incom", "Incom / Subpro", FactionId.INDEPENDENT, -22, false, 11.8, 62_000.0, 145.0, 3, 1, 0, 0.0, 14.0, 11.0, 10.0, 90.0, "ship_starfighter", "Weitverbreiteter Sektorverteidigungsjäger."),
            spec("v_wing", "Alpha-3 Nimbus V-Wing", "Abfangjäger", ShipCategory.STARFIGHTER, "kuat_systems", "Kuat Systems Engineering", FactionId.REPUBLIC, -20, false, 7.9, 102_000.0, 240.0, 4, 1, 0, 0.0, 20.0, 15.0, 13.0, 98.0, "ship_starfighter", "Hochmanövrierfähiger Abfangjäger für Venator-Trägergruppen."),
            spec("v_wing_escort", "Alpha-3 Nimbus V-Wing", "Eskort-Modifikation", ShipCategory.STARFIGHTER, "kuat_systems", "Kuat Systems Engineering", FactionId.REPUBLIC, -19, true, 7.9, 118_000.0, 270.0, 4, 1, 0, 0.0, 22.0, 18.0, 15.0, 97.0, "ship_starfighter", "Verstärkte Deflektorschilde für Konvoischutz."),
            spec("y_wing_btlb", "BTL-B Y-Wing", "Schwerer Bomber", ShipCategory.BOMBER, "koensayr", "Koensayr Manufacturing", FactionId.REPUBLIC, -22, false, 23.4, 135_000.0, 320.0, 4, 2, 0, 0.0, 32.0, 24.0, 26.0, 76.0, "ship_ywing", "Schwer gepanzerter Bomber mit Protonentorpedos und Ionengeschützturm."),
            spec("y_wing_btls3", "BTL-S3 Y-Wing", "Aufklärungsbomber", ShipCategory.BOMBER, "koensayr", "Koensayr Manufacturing", FactionId.REPUBLIC, -20, false, 16.0, 142_000.0, 330.0, 4, 2, 0, 0.0, 30.0, 24.0, 24.0, 79.0, "ship_ywing", "Kompaktere Weiterentwicklung mit verbesserter Wartbarkeit."),
            spec("delta_7", "Delta-7 Aethersprite", "Jedi-Sternenjäger", ShipCategory.STARFIGHTER, "kuat_systems", "Kuat Systems Engineering", FactionId.REPUBLIC, -22, false, 8.0, 180_000.0, 350.0, 5, 1, 0, 0.0, 18.0, 16.0, 12.0, 102.0, "ship_jedi_fighter", "Ultraschneller Präzisionsjäger für Jedi-Generäle (mit Hyperraumring)."),
            spec("delta_7b", "Delta-7B Aethersprite", "Jedi-Kommandojäger", ShipCategory.STARFIGHTER, "kuat_systems", "Kuat Systems Engineering", FactionId.REPUBLIC, -21, false, 8.0, 195_000.0, 370.0, 5, 1, 0, 0.0, 20.0, 18.0, 14.0, 103.0, "ship_jedi_fighter", "Zentral platzierter Astromech-Schacht und verstärkte Energieverteilung."),
            spec("eta_2", "Eta-2 Actis-Klasse", "Jedi-Abfangjäger", ShipCategory.STARFIGHTER, "kuat_systems", "Kuat Systems Engineering", FactionId.REPUBLIC, -20, false, 5.47, 290_000.0, 520.0, 6, 1, 0, 0.0, 26.0, 16.0, 12.0, 110.0, "ship_jedi_fighter", "Extrem agiler Hochleistungs-Abfangjäger der späten Klonkriege."),
            spec("n1_starfighter", "N-1 Naboo Starfighter", "Raumjäger", ShipCategory.STARFIGHTER, "theed_palace", "Theed Palace Space Vessel Eng.", FactionId.REPUBLIC, -22, false, 11.0, 125_000.0, 260.0, 4, 1, 0, 0.0, 16.0, 16.0, 14.0, 96.0, "ship_starfighter", "Eleganter Raumjäger der Naboo-Sicherheitskräfte mit eigenem Hyperantrieb."),
            spec("laat_i", "LAAT/i Kanonenboot", "Infanterie-Kanonenboot", ShipCategory.GUNSHIP, "rothana", "Rothana Heavy Engineering", FactionId.REPUBLIC, -22, false, 17.4, 85_000.0, 210.0, 3, 2, 0, 30.0, 20.0, 12.0, 18.0, 74.0, "ship_laat_i", "Atmosphären- und Raum-Kanonenboot für 30 Klontruppen."),
            spec("laat_c", "LAAT/c Träger", "Schwerlast-Kanonenboot", ShipCategory.GUNSHIP, "rothana", "Rothana Heavy Engineering", FactionId.REPUBLIC, -22, false, 28.8, 110_000.0, 260.0, 4, 2, 0, 80.0, 12.0, 12.0, 22.0, 68.0, "ship_gunship", "Transportiert AT-TE-Kampfläufer direkt ins Gefechtsgebiet."),
            spec("nu_shuttle", "Nu-Klasse Angriffsshuttle", "Truppenshuttle", ShipCategory.GUNSHIP, "cygnus", "Cygnus / Sienar", FactionId.REPUBLIC, -22, false, 18.9, 140_000.0, 310.0, 4, 2, 0, 50.0, 18.0, 20.0, 20.0, 80.0, "ship_gunship", "Langstrecken-Angriffs- und Kommandoshuttle der GAR."),
            spec("rho_shuttle", "Rho-Klasse Transportshuttle", "Schweres Shuttle", ShipCategory.GUNSHIP, "cygnus", "Cygnus / Sienar", FactionId.REPUBLIC, -21, false, 24.0, 165_000.0, 350.0, 4, 2, 0, 120.0, 16.0, 22.0, 22.0, 76.0, "ship_gunship", "Abwerfbares Fracht- und Truppenmodul für schnelle Landungsoperationen."),
            spec("havoc_bomber", "Scurrg H-6 Prototyp", "Schwerer Bomber", ShipCategory.BOMBER, "nubia_star", "Nubia Star Drives", FactionId.INDEPENDENT, -22, false, 22.0, 168_000.0, 360.0, 5, 2, 0, 20.0, 34.0, 24.0, 26.0, 80.0, "ship_ywing", "Schwer bewaffneter Bomber für unabhängige Flotten."),

            // === CIS STARFIGHTERS & BOMBERS ===
            spec("vulture_droid", "Vulture-Klasse Droidenjäger", "Standard", ShipCategory.STARFIGHTER, "haor_chall", "Haor Chall Engineering", FactionId.CIS, -22, false, 3.5, 24_000.0, 55.0, 1, 0, 0, 0.0, 10.0, 4.0, 6.0, 92.0, "ship_cis_fighter", "Massenproduzierter Droidenjäger für Schwarmangriffe."),
            spec("hyena_bomber", "Hyena-Klasse Droidenbomber", "Bomber", ShipCategory.BOMBER, "baktoid", "Baktoid Armor Workshop", FactionId.CIS, -22, false, 12.5, 42_000.0, 95.0, 2, 0, 0, 0.0, 22.0, 8.0, 12.0, 78.0, "ship_cis_fighter", "Schwerer Droidenbomber mit Protonenbomben und Erschütterungsraketen."),
            spec("tri_fighter", "Droid Tri-Fighter", "Schwerer Abfangjäger", ShipCategory.STARFIGHTER, "colla_designs", "Colla Designs", FactionId.CIS, -20, false, 5.4, 58_000.0, 125.0, 2, 0, 0, 0.0, 22.0, 10.0, 11.0, 104.0, "ship_cis_fighter", "Hochgefährlicher CIS-Abfangjäger mit Buzz-Droiden-Raketen."),
            spec("belbullab_22", "Belbullab-22 Sternenjäger", "Schwerer Jäger", ShipCategory.STARFIGHTER, "feethan", "Feethan Ottraw / CIS", FactionId.CIS, -22, false, 6.7, 148_000.0, 320.0, 4, 1, 0, 0.0, 22.0, 18.0, 18.0, 95.0, "ship_cis_fighter", "Hochwertiger Kommandantenjäger mit schwerer Panzerung."),
            spec("porax_38", "Porax-38 Sternenjäger", "Schwerer Eskortjäger", ShipCategory.STARFIGHTER, "utapau_ports", "Utapau / CIS", FactionId.CIS, -21, false, 12.6, 132_000.0, 290.0, 4, 1, 0, 0.0, 20.0, 20.0, 18.0, 90.0, "ship_cis_fighter", "Langstreckenjäger der MagnaGuard-Einheiten."),
            spec("mankvim_814", "Mankvim-814 Abfangjäger", "Leichter Jäger", ShipCategory.STARFIGHTER, "techno_union", "Techno Union", FactionId.CIS, -22, false, 6.6, 68_000.0, 150.0, 3, 1, 0, 0.0, 15.0, 12.0, 10.0, 96.0, "ship_cis_fighter", "Schneller Abfangjäger der Techno-Union-Systemverteidigung."),
            spec("nantex_fighter", "Nantex-Klasse", "Geonosianischer Jäger", ShipCategory.STARFIGHTER, "geonosis_found", "Geonosian Sonic Foundries", FactionId.CIS, -22, false, 9.8, 74_000.0, 165.0, 3, 1, 0, 0.0, 16.0, 11.0, 11.0, 97.0, "ship_cis_fighter", "Mit Traktorstrahl-Zielerfassung für Geonosianer-Piloten."),
            spec("hmp_gunship", "HMP Droid Gunship", "Schweres Droiden-Kanonenboot", ShipCategory.GUNSHIP, "baktoid", "Baktoid Armor Workshop", FactionId.CIS, -21, false, 12.3, 96_000.0, 220.0, 3, 0, 0, 25.0, 26.0, 16.0, 20.0, 74.0, "ship_cis_fighter", "Schwer gepanzertes CIS-Kanonenboot mit Raketenbatterien."),

            // === FREIGHTERS, LOGISTICS & CIVILIAN VESSELS ===
            spec("yt_1300", "YT-1300 Leichter Frachter", "Standard-Frachter", ShipCategory.FREIGHTER, "cec", "Corellian Engineering Corporation", FactionId.INDEPENDENT, -22, false, 34.7, 115_000.0, 240.0, 4, 2, 0, 450.0, 8.0, 12.0, 14.0, 82.0, "ship_freighter", "Modulares corellianisches Arbeitstier für Eilfracht und Kurierdienste."),
            spec("yt_1930", "YT-1930 Transportfrachter", "Erweiterte Fracht", ShipCategory.FREIGHTER, "cec", "Corellian Engineering Corporation", FactionId.INDEPENDENT, -22, false, 35.0, 138_000.0, 280.0, 4, 2, 0, 800.0, 7.0, 12.0, 14.0, 78.0, "ship_freighter", "Doppelte Frachtkapazität gegenüber der YT-1300-Serie."),
            spec("yt_2000", "YT-2000 Leichter Frachter", "Schwerer Schutz", ShipCategory.FREIGHTER, "cec", "Corellian Engineering Corporation", FactionId.INDEPENDENT, -21, false, 29.4, 165_000.0, 330.0, 5, 2, 0, 620.0, 14.0, 18.0, 18.0, 84.0, "ship_freighter", "Symmetrisches Cockpit und verstärkte Schilde für unsichere Routen."),
            spec("yt_2400", "YT-2400 Leichter Frachter", "Schnellfrachter", ShipCategory.FREIGHTER, "cec", "Corellian Engineering Corporation", FactionId.INDEPENDENT, -20, false, 21.0, 182_000.0, 360.0, 5, 2, 0, 680.0, 15.0, 18.0, 16.0, 88.0, "ship_freighter", "Besonders schneller Hochleistungsfrachter der YT-Familie."),
            spec("action_vi", "Action VI Großfrachter", "Massenfrachter", ShipCategory.FREIGHTER, "cec", "Corellian Engineering Corporation", FactionId.INDEPENDENT, -22, false, 125.0, 520_000.0, 1_150.0, 9, 8, 0, 14000.0, 6.0, 20.0, 24.0, 64.0, "ship_freighter", "Wirtschaftlicher Standard-Großfrachter entlang des Hydian Way."),
            spec("aa_9_liner", "AA-9 Coruscant-Frachter", "Großraum-Transporter", ShipCategory.FREIGHTER, "botajef", "Botajef / CEC", FactionId.REPUBLIC, -22, false, 390.0, 1_180_000.0, 2_400.0, 14, 24, 0, 42000.0, 4.0, 22.0, 26.0, 56.0, "ship_freighter", "Gigantischer Passagier- und Massenguttransporter der Kernwelten."),
            spec("gr_75", "GR-75 Mittlerer Transporter", "Nachschubfrachter", ShipCategory.FREIGHTER, "gallofree", "Gallofree Yards Inc.", FactionId.REPUBLIC, -22, false, 90.0, 390_000.0, 850.0, 8, 6, 0, 19000.0, 4.0, 18.0, 20.0, 66.0, "ship_freighter", "Günstiger, offener Container-Transporter für militärische Nachschubketten."),
            spec("bff_1_bulk", "BFF-1 Bulk Freighter", "Container-Frachter", ShipCategory.FREIGHTER, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -22, false, 121.0, 480_000.0, 1_050.0, 9, 12, 0, 24000.0, 5.0, 18.0, 22.0, 62.0, "ship_freighter", "Standard-Schüttgut- und Containerfrachter der Kuat-Logistik."),
            spec("wayfarer_freighter", "Wayfarer-Klasse", "Mittlerer Frachter", ShipCategory.FREIGHTER, "kdy", "Kuat Drive Yards", FactionId.INDEPENDENT, -22, false, 82.0, 310_000.0, 690.0, 7, 6, 0, 6500.0, 10.0, 16.0, 18.0, 72.0, "ship_freighter", "Abnehmbares Frachtmodul für schnelle Be- und Entladung."),
            spec("bacta_tanker", "Thyferra-Klasse Bacta-Tanker", "Spezialtanker", ShipCategory.FREIGHTER, "thyferra_logistics", "Thyferra Cold-Chain Shipping", FactionId.REPUBLIC, -22, true, 165.0, 740_000.0, 1_500.0, 11, 14, 0, 18000.0, 6.0, 24.0, 24.0, 68.0, "ship_freighter", "Kryo-stabilisierter Spezialtanker für Bacta und medizinische Güter."),
            spec("tibanna_tanker", "Bespin-Klasse Gas-Tanker", "Tibanna-Tanker", ShipCategory.FREIGHTER, "bespin_tibanna", "Cloud City Tibanna Corp", FactionId.INDEPENDENT, -22, true, 190.0, 820_000.0, 1_650.0, 12, 16, 0, 22000.0, 6.0, 26.0, 28.0, 64.0, "ship_freighter", "Hochdruck-Tanker für Tibanna-Gas und Hyperraumtreibstoff."),
            spec("nubian_yacht", "J-Type 327 Nubian", "Diplomatische Yacht", ShipCategory.CIVILIAN, "nubia_star", "Nubia Star Drives", FactionId.REPUBLIC, -22, false, 76.0, 680_000.0, 1_300.0, 10, 6, 0, 400.0, 4.0, 32.0, 20.0, 92.0, "ship_consular", "Hochgeschwindigkeits-Diplomatenschiff mit verchromter Hülle."),
            spec("j_type_barge", "J-Type Diplomatische Barke", "Repräsentationsschiff", ShipCategory.CIVILIAN, "theed_palace", "Theed Palace Space Vessel Eng.", FactionId.REPUBLIC, -22, false, 39.0, 520_000.0, 1_050.0, 9, 5, 0, 250.0, 4.0, 28.0, 18.0, 90.0, "ship_consular", "Schneller Kurier für Senatoren und Konzernvorstände."),
            spec("survey_corvette", "Corellian Survey Vessel", "Forschungs- & Prospektionsschiff", ShipCategory.CIVILIAN, "cec", "Corellian Engineering Corporation", FactionId.REPUBLIC, -22, true, 95.0, 560_000.0, 1_200.0, 10, 18, 0, 1200.0, 8.0, 24.0, 22.0, 80.0, "ship_consular", "Kartografiert Hyperraumrouten und erkundet Rohstoffvorkommen."),
            spec("mining_barge", "SoroSuub Ore Barge", "Bergbauschiff", ShipCategory.FREIGHTER, "sorosuub", "SoroSuub Corporation", FactionId.REPUBLIC, -22, true, 240.0, 960_000.0, 2_100.0, 14, 30, 0, 32000.0, 8.0, 22.0, 32.0, 50.0, "ship_freighter", "Mobiler Asteroiden-Erzabbau und Vorverarbeitung."),
            spec("salvage_tug", "Fondor Heavy Salvage Tug", "Bergungsschlepper", ShipCategory.CIVILIAN, "fondor_logistics", "Fondor Heavy Tug & Salvage", FactionId.REPUBLIC, -22, true, 140.0, 620_000.0, 1_350.0, 11, 22, 0, 8000.0, 10.0, 28.0, 34.0, 60.0, "ship_freighter", "Schleppt manövrierunfähige Kreuzer sicher in Werftdocks."),
            spec("repair_tender", "Kuat Mobile Drydock Tender", "Reparaturschiff", ShipCategory.CIVILIAN, "kdy", "Kuat Drive Yards", FactionId.REPUBLIC, -22, true, 310.0, 1_850_000.0, 3_900.0, 22, 420, 4, 15000.0, 14.0, 44.0, 48.0, 54.0, "ship_frigate", "Ermöglicht Feldreparaturen schwer beschädigter Flotteneinheiten."),
            spec("mandalore_komrk", "Kom'rk-Klasse Gaunlet", "Mandalorianischer Jäger/Transporter", ShipCategory.GUNSHIP, "mandalmotors", "MandalMotors", FactionId.MANDALORE, -22, false, 52.3, 420_000.0, 920.0, 8, 2, 0, 60.0, 28.0, 26.0, 28.0, 92.0, "ship_starfighter", "Schneller mandalorianischer Angriffstransporter mit Schwenkflügeln."),
            spec("mandalore_keldabe", "Keldabe-Klasse Schlachtschiff", "Schwerer Kreuzer", ShipCategory.STAR_DESTROYER, "mandalmotors", "MandalMotors", FactionId.MANDALORE, -20, true, 750.0, 5_100_000.0, 11_800.0, 40, 1800, 36, 9000.0, 94.0, 88.0, 96.0, 66.0, "ship_cruiser", "Beskar-verstärktes mandalorianisches Großkampfschiff mit Schildabsaugung."),
            spec("hutt_chelandion", "Chelandion-Klasse", "Hutt-Kreuzer", ShipCategory.CRUISER, "hutt_shipping", "Nal Hutta Mercantile Fleet", FactionId.HUTT_CARTEL, -22, false, 450.0, 1_950_000.0, 4_400.0, 22, 650, 18, 12000.0, 48.0, 56.0, 58.0, 60.0, "ship_cruiser", "Schwer gepanzerter Konvoi- und Kartellkreuzer."),
            spec("csa_marauder", "Marauder-Klasse Korvette", "CSA-Kampfkorvette", ShipCategory.CORVETTE, "csa_espos", "CSA Security & Logistics", FactionId.CORPORATE_SECTOR, -22, false, 195.0, 1_120_000.0, 2_500.0, 15, 177, 12, 3000.0, 38.0, 40.0, 42.0, 76.0, "ship_frigate", "Bewährte Mehrzweckkorvette des Corporate Sectors mit kleinem Jägerhangar."),
            spec("csa_invincible_refit", "CSA Bulk Cruiser", "Sektorkreuzer", ShipCategory.CRUISER, "rendili", "Rendili StarDrive", FactionId.CORPORATE_SECTOR, -22, false, 600.0, 2_100_000.0, 4_900.0, 24, 1800, 24, 15000.0, 54.0, 58.0, 62.0, 56.0, "ship_cruiser", "Konvoischutz-Kreuzer der Corporate Sector Authority."),
            spec("mon_cala_mc40_proto", "Dac-40 Prototyp-Kreuzer", "Schildkreuzer", ShipCategory.CRUISER, "mon_cala_shipyards", "Mon Calamari Shipyards", FactionId.REPUBLIC, -20, true, 600.0, 3_600_000.0, 8_100.0, 34, 1900, 18, 7000.0, 68.0, 96.0, 74.0, 68.0, "ship_cruiser", "Früher zivil-militärischer Mon-Calamari-Kreuzer mit extrem starken Schilden.")
        )

        // Generate additional authentic specialized variants to reach >= 105 distinct ship classes/variants
        val variants = mutableListOf<ShipClassSpec>()
        variants.addAll(base)

        val variantTemplates = listOf(
            Triple("venator_mk1", "Sektor-Flaggschiff", 1.18),
            Triple("venator_mk1", "Langstrecken-Patrouille", 1.06),
            Triple("acclamator_1", "Blockade-Transporter", 1.08),
            Triple("acclamator_2", "Artillerie-Unterstützung", 1.12),
            Triple("arquitens_light", "Konvoi-Eskorte", 1.04),
            Triple("arquitens_light", "Sensor-Aufklärer", 1.10),
            Triple("consular_c70", "Schnellkurier", 1.05),
            Triple("dreadnaught_heavy", "Kuat-Refit", 1.10),
            Triple("pelta_command", "Logistik-Fregatte", 1.05),
            Triple("cr90_corvette", "Diplomatische Garde", 1.08),
            Triple("dp20_gunship", "Anti-Jäger-Flak", 1.07),
            Triple("victory_1", "Belagerungs-Variante", 1.14),
            Triple("providence_carrier", "Blockade-Kommando", 1.12),
            Triple("munificent_frigate", "Schatz-Eskorte", 1.06),
            Triple("recusant_light", "Schnellangriff", 1.05),
            Triple("lucrehulk_battleship", "Belagerungskern", 1.15),
            Triple("gozanti_cruiser", "Gepanzerter Werttransporter", 1.12),
            Triple("v19_torrent", "Staffelführer", 1.10),
            Triple("arc_170", "Torpedo-Spezialist", 1.12),
            Triple("z95_clone", "Nachtjäger", 1.08),
            Triple("v_wing", "Hyperraum-Ring-Paket", 1.14),
            Triple("y_wing_btlb", "Ionen-Störbomber", 1.09),
            Triple("laat_i", "Weltraum-Kommando", 1.15),
            Triple("yt_1300", "Schmuggler-Modifikation", 1.18),
            Triple("action_vi", "Bewaffneter Konvoifrachter", 1.15),
            Triple("gr_75", "Bacta-Kühltransporter", 1.12),
            Triple("bff_1_bulk", "Erz-Großfrachter", 1.08),
            Triple("carrack_cruiser", "Abfang-Kreuzer", 1.09),
            Triple("hammerhead_corvette", "Ramm-Refit", 1.10),
            Triple("vulture_droid", "Schwerer Raketenträger", 1.12),
            Triple("hyena_bomber", "Minenleger", 1.10),
            Triple("tri_fighter", "Kommando-Droidenjäger", 1.15),
            Triple("mandalore_komrk", "Aufklärungs-Variante", 1.08),
            Triple("csa_marauder", "Raketen-Korvette", 1.12),
            Triple("aa_9_liner", "Truppentransport-Umbau", 1.10),
            Triple("wayfarer_freighter", "Gepanzerter Kurier", 1.11),
            Triple("nubian_yacht", "Sicherheits-Escort", 1.15),
            Triple("repair_tender", "Flotten-Versorger", 1.10),
            Triple("mining_barge", "Tiefraum-Raffinerie", 1.16),
            Triple("venator_mk2", "Schild-Kommandoschiff", 1.12),
            Triple("acclamator_2", "Truppen-Landungsschiff Mk II", 1.07),
            Triple("providence_dread", "Flaggschiff-Ausbau", 1.10),
            Triple("munificent_comms", "Langstrecken-Relais", 1.08),
            Triple("recusant_dread", "Schwere Breitseite", 1.11),
            Triple("victory_2", "Flotten-Flaggschiff", 1.12),
            Triple("delta_7b", "Langstrecken-Abfangjäger", 1.09),
            Triple("eta_2", "Kommando-Staffelführer", 1.10)
        )

        variantTemplates.forEachIndexed { idx, (parentId, varLabel, mult) ->
            val p = base.first { it.id == parentId }
            variants += p.copy(
                id = "${parentId}_v${idx + 1}",
                variant = varLabel,
                isAltTimeline = true,
                baseCostCredits = p.baseCostCredits * mult,
                dailyUpkeepCredits = p.dailyUpkeepCredits * (0.95 + (mult - 1.0) * 0.8),
                firepower = p.firepower * (if (mult > 1.08) mult * 0.98 else 1.03),
                shielding = p.shielding * (if (mult > 1.05) 1.06 else 1.02),
                cargoCapacityTons = if (p.category == ShipCategory.FREIGHTER) p.cargoCapacityTons * 1.12 else p.cargoCapacityTons,
                descriptionDe = "${p.descriptionDe} Spezialisierte Ausführung: $varLabel."
            )
        }

        return variants.associateBy { it.id }
    }

    private fun spec(
        id: String,
        name: String,
        variant: String,
        category: ShipCategory,
        manufId: String,
        manufName: String,
        faction: FactionId,
        availYear: Int,
        altTimeline: Boolean,
        length: Double,
        cost: Double,
        upkeep: Double,
        buildDays: Int,
        crew: Int,
        hangar: Int,
        cargo: Double,
        fire: Double,
        shield: Double,
        armor: Double,
        speed: Double,
        visualKey: String,
        desc: String
    ): ShipClassSpec {
        val scale = (cost / 100_000.0).coerceAtLeast(0.4)
        return ShipClassSpec(
            id = id,
            name = name,
            variant = variant,
            category = category,
            manufacturerCompanyId = manufId,
            manufacturerName = manufName,
            factionOrigin = faction,
            availableFromYear = availYear,
            isAltTimeline = altTimeline,
            lengthMeters = length,
            baseCostCredits = cost,
            dailyUpkeepCredits = upkeep,
            buildTimeDays = buildDays,
            crewRequired = crew,
            hangarCapacity = hangar,
            cargoCapacityTons = cargo,
            firepower = fire,
            shielding = shield,
            armor = armor,
            speed = speed,
            durasteelRequired = (scale * 14.0).coerceAtLeast(2.0),
            reactorComponentsRequired = (scale * 1.2).coerceAtLeast(0.5),
            electronicsRequired = (scale * 2.5).coerceAtLeast(1.0),
            rareMetalsRequired = (scale * 1.5).coerceAtLeast(0.5),
            assetVisualKey = visualKey,
            descriptionDe = desc
        )
    }

    fun buildPlanets(): Map<String, Planet> {
        val list = listOf(
            planet("coruscant", "Coruscant", "Kernwelten", "Corusca-Sektor", 0.48, 0.48, FactionId.REPUBLIC, 1_000_000.0, 9.8, 10.0, 850_000_000.0, 0.04, 95.0, listOf(CommodityType.ELECTRONICS, CommodityType.CIVILIAN_GOODS), true, true, true, "planet_coruscant", "Galaktische Hauptwelt, Sitz des Senats, der CGX-Börse und des GAR-Oberkommandos."),
            planet("kuat", "Kuat", "Kernwelten", "Kuat-Sektor", 0.54, 0.44, FactionId.REPUBLIC, 3_600.0, 10.0, 9.6, 620_000_000.0, 0.06, 92.0, listOf(CommodityType.DURASTEEL, CommodityType.REACTOR_COMPONENTS), true, true, true, "planet_kuat", "Heimat der Kuat Drive Yards mit gewaltigem orbitalen Werftring."),
            planet("corellia", "Corellia", "Kernwelten", "Corellianischer Sektor", 0.56, 0.56, FactionId.REPUBLIC, 3_000.0, 9.2, 9.4, 540_000_000.0, 0.05, 84.0, listOf(CommodityType.DURASTEEL, CommodityType.SPARE_PARTS, CommodityType.CIVILIAN_GOODS), true, true, true, "planet_temperate", "Industrie- und Handelszentrum, Heimat der Corellian Engineering Corporation."),
            planet("alderaan", "Alderaan", "Kernwelten", "Alderaan-Sektor", 0.53, 0.40, FactionId.REPUBLIC, 2_000.0, 7.2, 9.5, 310_000_000.0, 0.04, 60.0, listOf(CommodityType.MEDICAL_SUPPLIES, CommodityType.FOOD), false, true, false, "planet_temperate", "Diplomatisches und kulturelles Zentrum der Kernwelten."),
            planet("chandrila", "Chandrila", "Kernwelten", "Bormea-Sektor", 0.51, 0.37, FactionId.REPUBLIC, 1_200.0, 6.4, 8.8, 210_000_000.0, 0.04, 52.0, listOf(CommodityType.FOOD, CommodityType.CIVILIAN_GOODS), false, false, false, "planet_temperate", "Wohlhabende Agrar- und Senatswelt im Kern."),
            planet("anaxes", "Anaxes", "Kernwelten", "Azure-Sektor", 0.45, 0.41, FactionId.REPUBLIC, 1_500.0, 8.0, 9.0, 240_000_000.0, 0.05, 90.0, listOf(CommodityType.SPARE_PARTS, CommodityType.ELECTRONICS), true, true, true, "planet_industrial", "Zentraler Flottenstützpunkt und Marineakademie der Republik."),
            planet("carida", "Carida", "Kolonien", "Carida-System", 0.56, 0.34, FactionId.REPUBLIC, 950.0, 7.8, 8.4, 180_000_000.0, 0.05, 86.0, listOf(CommodityType.DURASTEEL, CommodityType.SPARE_PARTS), false, true, true, "planet_temperate", "Militärisches Ausbildungs- und Rüstungszentrum."),
            planet("fondor", "Fondor", "Kolonien", "Tapani-Sektor", 0.41, 0.56, FactionId.REPUBLIC, 2_400.0, 9.6, 9.0, 410_000_000.0, 0.06, 85.0, listOf(CommodityType.DURASTEEL, CommodityType.REACTOR_COMPONENTS), true, true, true, "planet_industrial", "Zweitwichtigster Werftkomplex der Kern- und Koloniewelten."),
            planet("rendili", "Rendili", "Kernwelten", "Rendili-Sektor", 0.52, 0.53, FactionId.REPUBLIC, 1_900.0, 8.9, 8.7, 320_000_000.0, 0.05, 80.0, listOf(CommodityType.REACTOR_COMPONENTS, CommodityType.DURASTEEL), true, true, true, "planet_industrial", "Heimat von Rendili StarDrive und der Dreadnaught-Linie."),
            planet("hosnian_prime", "Hosnian Prime", "Kernwelten", "Hosnian-System", 0.47, 0.57, FactionId.REPUBLIC, 4_200.0, 8.2, 9.2, 360_000_000.0, 0.04, 72.0, listOf(CommodityType.ELECTRONICS, CommodityType.CIVILIAN_GOODS), false, true, false, "planet_ecumenopolis", "Hochurbanisierte Metropolwelt im Kern."),
            planet("denon", "Denon", "Inner Rim", "Iseno-Sektor", 0.58, 0.61, FactionId.REPUBLIC, 500_000.0, 8.8, 9.4, 490_000_000.0, 0.05, 74.0, listOf(CommodityType.ELECTRONICS, CommodityType.CIVILIAN_GOODS), false, true, true, "planet_ecumenopolis", "Strategischer Hyperraumknoten zwischen Hydian Way und Corellian Run."),
            planet("bilbringi", "Bilbringi", "Inner Rim", "Bilbringi-System", 0.36, 0.42, FactionId.REPUBLIC, 420.0, 8.6, 8.0, 210_000_000.0, 0.05, 78.0, listOf(CommodityType.DURASTEEL, CommodityType.RARE_METALS), true, true, true, "planet_industrial", "Asteroidenwerften und strategisches Flottendepot."),
            planet("yag_dhul", "Yag'Dhul", "Inner Rim", "Yag'Dhul-System", 0.44, 0.64, FactionId.REPUBLIC, 1_100.0, 7.6, 8.5, 290_000_000.0, 0.05, 68.0, listOf(CommodityType.ELECTRONICS, CommodityType.HYPERFUEL), false, true, false, "planet_temperate", "Heimat der Givin-Mathematiker am Knoten von Corellian Trade Spine und Rimma Route."),
            planet("thyferra", "Thyferra", "Inner Rim", "Polith-System", 0.46, 0.69, FactionId.REPUBLIC, 820.0, 7.8, 8.2, 340_000_000.0, 0.06, 66.0, listOf(CommodityType.BACTA, CommodityType.MEDICAL_SUPPLIES), false, true, true, "planet_jungle", "Galaktisches Zentrum der Bacta-Produktion."),
            planet("cato_neimoidia", "Cato Neimoidia", "Kolonien", "Quellor-Sektor", 0.59, 0.49, FactionId.TRADE_FEDERATION, 2_800.0, 8.5, 9.0, 460_000_000.0, 0.05, 76.0, listOf(CommodityType.CIVILIAN_GOODS, CommodityType.DROIDS), false, true, true, "planet_temperate", "Brückenstädte und Finanzzentrum der Handelsföderation."),
            planet("muunilinst", "Muunilinst", "Outer Rim", "Obtrexta-Sektor", 0.42, 0.18, FactionId.BANKING_CLAN, 5_000.0, 8.4, 9.5, 580_000_000.0, 0.05, 82.0, listOf(CommodityType.RARE_METALS, CommodityType.ELECTRONICS), true, true, true, "planet_ecumenopolis", "Finanzhauptstadt des InterGalactic Banking Clan."),
            planet("scipio", "Scipio", "Outer Rim", "Albarrio-Sektor", 0.46, 0.21, FactionId.BANKING_CLAN, 680.0, 6.8, 9.2, 390_000_000.0, 0.04, 78.0, listOf(CommodityType.RARE_METALS), false, true, true, "planet_ice", "Eiswelt mit den größten Tresoranlagen der Galaxis."),
            planet("mygeeto", "Mygeeto", "Outer Rim", "Albarrio-Sektor", 0.40, 0.23, FactionId.BANKING_CLAN, 1_400.0, 8.2, 7.8, 260_000_000.0, 0.05, 75.0, listOf(CommodityType.RARE_METALS, CommodityType.REACTOR_COMPONENTS), false, true, true, "planet_ice", "Kristallreiche Festungswelt des Banking Clan."),
            planet("mandalore", "Mandalore", "Outer Rim", "Mandalore-Sektor", 0.63, 0.30, FactionId.MANDALORE, 4_000.0, 8.1, 7.9, 230_000_000.0, 0.04, 84.0, listOf(CommodityType.RARE_METALS, CommodityType.DURASTEEL), true, true, true, "planet_desert", "Krieger- und Schmiedewelt, politisch neutral unter Herzogin Satine."),
            planet("taris", "Taris", "Outer Rim", "Ojoster-Sektor", 0.58, 0.27, FactionId.REPUBLIC, 6_000.0, 7.2, 7.6, 210_000_000.0, 0.06, 60.0, listOf(CommodityType.DURASTEEL, CommodityType.CIVILIAN_GOODS), false, true, false, "planet_ecumenopolis", "Wiederaufgebaute Industriemetropole an der Hydianischen Route."),
            planet("lianna", "Lianna", "Outer Rim", "Tion-Cluster", 0.72, 0.30, FactionId.REPUBLIC, 3_400.0, 8.6, 8.5, 290_000_000.0, 0.05, 72.0, listOf(CommodityType.ELECTRONICS, CommodityType.REACTOR_COMPONENTS), true, true, false, "planet_industrial", "Stammsitz von Santhe und Republic Sienar Systems."),
            planet("bonadan", "Bonadan", "Corporate Sector", "Corporate Sector", 0.77, 0.16, FactionId.CORPORATE_SECTOR, 2_200.0, 8.8, 8.4, 310_000_000.0, 0.06, 70.0, listOf(CommodityType.DURASTEEL, CommodityType.HYPERFUEL), true, true, true, "planet_industrial", "Wirtschaftszentrum der Corporate Sector Authority."),
            planet("serenno", "Serenno", "Outer Rim", "D'Astan-Sektor", 0.68, 0.22, FactionId.CIS, 1_800.0, 7.4, 8.6, 260_000_000.0, 0.04, 80.0, listOf(CommodityType.CIVILIAN_GOODS, CommodityType.RARE_METALS), false, true, true, "planet_temperate", "Heimatwelt von Graf Dooku und politischer Rückhalt der CIS."),
            planet("raxus", "Raxus Secundus", "Outer Rim", "Tion-Hegemonie", 0.78, 0.32, FactionId.CIS, 2_500.0, 7.6, 8.2, 240_000_000.0, 0.05, 82.0, listOf(CommodityType.DURASTEEL, CommodityType.DROIDS), false, true, true, "planet_temperate", "Hauptstadt und Senatssitz der Konföderation Unabhängiger Systeme."),
            planet("felucia", "Felucia", "Outer Rim", "Thanium-Sektor", 0.74, 0.36, FactionId.CIS, 850.0, 6.2, 6.5, 140_000_000.0, 0.05, 64.0, listOf(CommodityType.MEDICAL_SUPPLIES, CommodityType.FOOD), false, false, true, "planet_jungle", "Strategischer Außenposten der Commerce Guild im Outer Rim."),
            planet("saleucami", "Saleucami", "Outer Rim", "Suolriep-Sektor", 0.79, 0.46, FactionId.REPUBLIC, 1_100.0, 6.0, 6.8, 130_000_000.0, 0.04, 58.0, listOf(CommodityType.FOOD, CommodityType.HYPERFUEL), false, false, true, "planet_desert", "Wichtiger Knotenpunkt am Rand des Outer Rim."),
            planet("kessel", "Kessel", "Outer Rim", "Kessel-Sektor", 0.84, 0.48, FactionId.HUTT_CARTEL, 240.0, 7.4, 5.8, 190_000_000.0, 0.06, 54.0, listOf(CommodityType.HYPERFUEL, CommodityType.RARE_METALS), false, true, false, "planet_volcanic", "Berüchtigte Minenwelt für Coaxium und seltene Rohstoffe."),
            planet("mon_cala", "Mon Cala (Dac)", "Outer Rim", "Calamari-Sektor", 0.83, 0.36, FactionId.REPUBLIC, 27_000.0, 9.0, 8.4, 330_000_000.0, 0.05, 76.0, listOf(CommodityType.REACTOR_COMPONENTS, CommodityType.ELECTRONICS), true, true, true, "planet_ocean", "Ozeanwelt mit weltberühmten Großkampfschiff-Werften."),
            planet("kashyyyk", "Kashyyyk", "Mid Rim", "Mytaranor-Sektor", 0.67, 0.47, FactionId.REPUBLIC, 4_500.0, 6.6, 7.2, 185_000_000.0, 0.04, 70.0, listOf(CommodityType.FOOD, CommodityType.DURASTEEL), false, true, true, "planet_jungle", "Strategische Hyperraumkreuzung im Mid Rim."),
            planet("onderon", "Onderon", "Inner Rim", "Japrael-Sektor", 0.62, 0.44, FactionId.REPUBLIC, 3_200.0, 6.8, 7.4, 170_000_000.0, 0.04, 66.0, listOf(CommodityType.DURASTEEL, CommodityType.FOOD), false, false, true, "planet_jungle", "Alte Königswelt im Inner Rim mit strategischer Bedeutung."),
            planet("umbara", "Umbara", "Expansion Region", "Ghost Nebula", 0.65, 0.51, FactionId.INDEPENDENT, 2_100.0, 8.4, 8.0, 195_000_000.0, 0.06, 82.0, listOf(CommodityType.ELECTRONICS, CommodityType.RARE_METALS), false, true, true, "planet_volcanic", "Schattenwelt mit hochentwickelter Militärtechnologie."),
            planet("boz_pity", "Boz Pity", "Mid Rim", "Halla-Sektor", 0.72, 0.53, FactionId.REPUBLIC, 320.0, 5.8, 6.8, 120_000_000.0, 0.04, 62.0, listOf(CommodityType.SPARE_PARTS, CommodityType.HYPERFUEL), false, true, true, "planet_desert", "Militärischer Sammelpunkt im Mid Rim."),
            planet("nar_shaddaa", "Nar Shaddaa", "Hutt-Raum", "Y'Toub-System", 0.78, 0.58, FactionId.HUTT_CARTEL, 85_000.0, 7.8, 8.2, 410_000_000.0, 0.05, 68.0, listOf(CommodityType.CIVILIAN_GOODS, CommodityType.SPARE_PARTS), false, true, false, "planet_ecumenopolis", "Schmugglermond und Freihandelsplatz des Outer Rim Free Market."),
            planet("kamino", "Kamino", "Wild Space", "Abrion-Rand", 0.85, 0.66, FactionId.REPUBLIC, 1_000.0, 8.6, 8.8, 280_000_000.0, 0.08, 86.0, listOf(CommodityType.MEDICAL_SUPPLIES, CommodityType.ELECTRONICS), false, true, true, "planet_kamino", "Ozeanwelt der Kloner – Geburtsstätte der Grand Army of the Republic."),
            planet("rothana", "Rothana", "Wild Space", "Quiberon-Sektor", 0.86, 0.71, FactionId.REPUBLIC, 480.0, 9.4, 8.4, 290_000_000.0, 0.08, 88.0, listOf(CommodityType.DURASTEEL, CommodityType.REACTOR_COMPONENTS), true, true, true, "planet_ice", "Geheime Schwerindustrie-Werft für Acclamator-Schiffe und AT-TE-Läufer."),
            planet("geonosis", "Geonosis", "Outer Rim", "Arkanis-Sektor", 0.75, 0.76, FactionId.CIS, 100_000.0, 9.2, 7.4, 270_000_000.0, 0.07, 84.0, listOf(CommodityType.DROIDS, CommodityType.DURASTEEL), true, true, true, "planet_geonosis", "Schauplatz der ersten Schlacht der Klonkriege und gigantische Droidenfabriken."),
            planet("tatooine", "Tatooine", "Outer Rim", "Arkanis-Sektor", 0.74, 0.73, FactionId.HUTT_CARTEL, 200.0, 4.2, 5.2, 85_000_000.0, 0.03, 35.0, listOf(CommodityType.SPARE_PARTS, CommodityType.FOOD), false, false, false, "planet_desert", "Wüstenplanet unter Hutt-Kontrolle nahe der Kern-Outer-Rim-Routen."),
            planet("christophsis", "Christophsis", "Outer Rim", "Savareen-Sektor", 0.70, 0.72, FactionId.REPUBLIC, 1_600.0, 7.4, 7.8, 175_000_000.0, 0.05, 64.0, listOf(CommodityType.RARE_METALS, CommodityType.ELECTRONICS), false, true, true, "planet_temperate", "Kristallwelt an einem wichtigen Nachschubkorridor."),
            planet("ryloth", "Ryloth", "Outer Rim", "Gaulus-Sektor", 0.72, 0.80, FactionId.REPUBLIC, 1_500.0, 6.2, 6.4, 145_000_000.0, 0.05, 58.0, listOf(CommodityType.MEDICAL_SUPPLIES, CommodityType.RARE_METALS), false, false, true, "planet_desert", "Heimat der Twi'lek und strategischer Ryll-Lieferant."),
            planet("naboo", "Naboo", "Mid Rim", "Chommell-Sektor", 0.62, 0.75, FactionId.REPUBLIC, 4_500.0, 7.6, 8.6, 260_000_000.0, 0.04, 64.0, listOf(CommodityType.HYPERFUEL, CommodityType.FOOD, CommodityType.CIVILIAN_GOODS), false, true, false, "planet_temperate", "Plasmareiche Welt des Chommell-Sektors."),
            planet("malastare", "Malastare", "Mid Rim", "Dustig-Sektor", 0.56, 0.72, FactionId.REPUBLIC, 2_000.0, 8.0, 7.8, 240_000_000.0, 0.05, 68.0, listOf(CommodityType.HYPERFUEL, CommodityType.TIBANNA_GAS), false, true, true, "planet_industrial", "Zentraler Treibstofflieferant der republikanischen Streitkräfte."),
            planet("sullust", "Sullust", "Outer Rim", "Sullust-Sektor", 0.52, 0.78, FactionId.REPUBLIC, 18_500.0, 8.8, 8.4, 310_000_000.0, 0.05, 76.0, listOf(CommodityType.DURASTEEL, CommodityType.ELECTRONICS, CommodityType.HYPERFUEL), true, true, true, "planet_volcanic", "Vulkanische Industriewelt und Stammsitz der SoroSuub Corporation."),
            planet("eriadu", "Eriadu", "Outer Rim", "Seswenna-Sektor", 0.51, 0.83, FactionId.REPUBLIC, 22_000.0, 8.6, 8.5, 340_000_000.0, 0.05, 78.0, listOf(CommodityType.DURASTEEL, CommodityType.SPARE_PARTS), true, true, true, "planet_industrial", "Industrielles Machtzentrum im südlichen Outer Rim."),
            planet("bespin", "Bespin", "Outer Rim", "Anoat-Sektor", 0.42, 0.81, FactionId.INDEPENDENT, 60.0, 7.8, 7.5, 220_000_000.0, 0.05, 48.0, listOf(CommodityType.TIBANNA_GAS, CommodityType.HYPERFUEL), false, true, false, "planet_gas", "Gasriese mit der Wolkenstadt – Hauptquelle für hochwertiges Tibanna-Gas."),
            planet("mustafar", "Mustafar", "Outer Rim", "Atravis-Sektor", 0.46, 0.87, FactionId.CIS, 20.0, 7.6, 6.2, 135_000_000.0, 0.05, 62.0, listOf(CommodityType.RARE_METALS, CommodityType.DURASTEEL), false, false, true, "planet_volcanic", "Vulkanwelt mit hochprofitablen Erzextraktionsanlagen der CIS."),
            planet("utapau", "Utapau", "Outer Rim", "Tarabba-Sektor", 0.58, 0.88, FactionId.INDEPENDENT, 950.0, 6.8, 7.2, 160_000_000.0, 0.04, 58.0, listOf(CommodityType.HYPERFUEL, CommodityType.SPARE_PARTS), false, true, false, "planet_desert", "Neutrale Tiefenhafenwelt am südlichen Rand des Outer Rim."),
            planet("pantora", "Pantora", "Outer Rim", "Sujimis-Sektor", 0.65, 0.84, FactionId.REPUBLIC, 1_800.0, 7.2, 7.8, 175_000_000.0, 0.05, 62.0, listOf(CommodityType.CIVILIAN_GOODS, CommodityType.FOOD), false, true, false, "planet_ice", "Wohlhabender Mond mit loyaler Senatsvertretung.")
        )
        return list.associateBy { it.id }
    }

    private fun planet(
        id: String, name: String, region: String, sector: String,
        x: Double, y: Double, faction: FactionId, pop: Double,
        ind: Double, infra: Double, trade: Double, growth: Double, def: Double,
        resources: List<CommodityType>, shipyard: Boolean, station: Boolean, base: Boolean,
        visual: String, desc: String
    ): Planet {
        val multipliers = CommodityType.entries.associateWith { c ->
            when {
                c in resources -> 0.84
                ind >= 9.0 -> 1.06
                else -> 1.0
            }
        }
        return Planet(
            id = id, name = name, regionDe = region, sectorName = sector,
            mapX = x, mapY = y, factionId = faction, populationMillions = pop,
            industryLevel = ind, infrastructureLevel = infra, tradeVolumeDaily = trade,
            economicGrowthAnnual = growth, planetaryDefense = def, primaryResources = resources,
            hasShipyard = shipyard, hasSpaceStation = station, hasMilitaryBase = base,
            localPriceMultipliers = multipliers, assetVisualKey = visual, descriptionDe = desc
        )
    }

    fun buildHyperlanes(): List<Hyperlane> = listOf(
        // Perlemian Trade Route
        Hyperlane("hl_1", "Perlemian Trade Route", "coruscant", "anaxes", 2, 0.02),
        Hyperlane("hl_2", "Perlemian Trade Route", "coruscant", "alderaan", 2, 0.02),
        Hyperlane("hl_3", "Perlemian Trade Route", "alderaan", "chandrila", 2, 0.02),
        Hyperlane("hl_4", "Perlemian Trade Route", "chandrila", "carida", 3, 0.03),
        Hyperlane("hl_5", "Perlemian Trade Route", "carida", "taris", 4, 0.06),
        Hyperlane("hl_6", "Perlemian Trade Route", "taris", "mandalore", 3, 0.08),
        Hyperlane("hl_7", "Perlemian Trade Route", "mandalore", "serenno", 4, 0.14),
        Hyperlane("hl_8", "Perlemian Trade Route", "serenno", "lianna", 3, 0.12),
        Hyperlane("hl_9", "Perlemian Trade Route", "lianna", "bonadan", 4, 0.09),
        Hyperlane("hl_10", "Perlemian Trade Route", "lianna", "raxus", 3, 0.18),
        Hyperlane("hl_11", "Perlemian Trade Route", "raxus", "mon_cala", 3, 0.15),
        // Corellian Run
        Hyperlane("hl_12", "Corellian Run", "coruscant", "kuat", 2, 0.02),
        Hyperlane("hl_13", "Corellian Run", "kuat", "rendili", 2, 0.03),
        Hyperlane("hl_14", "Corellian Run", "rendili", "corellia", 2, 0.03),
        Hyperlane("hl_15", "Corellian Run", "corellia", "denon", 3, 0.04),
        Hyperlane("hl_16", "Corellian Run", "denon", "cato_neimoidia", 3, 0.09),
        Hyperlane("hl_17", "Corellian Run", "denon", "christophsis", 5, 0.14),
        Hyperlane("hl_18", "Corellian Run", "christophsis", "tatooine", 3, 0.16),
        Hyperlane("hl_19", "Corellian Run", "tatooine", "geonosis", 2, 0.22),
        Hyperlane("hl_20", "Corellian Run", "christophsis", "ryloth", 3, 0.15),
        // Hydian Way
        Hyperlane("hl_21", "Hydian Way", "muunilinst", "scipio", 2, 0.08),
        Hyperlane("hl_22", "Hydian Way", "muunilinst", "mygeeto", 2, 0.12),
        Hyperlane("hl_23", "Hydian Way", "scipio", "anaxes", 5, 0.07),
        Hyperlane("hl_24", "Hydian Way", "coruscant", "hosnian_prime", 2, 0.02),
        Hyperlane("hl_25", "Hydian Way", "hosnian_prime", "yag_dhul", 3, 0.04),
        Hyperlane("hl_26", "Hydian Way", "yag_dhul", "thyferra", 2, 0.04),
        Hyperlane("hl_27", "Hydian Way", "thyferra", "malastare", 3, 0.06),
        Hyperlane("hl_28", "Hydian Way", "malastare", "eriadu", 3, 0.07),
        Hyperlane("hl_29", "Hydian Way", "eriadu", "sullust", 2, 0.07),
        Hyperlane("hl_30", "Hydian Way", "eriadu", "mustafar", 3, 0.18),
        // Corellian Trade Spine & Rimma Route
        Hyperlane("hl_31", "Corellian Trade Spine", "corellia", "yag_dhul", 3, 0.04),
        Hyperlane("hl_32", "Rimma Trade Route", "coruscant", "fondor", 3, 0.03),
        Hyperlane("hl_33", "Rimma Trade Route", "fondor", "bilbringi", 3, 0.04),
        Hyperlane("hl_34", "Rimma Trade Route", "fondor", "yag_dhul", 3, 0.04),
        Hyperlane("hl_35", "Rimma Trade Route", "sullust", "bespin", 3, 0.09),
        Hyperlane("hl_36", "Rimma Trade Route", "eriadu", "utapau", 4, 0.12),
        Hyperlane("hl_37", "Rimma Trade Route", "utapau", "pantora", 3, 0.10),
        Hyperlane("hl_38", "Chommell Corridor", "malastare", "naboo", 3, 0.06),
        Hyperlane("hl_39", "Chommell Corridor", "naboo", "pantora", 3, 0.08),
        Hyperlane("hl_40", "Chommell Corridor", "naboo", "christophsis", 3, 0.11),
        // Mid/Outer Rim Strategic Routes
        Hyperlane("hl_41", "Mid Rim Corridor", "cato_neimoidia", "onderon", 2, 0.08),
        Hyperlane("hl_42", "Mid Rim Corridor", "onderon", "kashyyyk", 2, 0.08),
        Hyperlane("hl_43", "Mid Rim Corridor", "kashyyyk", "umbara", 2, 0.12),
        Hyperlane("hl_44", "Mid Rim Corridor", "kashyyyk", "boz_pity", 3, 0.10),
        Hyperlane("hl_45", "Mid Rim Corridor", "boz_pity", "saleucami", 3, 0.14),
        Hyperlane("hl_46", "Outer Rim Corridor", "saleucami", "felucia", 3, 0.16),
        Hyperlane("hl_47", "Outer Rim Corridor", "saleucami", "kessel", 3, 0.19),
        Hyperlane("hl_48", "Hutt Space Run", "boz_pity", "nar_shaddaa", 3, 0.14),
        Hyperlane("hl_49", "Hutt Space Run", "nar_shaddaa", "kessel", 3, 0.18),
        Hyperlane("hl_50", "Kaminoan Spur", "nar_shaddaa", "kamino", 4, 0.10),
        Hyperlane("hl_51", "Rothana Secret Route", "kamino", "rothana", 2, 0.05),
        Hyperlane("hl_52", "Rothana Secret Route", "rothana", "geonosis", 4, 0.18)
    )

    fun buildInitialShipyards(): Map<String, Shipyard> = listOf(
        Shipyard("sy_gar_anaxes", "GAR Flottenwerft Anaxes", "anaxes", "gar", true, slipways = 2, maxShipLengthMeters = 1200.0, buildSpeedMultiplier = 1.0, qualityRating = 0.90, energyCapacity = 1200.0, personnelCount = 18_000, marketValue = 18_000_000.0, dailyOperatingCost = 22_000.0),
        Shipyard("sy_kdy_kuat", "Kuat Drive Yards Orbitalring", "kuat", "kdy", false, slipways = 12, maxShipLengthMeters = 10000.0, buildSpeedMultiplier = 1.25, qualityRating = 0.97, energyCapacity = 9000.0, personnelCount = 240_000, marketValue = 180_000_000.0, dailyOperatingCost = 180_000.0),
        Shipyard("sy_rothana", "Rothana Heavy Engineering Docks", "rothana", "rothana", false, slipways = 6, maxShipLengthMeters = 2000.0, buildSpeedMultiplier = 1.15, qualityRating = 0.95, energyCapacity = 4200.0, personnelCount = 75_000, marketValue = 72_000_000.0, dailyOperatingCost = 75_000.0),
        Shipyard("sy_cec_corellia", "Corellian Engineering Yards", "corellia", "cec", false, slipways = 8, maxShipLengthMeters = 1500.0, buildSpeedMultiplier = 1.12, qualityRating = 0.93, energyCapacity = 5000.0, personnelCount = 95_000, marketValue = 85_000_000.0, dailyOperatingCost = 88_000.0),
        Shipyard("sy_rendili", "Rendili StarDrive Werften", "rendili", "rendili", false, slipways = 5, maxShipLengthMeters = 2500.0, buildSpeedMultiplier = 1.08, qualityRating = 0.92, energyCapacity = 3600.0, personnelCount = 60_000, marketValue = 58_000_000.0, dailyOperatingCost = 62_000.0),
        Shipyard("sy_fondor", "Fondor Orbitalwerften", "fondor", "fondor_shipyards", false, slipways = 8, maxShipLengthMeters = 5000.0, buildSpeedMultiplier = 1.14, qualityRating = 0.94, energyCapacity = 6200.0, personnelCount = 120_000, marketValue = 110_000_000.0, dailyOperatingCost = 105_000.0),
        Shipyard("sy_mon_cala", "Mon Calamari Werftkomplex", "mon_cala", "mon_cala_shipyards", false, slipways = 5, maxShipLengthMeters = 2500.0, buildSpeedMultiplier = 1.05, qualityRating = 0.98, energyCapacity = 3800.0, personnelCount = 64_000, marketValue = 68_000_000.0, dailyOperatingCost = 68_000.0),
        Shipyard("sy_bilbringi", "Bilbringi Asteroidenwerft", "bilbringi", "bilbringi_yards", false, slipways = 4, maxShipLengthMeters = 1600.0, buildSpeedMultiplier = 1.04, qualityRating = 0.91, energyCapacity = 2400.0, personnelCount = 38_000, marketValue = 42_000_000.0, dailyOperatingCost = 45_000.0),
        Shipyard("sy_free_dac", "Free Dac Werften", "mon_cala", "free_dac", false, 5, 5500.0, marketValue = 65_000_000.0, dailyOperatingCost = 62_000.0),
        Shipyard("sy_hoersch", "Hoersch-Kessel Werft Raxus", "raxus", "hoersch_kessel", false, 4, 2000.0, marketValue = 48_000_000.0, dailyOperatingCost = 51_000.0),
        Shipyard("sy_mandalmotors", "MandalMotors Werft", "mandalore", "mandalmotors", false, 3, 1000.0, marketValue = 38_000_000.0, dailyOperatingCost = 44_000.0),
        Shipyard("sy_sullust", "SoroSuub Orbitaldocks", "sullust", "sorosuub", false, slipways = 4, maxShipLengthMeters = 1200.0, buildSpeedMultiplier = 1.02, qualityRating = 0.90, energyCapacity = 2200.0, personnelCount = 34_000, marketValue = 36_000_000.0, dailyOperatingCost = 39_000.0)
    ).associateBy { it.id }
}

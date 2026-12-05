# Architektur & Übergabedokumentation – GAR: Galactic Capital Empire v1.0

## 1. Modulstruktur

Das Projekt ist sauber in zwei Gradle-Module getrennt:

1. **`:core-sim` (Pure Kotlin JVM, keine Android-Abhängigkeiten)**
   - Vollständig deterministische, testbare Simulationsengine (`DeterministicRng`).
   - Alle Modelle sind mit `kotlinx.serialization` serialisierbar für Room-Speicherung und JSON-Import/Export.
   - **Kataloge**:
     - `SeedCompanies.kt`: >100 handelbare Star-Wars-Unternehmen (GAR, KDY, Rothana, CEC, IGBC, Trade Federation, Baktoid, BlasTech, Sienar, Techno Union, Commerce Guild, Corporate Alliance, Rendili, Hoersch-Kessel, Incom, SoroSuub + 85+ weitere) über 5 Börsenplätze.
     - `SeedShipsAndPlanets.kt`: >100 Schiffsklassen & Varianten, 40+ ikonische Planeten, Hyperraumrouten, Werften.
     - `SeedWorldBuilder.kt`: 100+ individuelle KI-Investoren, 9 GAR-Geschäftsbereiche, 9 Führungsstab-Berater, 12 Rohstoffe, Anleihen, ETFs, Währungen, Immobilien, Senatsgesetze, Forschungsprojekte.
   - **Engines**:
     - `MatchingEngine.kt`: Echte Preis-Zeit-Prioritäts-Matching-Engine (Market, Limit, Stop-Loss, Take-Profit, Trailing-Stop, Teilfüllungen, Stornierungen, Spread, Slippage, OHLCV-Kerzen, technische Indikatoren, Leerverkäufe, Hebel/Margin, OTC-Blocktrades, Auto-Strategien, Dividenden, Splits, Kapitalerhöhungen, Rückkäufe).
     - `AccountingEngine.kt`: Strikte doppelte Buchführung (Soll == Haben-Invariante auf jedem `JournalEntry`, Bilanz, GuV, Cashflow, Abschreibungen, Rückstellungen, Trennung von regulärer Simulation und protokollierten Editor-Eingriffen).
     - `InvestorAiEngine.kt`: 100+ KI-Großinvestoren + Kleinanleger-Pool, die reale Orders platzieren, auf Nachrichten/Schlachten/Bilanzen reagieren, Hauptversammlungen abhalten und Übernahmen starten.
     - `FinancialMarketsEngine.kt`: Staats-/Unternehmensanleihen, Rohstoffe, Optionen, Futures, ETFs, Währungen, Private Equity, Immobilien/Stationen, Banken, Versicherungen, Kredite.
     - `FleetIndustryEngine.kt`: Individuelle Schiffsakten, Werften, Produktionsketten (Rohstoffe, Dockplätze, Bauzeit, externe Aufträge an KDY/Rothana/CEC mit Rückwirkung auf deren Börsenkurse), Schiffsmarkt & Auktionen.
     - `BattleEngine.kt`: Automatisierte und manuelle Raum-/Bodenschlachten mit Hüllenschäden, Verlusten, Reparaturkosten, Kriegsbeute, Planeteneroberung und direkten Börsen-/Vertrauensauswirkungen.
     - `TradeLogisticsEngine.kt`: 12 Handelsgüter, dynamische Regionalpreise, Handelsrouten, Frachter, Eskorten, Lagerhäuser, Lieferverträge.
     - `PoliticsNewsEngine.kt`: Republikanischer Senat, Gesetze, Abstimmungen, Sanktionen, alternative Zeitlinie, 12 Nachrichtenkategorien, 4 Geheimhaltungsstufen, KI-Glaubwürdigkeitsbewertung.
     - `CommandStaffEngine.kt`: 9 KI-Berater mit Zugriff auf echte Live-Daten, ausführbaren Empfehlungen, Vollmachten und optionaler LLM-Anbindung (`LlmEndpointConfig`).
     - `WorldEditorEngine.kt`: Vollständiger Oberkommando-Editor inkl. Sandbox-Modus und lückenlosem `EditorAuditEntry`-Protokoll.

2. **`:app` (Native Android – Kotlin + Jetpack Compose + Room + WorkManager)**
   - **Kein WebView**, 100 % offline-fähig.
   - **Design**: Bloomberg-Terminal × Republikanisches Oberkommando (Dunkles Marineblau, Schwarz, Hologrammblau, Weiß/Silber, Republikanisches Rot, Markt-Grün/-Rot).
   - **Persistenz**: Room-Datenbank (`GameDatabase.kt`) mit mehreren unabhängigen Spielständen, automatischer Speicherung, vollständigem JSON-Import/Export und optionalem Hintergrundfortschritt via `WorkManager` (`OfflineSimulationWorker.kt`).
   - **Adaptive Layouts**: Hoch- und Querformat (optimiert u. a. für Galaxy S26 Ultra).

## 2. Übergabehinweise für Codex (Version 1.1 FINAL)

### Implementierte & getestete Kernsysteme (v1.0)
- Alle Kernsysteme aus den Abschnitten 1–24 sind funktional im Code implementiert und durch JUnit-5-Tests in `:core-sim` verifiziert.
- Debug-APK wird reproduzierbar über `./gradlew :app:assembleDebug` gebaut.

### Bekannte Ausbaupunkte für v1.1 (Transparente Offenlegung)
1. **Erweiterte Bilddatenbank**: 12 hochauflösende WebP-Illustrationen (Schiffsklassen + Planeten + GAR-Emblem) sowie 20+ Vektor-Blaupausen sind integriert. Für v1.1 können weitere individuelle WebP-Illustrationen für Einzel-Raumjäger (V-19, V-Wing, Eta-2, Delta-7), Bodeneinheiten (AT-TE, LAAT/i), Droiden (B1/B2) und Porträts der 9 Führungsstab-Berater ergänzt werden.
2. **Externes LLM-Streaming**: `LlmEndpointConfig` und die Konfigurations-UI sind vorhanden; die eigentliche HTTP-Anbindung an einen optionalen lokalen/externen OpenAI-kompatiblen Endpunkt kann in v1.1 ergänzt werden (alle 9 Berater funktionieren bereits 100 % deterministisch offline).
3. **UI-Feinschliff & Instrumentation-Tests**: Alle Kern-Logiktests laufen als JVM JUnit-5-Tests. Für v1.1 empfehlen sich zusätzliche Compose UI-Tests auf einem Android-Emulator sowie Multi-Pane-Split-Views im Querformat für das Trading-Terminal.

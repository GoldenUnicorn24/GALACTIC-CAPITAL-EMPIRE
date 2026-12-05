# Übergabedokumentation v1.0 → Codex v1.1 FINAL

## 1. Implementierte Funktionen (Version 1.0)

- **Native Android-App**: Kotlin + Jetpack Compose + Material 3 + Room + WorkManager (kein WebView, 100 % offline-fähige Kernsysteme).
- **Galaktische Börse**: 106 handelbare Unternehmen (inkl. GAR, KDY, Rothana, CEC, IGBC, Trade Federation, Baktoid, BlasTech, Republic Sienar Systems, Techno Union, Commerce Guild, Corporate Alliance, Rendili StarDrive, Hoersch-Kessel Drive, Incom, SoroSuub u. v. m.) über 5 Börsenplätze, 13 Indizes, Watchlist, Suche, Filter.
- **Trading-Engine**: Reale Matching-Engine mit Preis-Zeit-Priorität, Market/Limit/Stop-Loss/Take-Profit/Trailing-Stop, Teilfüllungen, Stornierungen, Live-Orderbuch, Candlestick-Charts + SMA20/Bollinger/RSI/MACD, Leerverkäufe, Hebelhandel (1×–5×) mit Margin-Liquidation, OTC-Blocktrades, Auto-Strategien (DCA/Momentum/Mean-Reversion/Grid), Dividenden, Aktiensplits, Kapitalerhöhungen, Rückkäufe.
- **Strikte Vermögenstrennung**: Privates Bargeld/Depot/Gesamtvermögen vollständig getrennt von GAR-Liquidität, GAR-Anlagevermögen, Marktkapitalisierung und Tochtergesellschaften.
- **Weitere Finanzmärkte**: Staats-/Unternehmensanleihen, 12 Rohstoffe, Optionen (Call/Put), Futures, 5 ETFs, 5 Währungen (FX), Private Equity, Immobilien/Raumstationen, eigene Banken & Versicherungen, Kredite, Flotten-Kaskoversicherungen.
- **KI-Investoren & Governance**: 105 individuelle Großinvestoren + Kleinanleger-Pool, reale Orderplatzierung, Hauptversammlungen mit Abstimmungen.
- **GAR-Konzern & Buchhaltung**: 9 Geschäftsbereiche, Tochtergründungen mit Börsengang, konsistente doppelte Buchführung (Bilanz, GuV, Cashflow, Abschreibungen, Steuern, Buchungsjournal).
- **Flotte, Werften & Schlachten**: 107 Schiffsklassen & Varianten (inkl. Venator, Acclamator I/II, Arquitens, Consular, Victory ab 19 VSY, Providence, Munificent, Recusant, Lucrehulk, Gozanti, ARC-170, Y-Wing, V-19, V-Wing, Z-95, Delta-7, Eta-2, Frachter), individuelle Schiffsakten, Eigen- und Fremdwerften (mit realem Umsatz-/Kurseffekt bei Auftragsvergabe), Schiffsmarkt, Schlachteneditor (Auto- & manuelle Auswertung) + Taktisches Radar.
- **Galaxiskarte & Handel**: Interaktive Zoom/Pan-Galaxiskarte mit 47 Planeten & 52 Hyperraumrouten, Handelsrouten mit Eskortschutz, Lagerhäuser, Zölle.
- **Politik, Nachrichten & KI-Führungsstab**: Galaktischer Senat mit 5 Fraktionen & Gesetzesabstimmungen, Forschungsprojekte, eigener Berichtseditor (12 Kategorien, 4 Geheimhaltungsstufen) mit KI-Bewertung, 9 Führungsstab-Berater mit Live-Daten & validierter Vollmacht.
- **Welteditor & Spielstände**: Sandbox-Modus, direkte Bearbeitung von Kursen, Liquidität, Schiffen, Krisen und Zeit mit lückenlosem Audit-Protokoll; Room Multi-Slot-Speicherung & JSON Import/Export.

## 2. Automatisierte Testergebnisse (Verifiziert)

Ausgeführt über `./gradlew :core-sim:test` (JUnit 5):
- `seed world meets all scale and 22 VSY start requirements`
- `matching engine executes partial fills and conserves cash and shares`
- `shipbuilding consumes GAR resources in-house and boosts KDY when outsourced`
- `battle impacts ship inventory insurance claims and GAR market value`
- `simulation is deterministic over 90 days and preserves accounting invariant`
- `world editor logs interventions and separates them in accounting`
- `json save export and import roundtrip is lossless`

## 3. Bekannte Einschränkungen & Offene Ausbaupunkte für Codex v1.1

Ehrliche Bestandsaufnahme für die unabhängige Prüfung und Fertigstellung zu Version 1.1:
1. **Optionaler externer LLM-HTTP-Client**: `CommandStaffEngine.buildLlmPromptForAdvisor` und `LlmEndpointConfig` sind vorbereitet; ein vollständiger asynchroner HTTP-Client + Chat-Dialog für lokale/externe Sprachmodelle (Ollama/OpenAI-kompatibel) kann in v1.1 ergänzt werden (die regelbasierte Offline-KI funktioniert bereits vollständig).
2. **Feindliche Übernahmen & Fusionen im Detail-UI**: Während AI-Investoren-Stimmrechte, Hauptversammlungen und Tochtergründungen vollständig funktionieren, kann in v1.1 ein dedizierter M&A-/Übernahme-Workflow (feindliche Übernahmeangebote, Fusionsverhandlungen für Drittunternehmen) weiter vertieft werden.
3. **Erweiterte Bilddatenbank**: 12 hochauflösende WebP-Grafiken + 17 technische Vektor-Blueprints decken alle Hauptschiffsklassen, Stationen, Kernplaneten und Fraktionen ab. Für v1.1 können weitere individuelle Planeten-, Charakter- und Bodeneinheiten-Illustrationen ergänzt werden.
4. **Android-UI-Instrumentierungstests**: Die deterministische Kernsimulation ist über JUnit 5 voll getestet; Compose-UI-Tests (`androidTest`) können auf einem Emulator/Gerät in v1.1 ergänzt werden.
5. **Konfigurierbares Dashboard & Sortieroptionen**: Weitere Spaltensortierungen in der 106-Unternehmen-Tabelle sowie frei anordnenbare Dashboard-Widgets sind sinnvolle v1.1-Komfortverbesserungen.

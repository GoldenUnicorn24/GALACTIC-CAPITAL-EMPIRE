# Galactic Capital Empire

Nativer Android-Wirtschafts-, Börsen- und Militärsimulator im Star-Wars-Klonkriege-Szenario (Start: 22 VSY, alternative Zeitlinie ohne festes Spielende).

Die native Android-App hat in V1.2 einen Karriereassistenten, getrennte Organisationskonten, regelbasierte Beschaffung sowie eigene Corporations mit Produktentwicklung und Börsengang. Der [V1.2-Abnahmebericht](docs/HANDOFF_V1_2.md) dokumentiert den geprüften Entwicklungsbuild und die offenen FINAL-Kriterien.

## Highlights Version 1.0

- **Native Android-App (Kotlin + Jetpack Compose + Room + WorkManager)**, kein WebView, 100 % offline-fähig.
- **Galaktische Börse**: >100 handelbare Star-Wars-Unternehmen (GAR, Kuat Drive Yards, Rothana, CEC, IGBC, Trade Federation, Baktoid, BlasTech, Sienar, Techno Union, Commerce Guild, Corporate Alliance, Rendili, Hoersch-Kessel, Incom, SoroSuub u. v. m.) an 5 Börsenplätzen mit Branchenindizes und Watchlists.
- **Echte Matching-Engine**: Market, Limit, Stop-Loss, Take-Profit, Trailing-Stop, Teilfüllungen, Stornierungen, Live-Orderbuch, Spread/Slippage, Candlestick-Charts, technische Indikatoren, Leerverkäufe, Hebel/Margin, OTC-Blocktrades, automatische Handelsstrategien, Dividenden, Splits, Kapitalerhöhungen und Aktienrückkäufe.
- **Strikte Vermögenstrennung**: Privates Bargeld & Depot sind strikt von GAR-Liquidität, GAR-Konzernvermögen und Tochtergesellschaften getrennt.
- **Weitere Finanzmärkte**: Staats- & Unternehmensanleihen, Rohstoffe, Optionen, Futures, ETFs, Währungen, Private Equity, Immobilien & Raumstationen, Schiffsmarkt, eigene Banken & Versicherungen.
- **Doppelte Buchführung**: Bilanz, GuV, Cashflow, Abschreibungen, Rückstellungen, vollständiges Transaktionsarchiv mit expliziter Trennung zwischen regulärer Simulation und protokollierten Editor-Eingriffen.
- **100+ KI-Investoren & Kleinanleger-Pool**: Reale Orderplatzierungen, Hauptversammlungen, Abstimmungen und Übernahmeangebote.
- **Flottenmanagement & Werften**: >100 Schiffsklassen & Varianten, individuelle Schiffsakten, realistische Produktionsketten, externe Werftaufträge (KDY, Rothana, CEC) mit direkter Kursrückwirkung.
- **Schlachten & Galaxiskarte**: Automatisierte & manuelle Raum-/Bodenschlachten mit taktischem Radar, interaktive Galaxiskarte mit 40+ Planeten, Hyperraumrouten und 12 dynamischen Handelsgütern.
- **Politik, Nachrichten, 9 KI-Führungsstab-Berater & Oberkommando-Welteditor**: Senatsgesetze, eigener Berichts-Editor mit KI-Bewertung, vollständiger Sandbox-Editor mit Audit-Protokoll, mehrere Spielstände und JSON-Import/Export.

## Reproduzierbarer Build & Tests

```bash
# Deterministische Simulations-Tests (:core-sim)
./gradlew :core-sim:test

# Debug-APK bauen
./gradlew :app:assembleDebug
```

Die gebaute APK liegt unter `app/build/outputs/apk/debug/app-debug.apk`.

## Dokumentation

- [Architektur & Codex-Übergabe v1.1](docs/ARCHITECTURE.md)
- [Grafiken, Assets & Nutzungsrechte](docs/ASSETS_CREDITS.md)

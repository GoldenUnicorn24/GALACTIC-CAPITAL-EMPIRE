# GAR – GALACTIC CAPITAL EMPIRE | V1.1 FINAL Übergabe & Abnahmebericht

- **Branch**: `codex/v1.1-final` (`main` unverändert gelassen)
- **App-Version**: `versionName = "1.1.0"`, `versionCode = 2`, `applicationId = "com.gar.galacticcapital"`

## 1. Mobile-First UI/UX Komplettumbau (Release-Blocker behoben)

Die gesamte Benutzeroberfläche wurde von Grund auf neu aufgebaut (kein bloßes Umfärben von V1.0):
- **5 permanente Haupttabs ohne horizontales Scrollen** (`NavigationBar` im Hochformat, `NavigationRail` im Querformat): **Start**, **Börse**, **Militär**, **Wirtschaft**, **Mehr**.
- **Echte Back-Stack-Navigation** (`AppNavigator` + Android `BackHandler`) mit klaren Detail- und Unterseiten statt überladener Einzelansichten.
- **Kompakte globale Kopfzeile**: Seitentitel (mit Zurück-Button auf Unterseiten) links + eine einzige **Datum-/Zeitsteuerungs-Pille** (`48dp` Touchziel) rechts, die ein aufgeräumtes `TimeControlBottomSheet` (Pause, 1×–100×, +1/+7/+30 Tage, Sofort speichern) öffnet.
- **Trade-Republic-inspiriertes Designsystem**: Ruhige Marineblau-/Obsidian-Flächen, moderne Sans-Serif-Typografie (`14–16sp` Primärtext, `20–24sp` Seitentitel, `32sp` Hero-Kurs), Monospace gezielt nur für Finanzzahlen, mindestens `48dp` Touchziele, Status nicht allein über Farbe (`TrendPill` mit ▲/▼).
- **Start**: GAR-Aktie als Hero mit interaktivem Chart (`1W`/`1M`/`3M`/`ALLE`), strikt getrennten Kennzahlen (*GAR-Kasse*, *Privatvermögen*, *Aktive Flotte*), 3 klaren Schnellaktionen, Top-3-Meldungen und überspringbarem Onboarding.
- **Börse**: Suchbare Marktübersicht mit angehefteter GAR-Aktie, Filter-/Sortier-Bottom-Sheet, separater **Aktiendetail-Seite** (Übersicht, Orderbuch, Firma, News + feste *Kaufen*/*Verkaufen*-Buttons), sauberem **Orderticket** mit aufklappbaren Profi-Optionen (Limit, Stop, Trailing, Short, Hebel, OTC, Sparplan) und dediziertem **Depot & Orders**-Screen.
- **Militär**: Bildliste aktiver Schiffe, eigene **Schiffsakte** mit Bestätigungsdialog vor Verschrottung, geführter **3-Schritt-Schiffbau-Assistent** (suchbare Schiffsklassen mit Bildern → Werftwahl → Name & Bestätigung), Werften, Schlachten mit taktischem Radar und Schiffskatalog/Auktionsmarkt.
- **Wirtschaft & Mehr**: Klare Banking-Hub-Struktur; Welteditor/Sandbox sauber von alltäglichen Spielaktionen getrennt.

## 2. Core-Engine & Architektur-Überarbeitung (`:core-sim` & `:app`)

- **Organische Kursbildung ohne feste Multiplikatoren**: Alle direkten `currentPrice`-Sprünge in `FleetIndustryEngine`, `BattleEngine`, `MatchingEngine.executeGarShareBuyback` und `WorldEditorEngine.triggerEconomicCrisis` wurden entfernt. Nachrichten, Schlachten, Werftaufträge und Rückkäufe lösen nun reale KI-Investoren- und Kleinanleger-Orders über `InvestorAiEngine.reactToCompanyEvent` → `MatchingEngine` aus.
- **Order-Reservierung**: `MatchingEngine.reservedCashFor` und `reservedSharesFor` verhindern Doppelausgaben von Bargeld und unbesicherte Doppelverkäufe über offene Limit-/Stop-Orders.
- **WIP-Schiffbaubuchhaltung & Totalverlust-Abschreibung**: Werftanzahlungen werden als Vermögensumschichtung auf Konto `1550 (Unfertige Anlagen)` verbucht und bei Stapellauf auf `1500 (Flotte & Anlagevermögen)` umgebucht; Stornierungen erstatten 70 % sauber über doppelte Buchführung; im Gefecht zerstörte Spielerschiffe werden buchhalterisch abgeschrieben.
- **M&A-Übernahmeangebote**: `InvestorAiEngine.launchTakeoverOffer` ermöglicht die Übernahme börsennotierter Unternehmen (51 % Kontrolle, doppelte Buchführung, Tochtergesellschafts-Registrierung).
- **Optionaler asynchroner LLM-Client**: `LlmAdvisorClient.kt` (OpenAI-kompatibel/Ollama, konfigurierbar unter *Mehr → Einstellungen*, Timeout, sichere Fehlerbehandlung, keine Übertragung ohne explizite Aktivierung, vollständiger Offline-Fallback).
- **Atomare Serialisierung & V1.0→V1.1-Migration**: `GameViewModel` serialisiert alle Zustandsänderungen über einen `Mutex`; `SimulationEngine.migrateIfNeeded` migriert bestehende V1.0-Spielstände nahtlos auf Schema v2 (inkl. Konto `1550`).
- **CI-Workflow**: `.github/workflows/android-ci.yml` führt automatisierte Tests und den APK-Build reproduzierbar aus.

## 3. Verifizierte Tests & Build-Artefakt

Ausgeführter Befehl:
```bash
./gradlew --no-daemon -Dorg.gradle.jvmargs=-Xmx2560m :core-sim:test :app:testDebugUnitTest :app:assembleDebug --console=plain
```

- **`:core-sim:test` (JUnit 5 – 7/7 bestanden)**:
  - Seed-Bestandsprüfung (106 Unternehmen, 107 Schiffsklassen/Varianten, 105 KI-Investoren, 47 Planeten, 52 Hyperraumrouten, 22 VSY Startbedingungen, 0 Venatoren)
  - Matching-Engine: Teilfüllungen, Geld-/Aktienkonservierung & Order-Reservierung
  - Schiffbau: WIP-Buchhaltung (`1550`), Rohstoffverbrauch, organischer KDY-Handel über Matching, Stornierung
  - Schlachten: Totalverlust-Abschreibung, Versicherung, organischer GAR-Handel über Matching
  - End-to-End-Kampagnentest (22 VSY → privater Handel → Kapitaleinlage → Rohstoff → Venator-Bau & Fertigstellung → Handelsroute → Schlacht → Bericht → KI-Trades → Bilanzprüfung → JSON Save/Reload)
  - 365-Tage-Langzeit-Stresstest (deterministische Wiederholung, 0 `NaN`/`Inf`, keine negativen unzulässigen Bestände, ausgeglichene Bilanz)
  - Welteditor-Audit & M&A-Übernahme
- **`:app:testDebugUnitTest` (2/2 bestanden)**:
  - `AssetMappingTest`: Alle 107 Schiffsklassen und 47 Planeten lösen auf gültige lokale Drawable-Ressourcen auf.
- **APK-Build (`:app:assembleDebug`)**: **BUILD SUCCESSFUL**
  - Pfad: `app/build/outputs/apk/debug/app-debug.apk`
  - Größe: `59 MB`
  - SHA-256: `961f034ccf13aba33c989afaea103aa2bcb03de02fcc2c111d729cc255c5d75e`

## 4. Transparente Hinweise zu umgebungsbedingten Grenzen

- **Kein physisches Gerät / Android-Emulator in dieser Headless-Linux-VM**: Instrumentierte Compose-UI-Tests (`connectedAndroidTest`) und Live-Screenshots auf einem echten Smartphone (360dp/412dp/Galaxy S26 Ultra) konnten in der VM nicht ausgeführt werden und sollten direkt nach Installation der `app-debug.apk` am Gerät verifiziert werden.
- **Release-Signierung**: Mangels hinterlegtem Release-Keystore wurde die installierbare, debug-signierte `app-debug.apk` erzeugt.
- **Schiffsbilder**: Alle 12 hochauflösenden WebP-Grafiken (`art_ship_*`, `art_fighter_arc170`, `art_planet_*`, `art_logo_gar`) und 17 eigene technische Vektor-Blueprints sind lokal im APK eingebunden und per `AssetMappingTest` verifiziert.

# Galactic Capital Empire 1.2.0 – Entwicklungsstand und Abnahme

**Status** · Installierbarer, debug-signierter Entwicklungsbuild. Der vollständige FINAL-Umfang des Master-Auftrags ist offen.

**Quellstand** · `2950ad4c36492201eecf1104cbb37f9168905223` auf `codex/v1.2-final`. Die Gemini-Implementierung stammt aus `7066f65b741ee77cdb753b124e013ffa0508bc1a`. Die Baseline enthält zusätzlich die beiden Auftrags-Commits bis `2de5718d535316ab3bd3b9dda6d9a1b2c1ec7f68`. Die Commits liegen lokal. `main` und `codex/v1.1-final` blieben unverändert.

## Umsetzung und belegte Verhalten

| Bereich | Gelieferter Stand | Abnahme |
|---|---|---|
| Kampagne | Hauptmenü und sechsstufiger, pausierter Einstieg. Einfache Profile mit Galerieauswahl, Fraktion, Laufbahn, Machtbegabung, Startjahr und einer aus der Auswahl erzeugten Einleitung. Bis zu zwölf Kontakte, einwilligungs- und altersgeprüfte Partnerschaften, Gesprächsverlauf. | Engine prüft Alters- und Fraktionsregeln, Kampagnenstart ohne Kontakte und Gesellschaft sowie Startjahr und Save-Roundtrip. |
| Corporation | Finanzierte Einlagen, tatsächliche Anteile und separate Kasse. Mehrere Gesellschaften, Rollen, drei Leitungsformen und Budgetfreigaben für Industrieausgaben. Finanzierter Börsengang, handelbare Aktien und Dividenden an die berechtigten Halter. | Republik-Kampagne mit drei Kontakten, Co-CEO, Militärleitung und Forschungsleitung durchläuft Gründung, Serienfertigung, Verkauf an GAR, Zuweisung, Börsengang, Handel, Ausschüttung und erneutes Laden auf Engine-Ebene. |
| Produkte | Abstrakte Konfiguration mit Modulbudget und schematischer Vorschau. Forschung, Prototyp, Erprobung, Fabrik, Serienfertigung und bestandswirksamer Verkauf. Gelieferte Bodenmodelle beeinflussen die Kampfberechnung nach Zuweisung. Geeignete Raummodelle können als individuelle Schiffe in Dienst gestellt werden. | Test deckt Kosten, zeitliche Sperren, Lager, Verkauf, Zuweisung, Gegenbuchungen und Bilanz ab. |
| Beschaffung | Dieselbe Zugriffsregel in Engine und UI. Prüfung von Klasse, Jahr, Fraktion, Hersteller, Werft, Lizenz und Auktion. Baukonto, Besitz und Zielflotte werden getrennt geführt. | GAR ohne Lizenz bekommt keine Providence, CIS keinen Venator. Falsche Werft wird abgelehnt. Reparatur und Bauzugriff bleiben getrennt. CIS baut und erhält ein eigenes Schiff, während der GAR-Bestand unabhängig bleibt. |
| Militär | Eigene Flotten erstellen und Schiffe am selben Standort zuweisen. Hyperraumreise mit Ankunftstag und Treibstoffbedarf, Standortprüfung beim Gefecht, manuelle Ergebnisse in Sandbox, vollständiges Schlachtenarchiv. | CIS kann erst nach Ankunft angreifen. Die Engine lehnt einen erneuten Angriff derselben Flotte am selben Tag ab. |
| Börse | Begrenztes Cash und Aktieninventar für Market Maker und Kleinanleger, getrennte Gebühren. Finanzierung und Wertpapierleihe bei neuen privaten Margin- und Short-Geschäften. Übernahmen und Rückkäufe buchen bei Verkäufern, Kapitalerhöhungen bei Zeichnern. Split passt die Kernbestände, Orders, Margin und Shorts an. | Tests prüfen Gegenpartei, Geld- und Stückmengen, Zeichnung, Rückkauf, Split, Ausschüttung und vollständige Margin-/Short-Roundtrips. |
| Handel | Entfernungs- und kapazitätsabhängige Routen, Charter, finanzierter Einkauf, regionale Marktbestände und Nachfrage, Reisekosten, Tarif, Ladung und Verlustbuchung. | Tests prüfen Lagerabbuchung, Abnahme durch einen zahlenden Zielmarkt, Frachtverlust und Handel in einer unabhängigen Kampagne mit mehreren Gesellschaften. |
| Nachrichten und Historie | Berichte mit auswählbarem betroffenem Unternehmen und Sichtbarkeit, ohne automatische Marktorder durch Stichworte. Vollständige Chronik und Schlachtenliste ab dem verfügbaren Save-Bestand. Historische Chartansicht ohne die UI-Kappung auf 50 Kerzen. | Regression prüft das Ausbleiben eines Trades durch unbestätigten Freitext. |
| Persistenz und Schlüssel | Schema 3, redigierte Sicherung beim Laden alter Saves, Kennzeichnung fremder Legacy-Schiffe, gespeicherter Kalenderursprung und isolierter RNG beim Tageswechsel. Slot und Snapshot werden gemeinsam unter dem ViewModel-Mutex gespeichert. Alte WorkManager-Jobs schreiben keine Saves mehr. Optionale Nachholung beim App-Start. Spielstanddateien über Android-Dateiauswahl, LLM-API-Key separat für Slot und Endpunkt im Android Keystore. | Regression zu Legacy-JSON, API-Key-freiem Export, Kalender und RNG. Android-spezifische Speicher- und Keystore-Integration über Build und Lint geprüft. |
| Bildzuordnung | Existierende lokale Klassenbilder, korrekt zugeordnete Planetenbilder, sichtbarer Leerzustand bei fehlender Abbildung. Zwei zusätzliche Klassenbilder für V-19 und LAAT/i. | Tests vergleichen konkrete Drawable-IDs. Kontaktbogen und Modellquellen für die zwei Ergänzungen geprüft. |

Die freigegebenen Repositories `LEGACY-OF-THE-GALAXY`, `Jedi-Carrer` und `Troopmanager` wurden lesend geprüft. Übernommen wurden zwei Renderings aus `Jedi-Carrer`. [Herkunft und Lizenz](ASSETS_CREDITS.md)

## Reproduzierbare Prüfung

OpenJDK 17, Android SDK 35, Build Tools 34.0.0, Gradle Wrapper 8.10.2. In der Cloud lief Java für den Download über den vorgesehenen HTTPS-Proxy mit dem System-Truststore. Der erstmalige Baseline-Aufruf scheiterte am direkten Download. Nach Einrichtung von SDK, JDK und Netzwerkzugriff lief derselbe Baseline-Umfang vollständig durch.

```bash
./gradlew :core-sim:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug --console=plain
```

| Lauf | Exitcode | Ergebnis |
|---|---:|---|
| Baseline `2de5718` | 0 | 7 Engine-Tests, 2 App-Tests, Android-Lint und Debug-APK. |
| Lieferstand `2950ad4` | 0 | 17 grüne Engine-Tests aus dem unveränderten Kernstand `64911c2`, 2 frisch ausgeführte App-Tests, Android-Lint mit 0 Fehlern und 38 Warnungen, neu gebaute Debug-APK. |
| `apksigner verify --verbose`, `zipalign -c 4`, `aapt dump badging` | 0 | APK-Signatur v2, ZIP-Ausrichtung und Paketmetadaten geprüft. |

Der 365-Tage-Test wiederholt dieselbe Simulation mit gleichem Seed und vergleicht Kalender, GAR-Kasse und Kursstand. Der erste Lauf maß 2.927 ms. Der zusätzliche 7.200-Tage-Test prüft jährlich das ausgegebene Aktienvolumen je Unternehmen gegen die gehaltenen Bestände, die Marktteilnehmerkassen und die GAR-Bilanz. Zwei Läufe mit jeweils 153 Unternehmen und gleichem Seed endeten mit dem identischen SHA-256 des exportierten Spielstands (`e41ee537f09e770e31943f3d9ae609f9d5b5c49ff2b93507aaf1e71331e4e2a5`). Exitcode 0, 16.726 und 11.643 ms Simulationszeit, 316.872 KiB maximaler Prozessspeicher bei 512 MiB Java-Heap-Limit. `GceLongRun.java` und der Konsolenauszug liegen im Chatdownload. Die Prüfroutine läuft mit Java 17, `core-sim.jar`, Kotlin-Stdlib 2.0.21 und den beiden Kotlin-Serialization-JVM-Bibliotheken `core` und `json` in Version 1.7.3.

## Android-Laufzeit

Ein API-35-x86_64-Image wurde mit dem Software-Emulator gestartet. Die Cloud-Maschine stellt kein KVM bereit. Nach Einrichtung der Datenpartition waren ADB, Paketdienst und Aktivitätsdienst erreichbar. Android blieb bei der Optimierung seiner Systempakete für den Erststart. Der Installationsversuch über ADB brach mit einem Android-internen Fehler in `StorageManagerService.allocateBytes` ab, weil `PackageManagerInternal` dort noch nicht initialisiert war. Die APK-Signatur und Paketmetadaten wurden separat erfolgreich geprüft. App-Start, Bedienabläufe und Geräte-Screenshots konnten in dieser Laufzeitumgebung nicht abgenommen werden.

## APK

- Dateiname `Galactic-Capital-Empire-1.2.0-debug.apk` und Gradle-Ausgabe `app/build/outputs/apk/debug/app-debug.apk`.
- Paket `com.gar.galacticcapital`, Version `1.2.0`, VersionCode `3`, Minimum Android 9, Target-SDK 35.
- Größe `63.741.842` Byte.
- SHA-256 `2c9a723164567f6389e5aabcb269075b95f1f9e5cbc493abe5bc965cb60b71fd`.
- Android-Debug-Zertifikat. Ein Release-Keystore stand nicht zur Verfügung.
- CI ist für den Branch `codex/v1.2-final` eingerichtet und lädt die APK beim GitHub-Lauf als Artefakt hoch. Der geprüfte lokale Build liegt im Chatdownload.

## Offene FINAL-Kriterien

- Vollständige Fraktions- und Mehrfachmitgliedschaftsregeln für sämtliche Finanz-, Politik- und KI-Systeme, dynamische Allianzen, Überläufer, spielbarer Erwerb von Lizenzen und Reverse Engineering. Die Beschaffungspolitik verarbeitet gespeicherte Lizenzen. Deren Erwerb ist kein eigener Spielablauf.
- Ausgebaute Karriere mit Aufträgen, Beförderungen und Kapiteln, autonom handelnde Kontakte, frei vergebbare Gehälter, Planer, ausführliche Mitgliedschaften und nachträglicher Kontakteditor.
- Vollständige Konzernführung mit frei definierter Unternehmensform, Logoeditor, Betriebsabteilungen, Mitarbeiter- und Lieferkettenmodell, Ausschreibungen, Lizenzhandel, Varianten- und Refit-Historie sowie vollständigen Fusions- und Insolvenzabläufen. Die Industrie validiert Stückzahl und Kapazität und rechnet einen konkreten Zulieferer ab. Ein vollständiges Warenlager der Komponenten fehlt.
- Marktweite Festkomma-Buchhaltung, vollständige Zins- und Ausfallkonten für Derivate, differenzierte OTC- und Orderablaufregeln, vollständige konsolidierte Bilanzen und Altbestandsreparatur für historisch überzeichnete Saves. Regionale Nachfrage wird beim Kauf reduziert. Die dynamische Wiederauffüllung aus Branchenproduktion ist offen.
- Dynamische KI-Industrie, mehrjährige Planung und autonome Fraktionen, ausführliche Politik und taktische Schlachten mit Verstärkungen, Rückzug und Bodenverlusten, verknüpfte Ereignismarker und vollständige Historienaggregation. Der Anlagebestand und das Bildarchiv erreichen die langfristigen Inhaltsziele nicht.
- Flächendeckende UI-Überarbeitung, freie Eingaben und Bestätigung in allen Altmodulen sowie vollständige Abnahme bei 360 und 412 dp, Querformat und großer Schrift. Galerieporträts bleiben momentan bei Dateiexport und Dateiimport außen vor. Instrumentierte Tests für Slotwechsel, Altsaves und Keystore sind noch offen.

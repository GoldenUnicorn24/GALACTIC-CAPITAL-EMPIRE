# Simulationsmechanismen – GAR: Galactic Capital Empire (v1.0)

## 1. Deterministische Tick-Pipeline (`SimulationEngine.stepDay`)

Jeder simulierte Tag durchläuft eine feste, deterministische Reihenfolge mit persistiertem PRNG (`DeterministicRng`):
1. Automatische Handelsstrategien (`DCA`, `Momentum`, `Mean-Reversion`, `Grid`) und bedingte Orders (`Stop-Loss`, `Take-Profit`, `Trailing-Stop`).
2. KI-Investoren (105 Einzelinvestoren + skalierbarer Kleinanleger-Pool) bewerten Fundamentaldaten, Nachrichten-Sentiment und Momentum und platzieren reale Kauf-/Verkaufsorders im Orderbuch.
3. Margin-Liquidationsprüfung, Tagesabschluss-Candles (`OHLCV`) und Neuberechnung der Branchen- und Gesamtindizes.
4. Zusatzmärkte: Rohstoffe (Angebot/Nachfrage), Anleihen (Zinsabhängigkeit & Quartalskupons), ETFs (NAV-Berechnung aus Konstituenten), Währungen (FX), Immobilienmieten, Banken-Zinsmargen, Kredittilgungen, Versicherungsprämien, Options-/Future-Verfälle.
5. Flotte & Industrie: Fortschritt aller Werft-Bauaufträge (inkl. Lieferengpässe), Flotten- & Werftunterhalt, Leasingerlöse, Verteidigungsvergütung der Republik, Auktionsmarkt.
6. Handel & Logistik: Handelsrouten, Konvoi-Überfallrisiko (durch Eskortflotten minimiert), Lagerhäuser.
7. Politik & Forschung: Senatsabstimmungen über Gesetze & Kriegskredite, Forschungsfortschritt.
8. KI-Führungsstab: Aktualisierung aller 9 Berater-Briefings (alle 5 Tage) und Ausführung delegierter Empfehlungen über validierte Engine-Befehle.
9. Quartalsabschluss (alle 90 Tage): Abschreibungen, Ertragssteuern, Bilanz-/GuV-/Cashflow-Snapshot.

## 2. Doppelte Buchführung (`AccountingEngine`)

- Jeder Buchungssatz (`JournalEntry`) erzwingt `Soll == Haben`.
- Die Bilanzgleichung `Aktiva == Verbindlichkeiten + Eigenkapital` wird automatisiert getestet.
- Direkte Welteditor-Eingriffe werden über das separate Konto `3900 (Editor-Korrekturkonto)` mit `isEditorIntervention = true` gebucht und im `editorAuditLog` protokolliert.
- Privates Konto (`PersonalAccount`) und GAR-Konzernkonto (`GarCorporateState`) sind datenmodellseitig vollständig getrennt.

## 3. Matching-Engine (`MatchingEngine`)

- Preis-Zeit-Priorität (`Limit` & `Market` Orders, Teilfüllungen, Stornierungen, Spread & Slippage).
- 0,1 % Transaktionsgebühr; vor jeder Order wird Liquidität bzw. Aktienbestand geprüft (keine unbeabsichtigte Geld- oder Aktienvermehrung).
- Technische Indikatoren: `SMA20`, `EMA12`, `RSI14`, `Bollinger Bands (20,2)`, `MACD`.

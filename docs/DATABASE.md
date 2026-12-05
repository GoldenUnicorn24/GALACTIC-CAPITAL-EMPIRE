# Datenbank- & Persistenzstruktur (v1.0)

## Room-Datenbank (`gar_galactic_capital_empire.db`)

Implementiert in `app/src/main/kotlin/com/gar/galacticcapital/data/GameDatabase.kt`.

### Tabelle `save_slots` (`SaveSlotEntity`)

| Spalte | Typ | Beschreibung |
|---|---|---|
| `slotId` | `TEXT (PK)` | Eindeutige Spielstand-ID (mehrere unabhängige Slots) |
| `slotName` | `TEXT` | Benutzerdefinierter Kampagnenname |
| `galacticDateLabel` | `TEXT` | Formatiertes Datum (z. B. `01.01. 22 VSY`) |
| `garMarketCap` | `REAL` | GAR-Marktkapitalisierung zum Speicherzeitpunkt |
| `personalNetWorth` | `REAL` | Privates Gesamtvermögen (strikt getrennt) |
| `activeShipsCount` | `INTEGER` | Anzahl einsatzbereiter GAR-Schiffe |
| `gameModeName` | `TEXT` | `Reguläre Simulation` oder `Oberkommando-Sandbox` |
| `updatedAtEpochMs` | `INTEGER` | Zeitstempel für Sortierung & Offline-Fortschritt |
| `stateJson` | `TEXT` | Vollständig serialisierter `SimulationState` (`kotlinx.serialization`) |

## Automatische Speicherung, Import & Export

- **Auto-Save**: Alle 10 simulierten Tage im Hintergrund (`Dispatchers.IO`) sowie bei `Activity.onPause()`.
- **Export / Import**: Verlustfreier JSON-Export und -Import über `SimulationEngine.exportToJson` / `importFromJson` direkt im UI-Modul *Editor & Save*.
- **Optionaler Hintergrundfortschritt**: `OfflineSimulationWorker` (`WorkManager`) rückt den neuesten Spielstand nur dann weiter, wenn `allowOfflineProgression == true` vom Spieler aktiviert wurde (gedeckelt auf max. 60 Tage pro Resume).

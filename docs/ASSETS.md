# Grafiken & Asset-Dokumentation (v1.0)

Sämtliche Grafiken sind lokal im APK-Bundle unter `app/src/main/res/` gespeichert (kein externer Bildabruf, 100 % offline).

## 1. Hochauflösende WebP-Assets (`res/drawable-nodpi/`)

| Asset-Datei | Verwendung | Status |
|---|---|---|
| `art_ship_venator.webp` | Venator-Klasse Sternenzerstörer (alle Varianten) | Lokal eingebunden |
| `art_ship_acclamator.webp` | Acclamator I & II Angriffstransporter | Lokal eingebunden |
| `art_ship_arquitens.webp` | Arquitens-Klasse Leichter Kreuzer & Kommandokreuzer | Lokal eingebunden |
| `art_ship_providence.webp` | Providence-Klasse Träger/Zerstörer & Dreadnought | Lokal eingebunden |
| `art_ship_munificent.webp` | Munificent-Klasse Sternenfregatte | Lokal eingebunden |
| `art_ship_lucrehulk.webp` | Lucrehulk-Klasse Schlachtschiff & Frachter | Lokal eingebunden |
| `art_fighter_arc170.webp` | ARC-170 Raumjäger | Lokal eingebunden |
| `art_logo_gar.webp` | Grand Army of the Republic Logo | Lokal eingebunden |
| `art_planet_coruscant.webp`, `art_planet_kuat.webp`, `art_planet_kamino.webp`, `art_planet_geonosis.webp` | Kern- und Schlüsselplaneten | Lokal eingebunden |

## 2. Maßgeschneiderte Technische Vektor-Blueprints (`res/drawable/*.xml`)

Alle folgenden Android Vector Drawables wurden als eigene, geometrisch korrekte holografische Schiffsriss- und Fraktionsgrafiken im Projekt erstellt (Eigenentwicklung, frei von Drittrechten):

- **Schiffe**: `ship_consular.xml`, `ship_victory.xml`, `ship_recusant.xml`, `ship_gozanti.xml`, `ship_arc170.xml`, `ship_ywing.xml`, `ship_jedi_fighter.xml`, `ship_starfighter.xml`, `ship_cis_fighter.xml`, `ship_gunship.xml`, `ship_freighter.xml`, `ship_cruiser.xml`, `ship_frigate.xml`
- **Stationen & Werften**: `station_orbital.xml`
- **Fraktionen & App-Icon**: `emblem_gar.xml`, `emblem_cis.xml`, `ic_launcher_foreground.xml`, `ic_launcher_background.xml`

## 3. Zuordnung & Lizenzhinweis

Die Zuordnung erfolgt zentral und typsicher in `TerminalComponents.kt` (`resolveVisualDrawable`). Alle Vektordateien sind projektspezifische Eigenanfertigungen; für neu gegründete Unternehmen generiert `CompanyLogoBadge` konfigurierbare Konzernembleme aus Ticker und Primärfarbe.

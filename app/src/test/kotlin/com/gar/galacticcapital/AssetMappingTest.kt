package com.gar.galacticcapital

import com.gar.galacticcapital.sim.data.SeedShipsAndPlanets
import com.gar.galacticcapital.ui.components.resolveVisualDrawable
import org.junit.Assert.assertEquals
import org.junit.Test

class AssetMappingTest {
    @Test
    fun keyShipClassesResolveToTheirArtwork() {
        val ships = SeedShipsAndPlanets.buildShipClasses()
        val expected = mapOf(
            "venator_mk1" to R.drawable.art_ship_venator,
            "acclamator_1" to R.drawable.art_ship_acclamator,
            "arquitens_light" to R.drawable.art_ship_arquitens,
            "providence_carrier" to R.drawable.art_ship_providence,
            "munificent_frigate" to R.drawable.art_ship_munificent,
            "v19_torrent" to R.drawable.art_fighter_v19,
            "laat_i" to R.drawable.art_ship_laat_i,
            "recusant_light" to R.drawable.ship_recusant,
            "lucrehulk_battleship" to R.drawable.art_ship_lucrehulk
        )
        expected.forEach { (id, resource) ->
            assertEquals(id, resource, resolveVisualDrawable(ships.getValue(id).assetVisualKey))
        }
    }

    @Test
    fun planetArtworkIsNotReusedForUnrelatedPlanets() {
        val planets = SeedShipsAndPlanets.buildPlanets()
        val expected = mapOf(
            "coruscant" to R.drawable.art_planet_coruscant,
            "kuat" to R.drawable.art_planet_kuat,
            "kamino" to R.drawable.art_planet_kamino,
            "geonosis" to R.drawable.art_planet_geonosis
        )
        expected.forEach { (id, resource) ->
            assertEquals(id, resource, resolveVisualDrawable(planets.getValue(id).assetVisualKey))
        }
        assertEquals(0, resolveVisualDrawable(planets.getValue("corellia").assetVisualKey))
        assertEquals(0, resolveVisualDrawable("not_a_known_key"))
    }
}

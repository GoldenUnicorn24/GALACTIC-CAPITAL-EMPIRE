package com.gar.galacticcapital

import com.gar.galacticcapital.sim.data.SeedShipsAndPlanets
import com.gar.galacticcapital.ui.components.resolveVisualDrawable
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetMappingTest {

    @Test
    fun allShipClassesResolveToValidDrawableResourceIds() {
        val classes = SeedShipsAndPlanets.buildShipClasses()
        assertTrue("Mindestens 100 Schiffsklassen erwartet", classes.size >= 100)
        classes.values.forEach { spec ->
            val resId = resolveVisualDrawable(spec.assetVisualKey)
            assertTrue("Ungültige Drawable-ID für ${spec.id} (${spec.assetVisualKey})", resId != 0)
        }
    }

    @Test
    fun allPlanetsResolveToValidDrawableResourceIds() {
        val planets = SeedShipsAndPlanets.buildPlanets()
        assertTrue("Mindestens 40 Planeten erwartet", planets.size >= 40)
        planets.values.forEach { planet ->
            val resId = resolveVisualDrawable(planet.assetVisualKey)
            assertTrue("Ungültige Drawable-ID für Planet ${planet.id} (${planet.assetVisualKey})", resId != 0)
        }
    }
}

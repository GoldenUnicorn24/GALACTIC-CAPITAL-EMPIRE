package com.gar.galacticcapital.sim.model

import kotlinx.serialization.Serializable

@Serializable
enum class ProductChassis(val labelDe: String, val budget: Int, val baseCost: Long, val buildDays: Int, val shipCategory: ShipCategory?) {
    WALKER("Walker", 14, 14_000, 6, null),
    REPULSOR("Repulsorfahrzeug", 13, 11_000, 5, null),
    DROID("Droide", 9, 2_500, 3, null),
    FIGHTER("Jäger", 15, 20_000, 7, ShipCategory.STARFIGHTER),
    FREIGHTER("Frachter", 18, 30_000, 9, ShipCategory.FREIGHTER),
    WARSHIP("Kriegsschiff", 22, 240_000, 19, ShipCategory.FRIGATE),
    CIVILIAN("Zivilschiff", 17, 26_000, 8, ShipCategory.CIVILIAN),
    STATION("Station", 25, 350_000, 25, null),
    EQUIPMENT("Ausrüstung", 8, 1_200, 2, null)
}

@Serializable
data class ProductDesign(
    val name: String,
    val chassis: ProductChassis,
    val role: String,
    val mobility: Int = 2,
    val armor: Int = 2,
    val shield: Int = 1,
    val firepower: Int = 1,
    val cargo: Int = 2,
    val reliability: Int = 3,
    val color: Long = 0xFF529CCA,
    val description: String = ""
) {
    val points: Int get() = mobility + armor + shield + firepower + cargo + reliability
    val isMilitary: Boolean get() = chassis in setOf(ProductChassis.WALKER, ProductChassis.REPULSOR, ProductChassis.DROID,
        ProductChassis.FIGHTER, ProductChassis.WARSHIP) || firepower > 1
    val unitCost: Long get() = chassis.baseCost + points * chassis.baseCost / 12 + shield * chassis.baseCost / 8
}

@Serializable
enum class ProductPhase(val labelDe: String) {
    DESIGN("Entwurf"), RESEARCH("Forschung"), PROTOTYPE("Prototyp"), TESTING("Erprobung"), APPROVED("Zugelassen")
}

@Serializable
data class ProductBlueprint(
    val id: String,
    val companyId: String,
    val design: ProductDesign,
    val phase: ProductPhase = ProductPhase.DESIGN,
    val completesOn: Long? = null,
    val unitsInStock: Int = 0,
    val unitsSold: Int = 0
)

@Serializable
data class ProductFactory(val companyId: String, val planetId: String, val capacity: Int)

@Serializable
data class ProductionRun(val productId: String, val companyId: String, val quantity: Int, val completesOn: Long)

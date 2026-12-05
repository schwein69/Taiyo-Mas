package model

/** Contract for the photovoltaic panels. */
interface Panel {
    /** Nominal maximum output (kW). */
    val maxPowerKw: Double

    /** Panel efficiency multiplier applied to the output. */
    var efficiency: Double

    /** False when the panels are dirty, which reduces their output. */
    var isClean: Boolean

    /** Returns the power produced in the current tick (kW), scaled by weather, efficiency and dirt. */
    fun producePower(weatherEfficiencyFactor: Double): Double

    /** Advances panel wear by one tick; clean panels may become dirty. */
    fun simulateWear()
}
package model

/** Contract for the home battery (energy storage). */
interface Battery {
    /** Maximum storage capacity. */
    val capacityKw: Double

    /** Energy currently stored. */
    val currentChargeKw: Double

    /** State of charge as an integer percentage (0-100). */
    val soc: Int

    /** Removes up to [amountKw] of energy; never goes below 0. */
    fun discharge(amountKw: Double)

    /** Adds up to [amountKw] of energy; never exceeds [capacityKw]. */
    fun charge(amountKw: Double)
}
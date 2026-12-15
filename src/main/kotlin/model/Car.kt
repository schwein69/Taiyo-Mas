package model

/** Contract for the electric car. */
interface Car {
    /** Total battery capacity (kWh). */
    val batteryCapacityKwh: Double

    /** Maximum charging power the car accepts (kW). */
    val maxChargePowerKw: Double

    /** True while the car is charging. */
    val isCharging: Boolean

    /** Energy currently stored in the battery (kWh). */
    val currentChargeKwh: Double

    /** True while the car is connected to the charger. */
    val isPluggedIn: Boolean

    /** State of charge as an integer percentage (0-100). */
    val soc: Int

    /** True while a trip has been requested and not yet performed. */
    val tripRequested: Boolean

    /** Connects the car to the charger. */
    fun plugIn()

    /** Disconnects the car and stops charging. */
    fun unplug()

    /** Charges for [deltaTimeHours] at [powerKw], capped by [maxChargePowerKw] and the battery capacity. No-op if unplugged. */
    fun charge(powerKw: Double, deltaTimeHours: Double)

    /** Simulates a trip: consumes energy proportional to a random distance. No-op while plugged in. */
    fun drive()

    /** Flags that a trip is requested. */
    fun requestTrip()

    /** Clears the trip request. */
    fun clearTripRequest()
}
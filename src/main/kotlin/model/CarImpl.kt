package model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/**
 * Electric car with a simple battery and charger model. Starts unplugged with 5 kWh.
 *
 * @property batteryCapacityKwh total battery capacity (kWh).
 * @property maxChargePowerKw maximum charging power the car accepts (kW).
 */
class CarImpl(
    override val batteryCapacityKwh: Double = 50.0,
    override val maxChargePowerKw: Double = 7.4
) : Car {

    /** True while charging; set by [charge], cleared by [unplug]. */
    override var isCharging: Boolean by mutableStateOf(false)

    /** Energy in the battery (kWh), always within [0, batteryCapacityKwh]. */
    override var currentChargeKwh: Double by mutableStateOf(5.0)
        private set

    /** True while connected to the charger. */
    override var isPluggedIn: Boolean by mutableStateOf(false)

    /** True from [requestTrip] until [clearTripRequest]. */
    override var tripRequested: Boolean by mutableStateOf(false)
        private set

    /** State of charge as a truncated integer percentage. */
    override val soc: Int
        get() = ((currentChargeKwh / batteryCapacityKwh) * 100).toInt()

    override fun plugIn() {
        isPluggedIn = true
    }

    /** Disconnects the car and stops charging. */
    override fun unplug() {
        isPluggedIn = false
        isCharging = false
    }

    /** Adds `min(powerKw, maxChargePowerKw) * deltaTimeHours` kWh, capped at capacity. No-op if unplugged or powerKw <= 0. */
    override fun charge(powerKw: Double, deltaTimeHours: Double) {
        if (!isPluggedIn || powerKw <= 0.0) return
        isCharging = true

        val actualPowerKw = powerKw.coerceAtMost(maxChargePowerKw)
        val energyAdded = actualPowerKw * deltaTimeHours

        currentChargeKwh = (currentChargeKwh + energyAdded).coerceAtMost(batteryCapacityKwh)
    }

    /** Consumes a random 1 kWh to full-capacity amount, never below 0. No-op while plugged in. */
    override fun drive() {
        if (!isPluggedIn) {
            val energyUsedKwh = Random.nextDouble(1.0, batteryCapacityKwh)
            currentChargeKwh = (currentChargeKwh - energyUsedKwh).coerceAtLeast(0.0)
        }
    }

    override fun requestTrip() {
        tripRequested = true
    }

    override fun clearTripRequest() {
        tripRequested = false
    }
}
package model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/**
 * Physical model of the house and its grid connection: loads, EV charging,
 * blackouts and energy exchanged with the grid.
 *
 * Units: kW for power, kWh for energy. Net grid power is negative when importing.
 *
 * @property contractualGridPowerKw maximum power drawable from the grid.
 * @property essentialLoadKw always-on base load.
 */
class HouseGridImpl(
    override val contractualGridPowerKw: Double = 3.0,
    override val essentialLoadKw: Double = 0.5
) : HouseGrid {

    private companion object {
        const val MAX_EV_POWER_KW = 7.4
        const val MAX_VARIABLE_LOAD_KW = 3.5
    }

    /** Random occupant load for the current tick; 0 when loads are disconnected or in blackout. */
    override var variableLoadKw: Double by mutableStateOf(0.0)
        private set

    /** EV charger power for the current tick; set by [balanceEvCharging], overridable by the environment. */
    override var evChargerKw: Double by mutableStateOf(0.0)

    /** True while non-essential loads are disconnected. */
    override var areLoadsDisconnected: Boolean by mutableStateOf(false)
        private set

    /** True while the house is in blackout. */
    override var isBlackout: Boolean by mutableStateOf(false)

    /** False in island mode. */
    override var isGridConnected: Boolean by mutableStateOf(true)
        private set

    /** Total energy drawn from the grid. */
    override var totalImportedKwh: Double by mutableStateOf(0.0)
        private set

    /** Total energy fed into the grid. */
    override var totalExportedKwh: Double by mutableStateOf(0.0)
        private set

    /** Total consumption: 0 in blackout; essential + EV with loads disconnected; otherwise essential + variable + EV. */
    override val currentConsumptionKw: Double
        get() {
            if (isBlackout) return 0.0
            return if (areLoadsDisconnected) {
                essentialLoadKw + evChargerKw
            } else {
                essentialLoadKw + variableLoadKw + evChargerKw
            }
        }

    /** Draws a new variable load in [0, 3.5) kW. Call before [balanceEvCharging]. */
    override fun simulateOccupantBehavior() {
        if (!areLoadsDisconnected && !isBlackout) {
            variableLoadKw = Random.nextDouble(0.0, MAX_VARIABLE_LOAD_KW)
        } else {
            variableLoadKw = 0.0
        }
    }

    /**
     * Sets EV power to `clamp(pv + secondary - (essential + variable), 0, 7.4)`.
     * Secondary source depends on the mode: grid (BALANCED), battery then grid (ECO), 0 (SELLING).
     * EV power is 0 if the car is unplugged or the house is in blackout.
     */
    override fun balanceEvCharging(pvAvailableKw: Double, secondarySourceKw: Double, isCarPluggedIn: Boolean) {
        if (!isCarPluggedIn || isBlackout) {
            evChargerKw = 0.0
            return
        }

        val totalPowerAvailable = pvAvailableKw + secondarySourceKw
        val powerLeftForEv = totalPowerAvailable - (essentialLoadKw + variableLoadKw)

        evChargerKw = if (powerLeftForEv > 0) minOf(powerLeftForEv, MAX_EV_POWER_KW) else 0.0
    }

    /**
     * Triggers a blackout if consumption exceeds grid + PV + battery power.
     * Note: grid power is counted even in island mode.
     */
    override fun checkOverload(pvAvailableKw: Double, batteryAvailableKw: Double) {
        val maxPhysicalPower = contractualGridPowerKw + pvAvailableKw + batteryAvailableKw

        if (currentConsumptionKw > maxPhysicalPower) {
            triggerInternalBlackout()
        }
    }

    /** Records grid exchange for one tick (negative = import). No-op in island mode. */
    override fun interactWithGrid(netPowerKw: Double, deltaTimeHours: Double) {
        if (!isGridConnected) return

        val energyKwh = netPowerKw * deltaTimeHours
        if (energyKwh < 0) {
            totalImportedKwh += -energyKwh
        } else {
            totalExportedKwh += energyKwh
        }
    }

    /** Enters island mode. */
    override fun disconnectFromGrid() {
        isGridConnected = false
    }

    /** Leaves island mode. */
    override fun reconnectToGrid() {
        isGridConnected = true
    }

    /** Zeroes the variable load and keeps it at 0 until [reconnectLoads]. The EV charger is not affected. */
    override fun disconnectNonEssentialLoads() {
        areLoadsDisconnected = true
        variableLoadKw = 0.0
    }

    /** Re-enables non-essential loads; the variable load returns on the next [simulateOccupantBehavior]. */
    override fun reconnectLoads() {
        areLoadsDisconnected = false
    }

    /** Enters blackout: zeroes variable load, EV power and total consumption. */
    override fun triggerInternalBlackout() {
        isBlackout = true
        variableLoadKw = 0.0
        evChargerKw = 0.0
    }

    /** Ends the blackout; loads resume on the next tick. */
    override fun resolveInternalBlackout() {
        isBlackout = false
    }
}
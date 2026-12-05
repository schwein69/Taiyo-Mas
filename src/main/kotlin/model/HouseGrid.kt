package model

/** Contract for the house: loads, EV charging, blackouts and grid connection. */
interface HouseGrid {
    /** Maximum power drawable from the grid (kW). */
    val contractualGridPowerKw: Double

    /** Always-on base load (kW). */
    val essentialLoadKw: Double

    /** Random occupant load in the current tick (kW). */
    val variableLoadKw: Double

    /** EV charger power in the current tick (kW). */
    val evChargerKw: Double

    /** True while non-essential loads are disconnected. */
    val areLoadsDisconnected: Boolean

    /** True while the house is in blackout. */
    val isBlackout: Boolean

    /** False in island mode. */
    val isGridConnected: Boolean

    /** Cumulative energy drawn from the grid (kWh). */
    val totalImportedKwh: Double

    /** Cumulative energy fed into the grid (kWh). */
    val totalExportedKwh: Double

    /** Total house consumption right now (kW); 0 in blackout. */
    val currentConsumptionKw: Double

    /** Draws a new random variable load. */
    fun simulateOccupantBehavior()

    /**
     * Sets EV charger power from what is left after the house loads.
     *
     * @param pvAvailableKw current PV production.
     * @param secondarySourceKw power budget funding the EV besides PV, chosen by the caller by mode:
     *        BALANCED = contractual grid power; ECO = battery (max 3 kW), then grid if empty; SELLING = 0.0.
     * @param isCarPluggedIn EV power is 0 if the car is unplugged.
     */
    fun balanceEvCharging(pvAvailableKw: Double, secondarySourceKw: Double, isCarPluggedIn: Boolean)

    /** Triggers a blackout if consumption exceeds grid + PV + battery power. */
    fun checkOverload(pvAvailableKw: Double, batteryAvailableKw: Double)

    /** Records grid exchange for one tick (negative = import); no-op in island mode. */
    fun interactWithGrid(netPowerKw: Double, deltaTimeHours: Double)

    /** Enters island mode. */
    fun disconnectFromGrid()

    /** Leaves island mode. */
    fun reconnectToGrid()

    /** Cuts the variable load; the EV charger is not affected. */
    fun disconnectNonEssentialLoads()

    /** Re-enables non-essential loads. */
    fun reconnectLoads()

    /** Enters blackout. */
    fun triggerInternalBlackout()

    /** Ends the blackout. */
    fun resolveInternalBlackout()
}
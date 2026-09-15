package model

interface HouseGrid {
    val contractualGridPowerKw: Double
    val essentialLoadKw: Double
    val variableLoadKw: Double
    val evChargerKw: Double
    val areLoadsDisconnected: Boolean
    val isBlackout: Boolean
    val isGridConnected: Boolean
    val totalImportedKwh: Double
    val totalExportedKwh: Double
    val currentConsumptionKw: Double

    fun simulateOccupantBehavior()

    /**
     * @param pvAvailableKw current PV production
     * @param secondarySourceKw the OTHER power budget funding EV charging
     *        alongside PV, computed by the caller based on system mode:
     *        - BALANCED: battery discharge budget + any spare contractual
     *          grid capacity left after covering the house's base load
     *        - DIRECT: full contractual grid power (never the battery)
     *        - SELLING: 0.0 (EV is expected to be paused anyway)
     */
    fun balanceEvCharging(pvAvailableKw: Double, secondarySourceKw: Double, isCarPluggedIn: Boolean)

    fun checkOverload(pvAvailableKw: Double, batteryAvailableKw: Double)
    fun interactWithGrid(netPowerKw: Double, deltaTimeHours: Double)
    fun disconnectFromGrid()
    fun reconnectToGrid()
    fun disconnectNonEssentialLoads()
    fun reconnectLoads()
    fun triggerInternalBlackout()
    fun resolveInternalBlackout()
}
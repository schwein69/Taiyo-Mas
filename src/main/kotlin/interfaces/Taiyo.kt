package interfaces

import model.CarImpl
import model.BatteryImpl
import model.HouseGridImpl
import model.Mode
import model.PanelImpl
import model.Weather

/** Aggregate simulation state shared by the Jason environment and the GUI. */
interface Taiyo {
    val panels: PanelImpl
    val battery: BatteryImpl
    val house: HouseGridImpl
    val car: CarImpl
    val weather: Weather

    /** Simulation tick counter (one tick = one simulated hour). */
    var timeStep: Int

    /** Current operating mode (BALANCED, ECO or SELLING). */
    var mode: Mode

    /** PV power produced in the last tick (kW). */
    var currentPvFlow: Double

    /** Battery power in the last tick (kW): positive = charging, negative = discharging. */
    var currentBatteryFlow: Double

    /** Grid power in the last tick (kW): positive = injection, negative = import. */
    var currentGridFlow: Double

    /** Cumulative energy bought from the grid (kWh). */
    var totalGridPurchased: Double

    /** Cumulative energy fed into the grid (kWh). */
    var totalGridInjected: Double
}
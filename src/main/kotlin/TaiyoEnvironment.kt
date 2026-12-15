import interfaces.Taiyo
import jason.asSyntax.ASSyntax
import jason.asSyntax.Literal
import jason.asSyntax.NumberTerm
import jason.asSyntax.Structure
import jason.environment.Environment
import model.WeatherStatus
import view.GuiApp
import java.util.logging.Logger
import kotlin.math.abs
import kotlin.math.min
import model.Mode.*

enum class EvChargeOverride {
    NORMAL,
    THROTTLED,
    PAUSED,
    FORCE_CHARGE
}

enum class BatteryOverride {
    NORMAL,
    STANDBY,
    BYPASS
}

enum class PanelOverride {
    NORMAL,
    STANDBY
}

class TaiyoEnvironment : Environment() {

    companion object {
        val gridConnected: Literal = Literal.parseLiteral("grid_connected")
        val blackoutActive: Literal = Literal.parseLiteral("blackout_active")

        val actDisconnectLoads: Literal = Literal.parseLiteral("disconnect_loads")
        val actReconnectLoads: Literal = Literal.parseLiteral("reconnect_loads")
        val actActivateIslandMode: Literal = Literal.parseLiteral("activate_island_mode")

        val actBatteryStandby: Literal = Literal.parseLiteral("battery_standby")
        val actBatteryResume: Literal = Literal.parseLiteral("battery_resume")
        val actBatteryBypass: Literal = Literal.parseLiteral("battery_bypass")
        val actForceGridCharging: Literal = Literal.parseLiteral("force_grid_charging")

        val actPanelStandby: Literal = Literal.parseLiteral("panel_standby")
        val actPanelResume: Literal = Literal.parseLiteral("panel_resume")
        val actSetSellingMode: Literal = Literal.parseLiteral("set_selling_mode")
        val actSetBalancedMode: Literal = Literal.parseLiteral("set_balanced_mode")
        val actSetEcoMode: Literal = Literal.parseLiteral("set_eco_mode")
        const val actSetEfficiencyFactor: String = "set_efficiency_factor"

        val actPauseEvCharging: Literal = Literal.parseLiteral("pause_ev_charging")
        val actResumeEvCharging: Literal = Literal.parseLiteral("resume_ev_charging")
        val actThrottle_ev_charging: Literal = Literal.parseLiteral("throttle_ev_charging")
        val actUnplugCar: Literal = Literal.parseLiteral("unplug_car")
        val actSimulateTrip: Literal = Literal.parseLiteral("simulate_trip")
        val actResetEvOverride: Literal = Literal.parseLiteral("reset_ev_override")

        const val actChangeWeather: String = "change_weather"
        val actProducePower: Literal = Literal.parseLiteral("produce_power")
        val actUpdateBattery: Literal = Literal.parseLiteral("update_battery")

        val actRequestTrip: Literal = Literal.parseLiteral("trip_requested")
        val actPlugInCar: Literal = Literal.parseLiteral("plug_in_car")
        val actTriggerBlackout: Literal = Literal.parseLiteral("trigger_blackout")
        val actResolveBlackout: Literal = Literal.parseLiteral("resolve_blackout")

        const val MAX_BATTERY_DISCHARGE_RATE_KW = 3.0
        const val ACTION_DELAY_IN_MS = 300L
    }

    private lateinit var logger: Logger
    private lateinit var model: Taiyo

    private var evChargeOverride: EvChargeOverride = EvChargeOverride.NORMAL
    private var batteryOverride: BatteryOverride = BatteryOverride.NORMAL
    private var panelOverride: PanelOverride = PanelOverride.NORMAL

    private var weatherEfficiencyFactor: Double = 1.0

    override fun init(args: Array<String>?) {
        super.init(args)
        this.logger = Logger.getLogger("TaiyoEnvironment")
        this.logger.info("Initializing TAIYO-MAS Environment...")
        this.model = GuiApp.sharedModel

    }

    override fun getPercepts(agName: String): Collection<Literal> {
        return when (agName) {
            "weather" -> weatherPercepts()
            "panels" -> panelsPercepts()
            "battery" -> batteryPercepts()
            "house_grid" -> houseGridPercepts()
            "car" -> carPercepts()
            else -> emptyList()
        }
    }

    private fun weatherPercepts(): Collection<Literal> = listOf(
        ASSyntax.createLiteral("weather_status", ASSyntax.createAtom(model.weather.status.name.lowercase()))
    )

    private fun panelsPercepts(): Collection<Literal> {
        val percepts = mutableListOf<Literal>()
        if (model.mode == SELLING) {
            percepts.add(Literal.parseLiteral("pv_flow(full_grid_injection)"))
        } else {
            val netFlow = model.currentPvFlow - model.house.currentConsumptionKw
            if (netFlow < 0) percepts.add(Literal.parseLiteral("pv_flow(high_load_all_sources_to_house)"))
            else if (model.battery.soc >= 100) percepts.add(Literal.parseLiteral("pv_flow(battery_full_surplus_to_grid)"))
            else percepts.add(Literal.parseLiteral("pv_flow(combined_distribution)"))
        }
        percepts.add(if (model.panels.isClean) Literal.parseLiteral("panel_clean") else Literal.parseLiteral("panel_dirty"))
        return percepts
    }

    private fun batteryPercepts(): Collection<Literal> {
        val flowDirection = when {
            model.currentBatteryFlow > 0.1 -> "charging"
            model.currentBatteryFlow < -0.1 -> "discharging"
            else -> "idle"
        }
        return listOf(
            ASSyntax.createLiteral("battery_soc", ASSyntax.createNumber(model.battery.soc.toDouble())),
            ASSyntax.createLiteral("battery_flow", ASSyntax.createAtom(flowDirection))
        )
    }

    private fun houseGridPercepts(): Collection<Literal> {
        val percepts = mutableListOf<Literal>()
        percepts.add(ASSyntax.createLiteral("system_mode", ASSyntax.createAtom(model.mode.name.lowercase())))
        if (model.house.isGridConnected) {
            percepts.add(if (!model.house.isBlackout) gridConnected else blackoutActive)
        }
        if (model.currentGridFlow < -2.9 && model.car.isCharging) {
            percepts.add(Literal.parseLiteral("overload_risk"))
        }
        return percepts
    }

    private fun carPercepts(): Collection<Literal> {
        val percepts = mutableListOf<Literal>()
        if (model.car.isPluggedIn) {
            percepts.add(Literal.parseLiteral("car_plugged_in"))
            percepts.add(ASSyntax.createLiteral("car_soc", ASSyntax.createNumber(model.car.soc.toDouble())))
        } else {
            percepts.add(Literal.parseLiteral("car_unplugged"))
        }
        if (model.car.tripRequested) {
            percepts.add(Literal.parseLiteral("trip_requested"))
        }
        return percepts
    }

    override fun executeAction(agName: String, action: Structure): Boolean {
        var result = false

        when (action.functor) {
            actDisconnectLoads.functor -> result = executeDisconnectLoads(agName)
            actReconnectLoads.functor -> result = executeReconnectLoads(agName)
            actActivateIslandMode.functor -> {
                model.house.disconnectFromGrid()
                logger.info("[$agName] executed activate_island_mode. House isolated and safe.")
                result = true
            }

            actBatteryStandby.functor -> result = executeBatteryStandby(agName)
            actBatteryResume.functor -> result = executeBatteryResume(agName)
            actBatteryBypass.functor -> result = executeBatteryBypass(agName)

            actPanelStandby.functor -> result = executePanelStandby(agName)
            actPanelResume.functor -> result = executePanelResume(agName)
            actSetEfficiencyFactor -> result = executeSetEfficiencyFactor(agName, action)

            actSetSellingMode.functor -> { model.mode = SELLING; result = true }
            actSetBalancedMode.functor -> { model.mode = BALANCED; result = true }
            actSetEcoMode.functor -> { model.mode = ECO; result = true }

            actPauseEvCharging.functor -> {
                evChargeOverride = EvChargeOverride.PAUSED
                model.car.isCharging = false
                logger.info("[$agName] executed pause_ev_charging.")
                result = true
            }
            actResumeEvCharging.functor -> {
                evChargeOverride = EvChargeOverride.NORMAL
                model.car.isCharging = true
                logger.info("[$agName] executed resume_ev_charging.")
                result = true
            }
            actThrottle_ev_charging.functor -> {
                evChargeOverride = EvChargeOverride.THROTTLED
                logger.info("[$agName] executed throttle_ev_charging.")
                result = true
            }
            actForceGridCharging.functor -> {
                evChargeOverride = EvChargeOverride.FORCE_CHARGE
                model.car.isCharging = true
                logger.info("[$agName] executed force_grid_charging. Forced max-power EV charging!")
                result = true
            }
            actUnplugCar.functor -> result = executeUnplugCar(agName)
            actSimulateTrip.functor -> result = executeSimulateTrip(agName)
            actResetEvOverride.functor -> result = executeResetEvOverride(agName)

            actChangeWeather -> result = executeChangeWeather(agName, action)
            actProducePower.functor -> result = executeProducePower(agName)
            actUpdateBattery.functor -> result = executeUpdateBattery(agName)

            actRequestTrip.functor -> result = try { model.car.requestTrip(); true } catch (_: Exception) { false }
            actPlugInCar.functor -> result = try { model.car.plugIn(); true } catch (_: Exception) { false }
            actTriggerBlackout.functor -> result = try { model.house.triggerInternalBlackout(); true } catch (_: Exception) { false }
            actResolveBlackout.functor -> result = try {
                model.house.resolveInternalBlackout()
                model.house.reconnectToGrid()
                true
            } catch (_: Exception) { false }

            else -> {
                System.err.println("Unknown action: $action by agent $agName")
                return false
            }
        }

        if (result) {
            notifyModelChangedToView()
            try {
                Thread.sleep(ACTION_DELAY_IN_MS)
            } catch (_: InterruptedException) {}
        }
        return result
    }

    private fun executeDisconnectLoads(agentName: String): Boolean {
        return try { model.house.disconnectNonEssentialLoads(); true } catch (e: Exception) { false }
    }

    private fun executeReconnectLoads(agentName: String): Boolean {
        return try { model.house.reconnectLoads(); true } catch (e: Exception) { false }
    }

    private fun executeBatteryStandby(agentName: String): Boolean {
        return try {
            batteryOverride = BatteryOverride.STANDBY
            model.currentBatteryFlow = 0.0
            logger.info("[$agentName] executed battery_standby.")
            true
        } catch (_: Exception) { false }
    }

    private fun executeBatteryResume(agentName: String): Boolean {
        return try {
            batteryOverride = BatteryOverride.NORMAL
            logger.info("[$agentName] executed battery_resume. Battery re-engaged.")
            true
        } catch (_: Exception) { false }
    }

    private fun executeBatteryBypass(agentName: String): Boolean {
        return try {
            batteryOverride = BatteryOverride.BYPASS
            model.currentBatteryFlow = 0.0
            logger.info("[$agentName] executed battery_bypass. Battery excluded (SELLING mode).")
            true
        } catch (_: Exception) { false }
    }

    private fun executePanelStandby(agentName: String): Boolean {
        return try {
            panelOverride = PanelOverride.STANDBY
            model.currentPvFlow = 0.0
            logger.info("[$agentName] executed panel_standby. Inverter is OFF.")
            true
        } catch (_: Exception) { false }
    }

    private fun executePanelResume(agentName: String): Boolean {
        return try {
            panelOverride = PanelOverride.NORMAL
            logger.info("[$agentName] executed panel_resume. Inverter is ON.")
            true
        } catch (_: Exception) { false }
    }

    private fun executeSetEfficiencyFactor(agentName: String, action: Structure): Boolean {
        return try {
            val factor = (action.getTerm(0) as NumberTerm).solve()
            weatherEfficiencyFactor = factor.coerceIn(0.0, 1.0)
            logger.info("[$agentName] executed set_efficiency_factor($factor).")
            true
        } catch (_: Exception) { false }
    }

    private fun executeUnplugCar(agentName: String): Boolean {
        return try {
            model.car.unplug()
            evChargeOverride = EvChargeOverride.NORMAL
            logger.info("[$agentName] executed unplug_car. New SoC: ${model.car.soc}%.")
            true
        } catch (_: Exception) { false }
    }

    private fun executeSimulateTrip(agentName: String): Boolean {
        return try {
            model.car.drive()
            model.car.clearTripRequest()
            logger.info("[$agentName] executed simulate_trip. New car SoC: ${model.car.soc}%.")
            true
        } catch (_: Exception) { false }
    }

    private fun executeResetEvOverride(agentName: String): Boolean {
        return try {
            evChargeOverride = EvChargeOverride.NORMAL
            logger.info("[$agentName] executed reset_ev_override. No car plugged in: charging override cleared.")
            true
        } catch (_: Exception) { false }
    }

    private fun executeChangeWeather(agentName: String, action: Structure): Boolean {
        return try {
            val statusName = action.getTerm(0).toString().uppercase()
            model.weather.status = WeatherStatus.valueOf(statusName)
            logger.info("[$agentName] executed change_weather($statusName).")
            true
        } catch (_: Exception) { false }
    }

    private fun executeProducePower(agentName: String): Boolean {
        return try {
            model.panels.simulateWear()
            model.currentPvFlow = if (panelOverride == PanelOverride.STANDBY) {
                0.0
            } else {
                model.panels.producePower(weatherEfficiencyFactor)
            }
            logger.info("[$agentName] executed produce_power. PV: ${model.currentPvFlow} kW.")
            true
        } catch (_: Exception) { false }
    }

    private fun executeUpdateBattery(agentName: String): Boolean {
        return try {
            val deltaTimeHours = 1.0

            model.house.simulateOccupantBehavior()

            val batteryAvailableForEv =
                if (batteryOverride == BatteryOverride.NORMAL) {
                    min(model.battery.currentChargeKw, MAX_BATTERY_DISCHARGE_RATE_KW)
                } else {
                    0.0
                }

            val secondarySourceKw = when (model.mode) {
                BALANCED -> model.house.contractualGridPowerKw
                ECO -> {
                    if (batteryAvailableForEv > 0.0) batteryAvailableForEv
                    else model.house.contractualGridPowerKw
                }
                SELLING -> 0.0
            }

            // A plugged-in car that is not charging (e.g. SoC >= 80%) must not draw power.
            model.house.balanceEvCharging(
                model.currentPvFlow, secondarySourceKw, model.car.isPluggedIn && model.car.isCharging
            )

            when (evChargeOverride) {
                EvChargeOverride.PAUSED -> {
                    model.house.evChargerKw = 0.0
                    model.car.isCharging = false
                }
                EvChargeOverride.THROTTLED -> {
                    val surplusWithoutEv = model.currentPvFlow -
                            (model.house.essentialLoadKw + model.house.variableLoadKw)
                    if (surplusWithoutEv < 1.0 && model.house.evChargerKw > 1.0) {
                        model.house.evChargerKw = 1.0
                    }
                }
                EvChargeOverride.FORCE_CHARGE -> {
                    model.car.isCharging = true
                    model.house.balanceEvCharging(
                        model.currentPvFlow, model.house.contractualGridPowerKw, true
                    )
                }
                EvChargeOverride.NORMAL -> {}
            }

            val netFlow = model.currentPvFlow - model.house.currentConsumptionKw

            if (netFlow > 0) {
                val evActivelyCharging = model.house.evChargerKw > 0.0 && model.car.isCharging
                val batteryExcludedFromCharging =
                    batteryOverride == BatteryOverride.BYPASS ||
                            (batteryOverride == BatteryOverride.STANDBY && evActivelyCharging)

                if (batteryExcludedFromCharging) {
                    model.currentBatteryFlow = 0.0
                    model.currentGridFlow = netFlow
                } else {
                    val chargeBefore = model.battery.currentChargeKw
                    model.battery.charge(netFlow)
                    val absorbed = model.battery.currentChargeKw - chargeBefore
                    model.currentBatteryFlow = absorbed
                    model.currentGridFlow = netFlow - absorbed
                }
            } else {
                val needed = abs(netFlow)
                if (batteryOverride == BatteryOverride.NORMAL && model.house.isGridConnected && !model.house.isBlackout) {
                    val chargeBefore = model.battery.currentChargeKw
                    model.battery.discharge(needed)
                    val provided = chargeBefore - model.battery.currentChargeKw
                    model.currentBatteryFlow = -provided
                    val stillNeeded = needed - provided
                    model.currentGridFlow = -stillNeeded
                    if (stillNeeded > 0) {
                        model.house.interactWithGrid(-stillNeeded, deltaTimeHours)
                    }
                } else if ((batteryOverride == BatteryOverride.STANDBY || batteryOverride == BatteryOverride.BYPASS)
                    && model.house.isGridConnected) {
                    model.currentBatteryFlow = 0.0
                    model.currentGridFlow = -needed
                    model.house.interactWithGrid(-needed, deltaTimeHours)
                } else {
                    model.currentBatteryFlow = 0.0
                    model.currentGridFlow = 0.0
                    model.house.checkOverload(model.currentPvFlow, model.battery.currentChargeKw)
                }
            }

            if (model.currentGridFlow < 0.0) {
                model.totalGridPurchased += abs(model.currentGridFlow) * deltaTimeHours
            } else if (model.currentGridFlow > 0.0) {
                model.totalGridInjected += model.currentGridFlow * deltaTimeHours
            }

            if (model.house.evChargerKw > 0 && model.car.isCharging) {
                model.car.charge(model.house.evChargerKw, deltaTimeHours)
            }

            model.timeStep++
            logger.info("[$agentName] executed update_battery. Tick: ${model.timeStep}, SoC: ${model.battery.soc}%.")
            true
        } catch (_: Exception) { false }
    }

    private fun notifyModelChangedToView() {
        GuiApp.notifyModelChanged()
    }

    override fun stop() {
        super.stop()
        logger.info("Environment stopped.")
    }
}
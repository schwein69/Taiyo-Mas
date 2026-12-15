package environment

import TaiyoEnvironment
import jason.asSyntax.ASSyntax
import jason.asSyntax.Literal
import jason.asSyntax.NumberTerm
import jason.asSyntax.Term
import kotlin.test.*
import model.Mode.*
import model.WeatherStatus
import view.GuiApp

class TaiyoEnvironmentTest {

    private lateinit var env: TaiyoEnvironment
    private val agentName = "test_agent"

    private val model get() = GuiApp.sharedModel

    @BeforeTest
    fun setUp() {
        env = TaiyoEnvironment()
        env.init(arrayOf())
        resetModel()
    }

    @AfterTest
    fun tearDown() {
        env.stop()
    }

    // Helpers

    /** Restores the shared singleton model to a known state (BALANCED, sunny, no blackout, car unplugged). */
    private fun resetModel() {
        val m = model
        m.mode = BALANCED
        m.weather.status = WeatherStatus.SUNNY
        m.house.resolveInternalBlackout()
        m.house.reconnectToGrid()
        m.house.reconnectLoads()
        m.car.unplug()
        m.car.clearTripRequest()
        m.house.balanceEvCharging(0.0, 0.0, false)
        m.panels.isClean = true
        m.currentPvFlow = 0.0
        m.currentBatteryFlow = 0.0
        m.currentGridFlow = 0.0
        setBatteryCharge(5.0)
    }

    /** Sets the home battery to exactly [kw] by emptying it and recharging. */
    private fun setBatteryCharge(kw: Double) {
        model.battery.discharge(model.battery.capacityKw)
        model.battery.charge(kw)
    }

    /** Executes a Jason action on the environment; returns its success flag. */
    private fun act(name: String, vararg terms: Term): Boolean =
        env.executeAction(agentName, ASSyntax.createStructure(name, *terms))

    /** Current percepts of [agent] as a list. */
    private fun percepts(agent: String): List<Literal> = env.getPercepts(agent).toList()

    /** True if [agent] perceives a literal whose text equals [text] (e.g. `"system_mode(eco)"`). */
    private fun has(agent: String, text: String): Boolean = percepts(agent).any { it.toString() == text }

    /** True if [agent] perceives any literal with the given [functor], whatever its arguments. */
    private fun hasFunctor(agent: String, functor: String): Boolean = percepts(agent).any { it.functor == functor }

    /** Numeric first argument of the percept [functor] for [agent], or null if absent. */
    private fun numberOf(agent: String, functor: String): Double? =
        percepts(agent).firstOrNull { it.functor == functor }?.let { (it.getTerm(0) as NumberTerm).solve() }

    // Base actions

    @Test
    fun `test azione sconosciuta restituisce false`() {
        assertFalse(act("azione_inesistente"))
    }

    @Test
    fun `test azione riuscita notifica la GUI, azione fallita no`() {
        val before = GuiApp.triggerUpdate
        assertTrue(act("set_balanced_mode"))
        assertTrue(GuiApp.triggerUpdate > before)

        val afterOk = GuiApp.triggerUpdate
        assertFalse(act("azione_inesistente"))
        assertEquals(afterOk, GuiApp.triggerUpdate)
    }

    @Test
    fun `test cambio modalita operativa BALANCED ECO SELLING`() {
        act("set_selling_mode")
        assertEquals(SELLING, model.mode)

        act("set_eco_mode")
        assertEquals(ECO, model.mode)

        act("set_balanced_mode")
        assertEquals(BALANCED, model.mode)
    }

    // Weather and PV production

    @Test
    fun `test change_weather aggiorna il meteo, lo espone all'agente weather e rifiuta valori invalidi`() {
        assertTrue(act("change_weather", ASSyntax.createAtom("foggy")))
        assertEquals(WeatherStatus.FOGGY, model.weather.status)
        assertTrue(has("weather", "weather_status(foggy)"))

        assertTrue(act("change_weather", ASSyntax.createAtom("foggy")), "Ripetere lo stesso valore deve riuscire")

        assertFalse(act("change_weather", ASSyntax.createAtom("snowy")))
        assertEquals(WeatherStatus.FOGGY, model.weather.status)
    }

    @Test
    fun `test produce_power e' zero con pannelli in standby e riparte dopo panel_resume`() {
        assertTrue(act("panel_standby"))
        assertTrue(act("produce_power"))
        assertEquals(0.0, model.currentPvFlow)

        assertTrue(act("panel_resume"))
        assertTrue(act("produce_power"))
        assertTrue(model.currentPvFlow in 0.0..model.panels.maxPowerKw)
        assertTrue(model.currentPvFlow > 0.0)
    }

    @Test
    fun `test set_efficiency_factor e' limitato tra 0 e 1`() {
        assertTrue(act("set_efficiency_factor", ASSyntax.createNumber(-2.0)))
        assertTrue(act("produce_power"))
        assertEquals(0.0, model.currentPvFlow, "Un fattore negativo vale 0")

        assertTrue(act("set_efficiency_factor", ASSyntax.createNumber(5.0)))
        repeat(5) {
            assertTrue(act("produce_power"))
            assertTrue(model.currentPvFlow <= model.panels.maxPowerKw, "Fattore > 1 non limitato")
        }

        assertFalse(act("set_efficiency_factor", ASSyntax.createAtom("alto")), "Argomento non numerico")
    }

    // Car and trips

    @Test
    fun `test ciclo plug_in_car, trip_requested, unplug_car`() {
        assertTrue(act("plug_in_car"))
        assertTrue(model.car.isPluggedIn)

        assertTrue(act("trip_requested"))
        assertTrue(model.car.tripRequested)

        assertTrue(act("unplug_car"))
        assertFalse(model.car.isPluggedIn)
        assertFalse(model.car.isCharging)
    }

    @Test
    fun `test simulate_trip azzera la richiesta e consuma solo ad auto scollegata`() {
        model.car.requestTrip()
        val before = model.car.currentChargeKwh
        assertTrue(act("simulate_trip"))
        assertFalse(model.car.tripRequested)
        assertTrue(model.car.currentChargeKwh <= before)

        model.car.plugIn()
        model.car.requestTrip()
        val pluggedCharge = model.car.currentChargeKwh
        assertTrue(act("simulate_trip"))
        assertFalse(model.car.tripRequested)
        assertEquals(pluggedCharge, model.car.currentChargeKwh, "Collegata non consuma")
    }

    // update_battery: per-tick physics

    @Test
    fun `test update_battery fa avanzare il tick di uno`() {
        val before = model.timeStep

        assertTrue(act("update_battery"))

        assertEquals(before + 1, model.timeStep)
    }

    @Test
    fun `test update_battery in SELLING senza PV l'auto collegata non carica`() {
        model.mode = SELLING
        model.car.plugIn()
        model.currentPvFlow = 0.0
        val before = model.car.currentChargeKwh

        assertTrue(act("update_battery"))

        assertEquals(0.0, model.house.evChargerKw)
        assertEquals(before, model.car.currentChargeKwh)
    }

    @Test
    fun `test update_battery rispetta gli override di ricarica EV (pausa e forzata)`() {
        model.car.plugIn()
        model.currentPvFlow = 6.0

        act("pause_ev_charging")
        assertTrue(act("update_battery"))
        assertEquals(0.0, model.house.evChargerKw, "In pausa l'EV non assorbe")

        model.currentPvFlow = 0.0
        act("force_grid_charging")
        assertTrue(act("update_battery"))
        assertTrue(model.house.evChargerKw <= model.house.contractualGridPowerKw, "Forzata: mai oltre il limite della rete")
    }

    @Test
    fun `test update_battery con batteria in bypass non la muove e il surplus va in rete`() {
        act("battery_bypass")
        model.currentPvFlow = 6.0
        val charge = model.battery.currentChargeKw
        val injected = model.totalGridInjected

        assertTrue(act("update_battery"))

        assertEquals(charge, model.battery.currentChargeKw)
        assertEquals(0.0, model.currentBatteryFlow)
        assertTrue(model.totalGridInjected > injected)
    }

    // Percepts

    @Test
    fun `test percezioni house_grid per rete, modalita, blackout e isola`() {
        assertTrue(has("house_grid", "grid_connected"))
        assertTrue(has("house_grid", "system_mode(balanced)"))

        act("set_eco_mode")
        assertTrue(has("house_grid", "system_mode(eco)"))

        act("trigger_blackout")
        assertTrue(has("house_grid", "blackout_active"))
        assertFalse(has("house_grid", "grid_connected"))
        act("resolve_blackout")

        act("activate_island_mode")
        assertFalse(has("house_grid", "grid_connected"), "In isola non percepisce la rete")
        assertFalse(has("house_grid", "blackout_active"))
    }

    @Test
    fun `test overload_risk scatta solo sotto -2_9 kW con auto in carica`() {
        model.car.isCharging = true
        model.currentGridFlow = -2.9
        assertFalse(has("house_grid", "overload_risk"), "Soglia stretta")

        model.currentGridFlow = -3.5
        assertTrue(has("house_grid", "overload_risk"))

        model.car.isCharging = false
        assertFalse(has("house_grid", "overload_risk"), "Senza auto in carica nessun rischio")
    }

    @Test
    fun `test percezioni car scollegata e collegata con soc`() {
        assertTrue(has("car", "car_unplugged"))
        assertFalse(hasFunctor("car", "car_soc"))

        model.car.plugIn()
        assertTrue(has("car", "car_plugged_in"))
        assertEquals(model.car.soc.toDouble(), numberOf("car", "car_soc"))

        model.car.requestTrip()
        assertTrue(has("car", "trip_requested"))
    }

    @Test
    fun `test battery_flow usa una banda morta di 0_1 kW`() {
        model.currentBatteryFlow = 0.1
        assertTrue(has("battery", "battery_flow(idle)"))
        model.currentBatteryFlow = 0.11
        assertTrue(has("battery", "battery_flow(charging)"))
        model.currentBatteryFlow = -0.1
        assertTrue(has("battery", "battery_flow(idle)"))
        model.currentBatteryFlow = -0.11
        assertTrue(has("battery", "battery_flow(discharging)"))
    }

    @Test
    fun `test pv_flow dei pannelli nei quattro rami di instradamento`() {
        model.mode = SELLING
        assertTrue(has("panels", "pv_flow(full_grid_injection)"))

        model.mode = BALANCED
        model.currentPvFlow = 0.0
        assertTrue(has("panels", "pv_flow(high_load_all_sources_to_house)"))

        model.currentPvFlow = 100.0
        setBatteryCharge(model.battery.capacityKw / 2)
        assertTrue(has("panels", "pv_flow(combined_distribution)"))

        setBatteryCharge(model.battery.capacityKw)
        assertTrue(has("panels", "pv_flow(battery_full_surplus_to_grid)"))
    }
}
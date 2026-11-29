package model

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HouseGridImplTest {

    private lateinit var house: HouseGridImpl

    // Rete contrattuale 3.0 kW, carico essenziale 0.5 kW.
    private val gridSecondaryKw = 3.0

    @BeforeTest
    fun setUp() {
        house = HouseGridImpl(contractualGridPowerKw = 3.0, essentialLoadKw = 0.5)
    }

    @Test
    fun `l'auto con energia abbondante assorbe al massimo 7_4 kW`() {
        house.balanceEvCharging(50.0, 50.0, true)

        assertEquals(7.4, house.evChargerKw)
    }

    @Test
    fun `l'auto con poca energia assorbe solo il residuo`() {
        house.balanceEvCharging(0.5, gridSecondaryKw, true)

        assertEquals(3.0, house.evChargerKw, "0.5 PV + 3.0 rete - 0.5 essenziale = 3.0 kW")
    }

    @Test
    fun `auto scollegata o casa in blackout hanno assorbimento zero`() {
        house.balanceEvCharging(5.0, gridSecondaryKw, false)
        assertEquals(0.0, house.evChargerKw)

        house.triggerInternalBlackout()
        house.balanceEvCharging(5.0, gridSecondaryKw, true)
        assertEquals(0.0, house.evChargerKw)
    }

    @Test
    fun `con fonte secondaria zero (SELLING) l'auto usa solo il PV`() {
        house.balanceEvCharging(5.0, 0.0, true)
        assertEquals(4.5, house.evChargerKw, "PV 5.0 - essenziale 0.5")

        house.balanceEvCharging(0.0, 0.0, true)
        assertEquals(0.0, house.evChargerKw, "Senza PV ne' fonte secondaria non resta nulla")
    }


    @Test
    fun `il carico variabile e' in 0-3_5 kW e riduce la potenza per l'auto`() {
        val pv = 2.0
        repeat(50) {
            house.simulateOccupantBehavior()
            assertTrue(house.variableLoadKw in 0.0..<3.5, "Fuori range: ${house.variableLoadKw}")

            house.balanceEvCharging(pv, gridSecondaryKw, true)
            val left = pv + gridSecondaryKw - (house.essentialLoadKw + house.variableLoadKw)
            assertEquals(if (left > 0) minOf(left, 7.4) else 0.0, house.evChargerKw, 1e-9)
        }
    }

    @Test
    fun `il consumo totale e' essenziale piu' variabile piu' auto`() {
        house.simulateOccupantBehavior()
        house.balanceEvCharging(5.0, gridSecondaryKw, true)

        assertEquals(
            house.essentialLoadKw + house.variableLoadKw + house.evChargerKw,
            house.currentConsumptionKw,
            1e-9
        )
    }


    @Test
    fun `disconnectNonEssentialLoads azzera il variabile e lascia l'auto`() {
        house.simulateOccupantBehavior()
        house.balanceEvCharging(5.0, gridSecondaryKw, true)
        val evBefore = house.evChargerKw

        house.disconnectNonEssentialLoads()

        assertTrue(house.areLoadsDisconnected)
        assertEquals(0.0, house.variableLoadKw)
        assertEquals(evBefore, house.evChargerKw)
        assertEquals(house.essentialLoadKw + evBefore, house.currentConsumptionKw, 1e-9)

        house.reconnectLoads()
        assertFalse(house.areLoadsDisconnected)
    }

    @Test
    fun `il blackout azzera variabile, auto e consumo e si risolve`() {
        house.simulateOccupantBehavior()
        house.balanceEvCharging(5.0, gridSecondaryKw, true)

        house.triggerInternalBlackout()

        assertTrue(house.isBlackout)
        assertEquals(0.0, house.variableLoadKw)
        assertEquals(0.0, house.evChargerKw)
        assertEquals(0.0, house.currentConsumptionKw)

        house.resolveInternalBlackout()
        assertFalse(house.isBlackout)
    }

    @Test
    fun `checkOverload fa scattare il blackout solo se PV e batteria non coprono`() {
        // consumo = 0.5 essenziale + 7.4 auto = 7.9 kW > 3.0 kW di rete
        house.balanceEvCharging(10.0, gridSecondaryKw, true)
        house.checkOverload(pvAvailableKw = 10.0, batteryAvailableKw = 0.0)
        assertFalse(house.isBlackout, "Rete 3.0 + PV 10.0 coprono 7.9 kW")

        house.checkOverload(pvAvailableKw = 0.0, batteryAvailableKw = 0.0)
        assertTrue(house.isBlackout, "7.9 kW > 3.0 kW: deve scattare il blackout")
    }

    // --- scambi con la rete ---

    @Test
    fun `interactWithGrid accumula import ed export e si ferma se la casa e' isolata`() {
        house.interactWithGrid(netPowerKw = -2.0, deltaTimeHours = 1.0)
        house.interactWithGrid(netPowerKw = 1.5, deltaTimeHours = 2.0)
        assertEquals(2.0, house.totalImportedKwh, "Potenza negativa = prelievo")
        assertEquals(3.0, house.totalExportedKwh, "1.5 kW per 2 h = 3.0 kWh immessi")

        house.disconnectFromGrid()
        assertFalse(house.isGridConnected)
        house.interactWithGrid(netPowerKw = -5.0, deltaTimeHours = 1.0)
        house.interactWithGrid(netPowerKw = 5.0, deltaTimeHours = 1.0)
        assertEquals(2.0, house.totalImportedKwh, "Da isolata nulla deve cambiare")
        assertEquals(3.0, house.totalExportedKwh)

        house.reconnectToGrid()
        assertTrue(house.isGridConnected)
    }
}
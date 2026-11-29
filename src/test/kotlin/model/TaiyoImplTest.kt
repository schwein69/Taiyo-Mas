package model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TaiyoImplTest {

    @Test
    fun `test configurazione iniziale dei componenti`() {
        val taiyo = TaiyoImpl()

        assertEquals(6.0, taiyo.panels.maxPowerKw)
        assertEquals(10.0, taiyo.battery.capacityKw)
        assertEquals(8.0, taiyo.battery.currentChargeKw)
        assertEquals(50.0, taiyo.car.batteryCapacityKwh)
        assertEquals(WeatherStatus.SUNNY, taiyo.weather.status)
    }

    @Test
    fun `test stato iniziale di tick, modalita e flussi`() {
        val taiyo = TaiyoImpl()

        assertEquals(0, taiyo.timeStep)
        assertEquals(Mode.BALANCED, taiyo.mode)
        assertEquals(0.0, taiyo.currentPvFlow)
        assertEquals(0.0, taiyo.currentBatteryFlow)
        assertEquals(0.0, taiyo.currentGridFlow)
        assertEquals(0.0, taiyo.totalGridPurchased)
        assertEquals(0.0, taiyo.totalGridInjected)
    }

    @Test
    fun `test istanze indipendenti non condividono stato`() {
        val a = TaiyoImpl()
        val b = TaiyoImpl()

        a.mode = Mode.ECO
        a.car.plugIn()

        assertEquals(Mode.BALANCED, b.mode)
        assertFalse(b.car.isPluggedIn)
        assertTrue(a.car.isPluggedIn)
    }
}
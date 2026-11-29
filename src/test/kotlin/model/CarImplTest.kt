package model

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CarImplTest {

    private lateinit var car: CarImpl

    @BeforeTest
    fun setUp() {
        car = CarImpl(batteryCapacityKwh = 50.0, maxChargePowerKw = 7.4)
    }

    @Test
    fun `stato iniziale auto scollegata con 5 kWh`() {
        assertFalse(car.isPluggedIn)
        assertFalse(car.isCharging)
        assertFalse(car.tripRequested)
        assertEquals(5.0, car.currentChargeKwh)
        assertEquals(10, car.soc)
    }

    @Test
    fun `plugIn collega e unplug scollega interrompendo la ricarica`() {
        car.plugIn()
        assertTrue(car.isPluggedIn)
        car.charge(5.0, 1.0)
        assertTrue(car.isCharging)

        car.unplug()

        assertFalse(car.isPluggedIn)
        assertFalse(car.isCharging)
    }

    @Test
    fun `charge con auto scollegata non fa nulla`() {
        car.charge(5.0, 1.0)

        assertEquals(5.0, car.currentChargeKwh)
        assertFalse(car.isCharging)
    }

    @Test
    fun `charge aggiunge potenza per tempo`() {
        car.plugIn()

        car.charge(6.0, 0.5)

        assertEquals(8.0, car.currentChargeKwh, 1e-9)
        assertTrue(car.isCharging)
    }

    @Test
    fun `charge limita la potenza al massimo del caricatore`() {
        car.plugIn()

        car.charge(100.0, 1.0)

        assertEquals(5.0 + 7.4, car.currentChargeKwh, 1e-9)
    }

    @Test
    fun `charge non supera la capacita della batteria`() {
        car.plugIn()

        repeat(20) { car.charge(7.4, 1.0) }

        assertEquals(50.0, car.currentChargeKwh, 1e-9)
        assertEquals(100, car.soc)
    }

    @Test
    fun `drive con auto collegata non consuma energia`() {
        car.plugIn()

        repeat(20) { car.drive() }

        assertEquals(5.0, car.currentChargeKwh)
    }

    @Test
    fun `drive con auto scollegata consuma almeno 1 kWh senza andare sotto zero`() {
        repeat(100) {
            val c = CarImpl(50.0)
            c.drive()
            assertTrue(c.currentChargeKwh >= 0.0, "Carica negativa: ${c.currentChargeKwh}")
            assertTrue(c.currentChargeKwh <= 4.0 + 1e-9, "Consumo < 1 kWh: ${c.currentChargeKwh}")
        }
    }

    @Test
    fun `drive ripetuto porta la carica a zero ma mai sotto`() {
        repeat(50) { car.drive() }

        assertEquals(0.0, car.currentChargeKwh)
        assertEquals(0, car.soc)
    }

    @Test
    fun `requestTrip e clearTripRequest cambiano solo il flag`() {
        car.plugIn()
        car.requestTrip()
        assertTrue(car.tripRequested)
        assertTrue(car.isPluggedIn)
        assertEquals(5.0, car.currentChargeKwh)

        car.clearTripRequest()
        assertFalse(car.tripRequested)
    }
}
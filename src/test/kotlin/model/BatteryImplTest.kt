package model

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BatteryImplTest {

    private lateinit var battery: BatteryImpl
    private val capacity = 10.0
    private val initialCharge = 5.0

    @BeforeTest
    fun setUp() {
        battery = BatteryImpl(
            capacityKw = capacity,
            initialChargeKw = initialCharge
        )
    }


    @Test
    fun `charge aumenta la carica corrente e aggiorna il SoC`() {
        battery.charge(2.5)
        assertEquals(7.5, battery.currentChargeKw, "La carica deve salire a 7.5 kW")
        assertEquals(75, battery.soc, "Il SoC deve salire al 75%")
    }

    @Test
    fun `charge si ferma alla capacita massima senza andare in overflow`() {
        battery.charge(20.0)

        assertEquals(capacity, battery.currentChargeKw, "La carica non deve mai superare la capacità fisica")
        assertEquals(100, battery.soc, "Il SoC deve bloccarsi al 100%")
    }

    @Test
    fun `discharge riduce la carica corrente e aggiorna il SoC`() {
        battery.discharge(3.0)

        assertEquals(2.0, battery.currentChargeKw, "La carica deve scendere a 2.0 kW")
        assertEquals(20, battery.soc, "Il SoC deve scendere al 20%")
    }

    @Test
    fun `discharge si ferma a zero senza andare in valori negativi`() {
        battery.discharge(15.0)

        assertEquals(0.0, battery.currentChargeKw, "La carica non deve mai scendere sotto lo 0.0")
        assertEquals(0, battery.soc, "Il SoC minimo deve restare 0%")
    }

    @Test
    fun `charge con valore zero non modifica lo stato`() {
        battery.charge(0.0)
        assertEquals(initialCharge, battery.currentChargeKw, "Una charge(0.0) non deve alterare la carica")
        assertEquals(50, battery.soc)
    }

    @Test
    fun `discharge con valore zero non modifica lo stato`() {
        battery.discharge(0.0)
        assertEquals(initialCharge, battery.currentChargeKw, "Una discharge(0.0) non deve alterare la carica")
        assertEquals(50, battery.soc)
    }

    @Test
    fun `discharge esatto porta la carica esattamente a zero`() {
        battery.discharge(initialCharge)

        assertEquals(0.0, battery.currentChargeKw, "Scaricare esattamente la carica disponibile deve azzerarla")
        assertEquals(0, battery.soc)
    }

    @Test
    fun `cariche successive si accumulano correttamente fino al limite`() {
        battery.charge(2.0)
        battery.charge(2.0)
        assertEquals(9.0, battery.currentChargeKw, "5.0 + 2.0 + 2.0 = 9.0 kW")

        battery.charge(5.0)
        assertEquals(capacity, battery.currentChargeKw, "Deve fermarsi al massimo di 10 kW anche con cariche successive")
        assertEquals(100, battery.soc)
    }

    @Test
    fun `charge e discharge alternate si compensano correttamente`() {
        battery.charge(3.0)
        battery.discharge(3.0)
        assertEquals(initialCharge, battery.currentChargeKw, "Charge e discharge della stessa quantità devono annullarsi")
        assertEquals(50, battery.soc)
    }
}
package model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PanelImplTest {

    private val maxPower = 6.0
    private val runs = 300

    @Test
    fun `test stato iniziale pannelli puliti con efficienza di default`() {
        val panel = PanelImpl(maxPowerKw = maxPower)

        assertTrue(panel.isClean)
        assertEquals(1.0, panel.efficiency)
        assertEquals(maxPower, panel.maxPowerKw)
    }

    @Test
    fun `test produzione con meteo pieno resta in 1_0 e maxPower`() {
        val panel = PanelImpl(maxPower)

        repeat(runs) {
            val p = panel.producePower(1.0)
            assertTrue(p >= 1.0 && p < maxPower, "Produzione fuori range: $p")
        }
    }

    @Test
    fun `test produzione con fattore meteo zero e' sempre zero`() {
        val panel = PanelImpl(maxPower)

        repeat(runs) { assertEquals(0.0, panel.producePower(0.0)) }
    }

    @Test
    fun `test produzione scala con il fattore meteo`() {
        val panel = PanelImpl(maxPower)

        repeat(runs) {
            val p = panel.producePower(0.5)
            assertTrue(p >= 0.5 && p < maxPower * 0.5, "Produzione fuori range con fattore 0.5: $p")
        }
    }

    @Test
    fun `test pannelli sporchi producono al massimo l'80 percento`() {
        val panel = PanelImpl(maxPower)
        panel.isClean = false

        repeat(runs) {
            val p = panel.producePower(1.0)
            assertTrue(p >= 0.8 && p < maxPower * 0.8, "Produzione sporca fuori range: $p")
        }
    }

    @Test
    fun `test efficienza ridotta riduce il limite di produzione`() {
        val panel = PanelImpl(maxPower, initialEfficiency = 0.5)

        repeat(runs) {
            val p = panel.producePower(1.0)
            assertTrue(p >= 0.5 && p < maxPower * 0.5, "Produzione con efficienza 0.5 fuori range: $p")
        }
    }

    @Test
    fun `test efficienza zero azzera la produzione`() {
        val panel = PanelImpl(maxPower, initialEfficiency = 0.0)

        assertEquals(0.0, panel.producePower(1.0))
    }

    @Test
    fun `test simulateWear su pannelli sporchi non li pulisce mai`() {
        val panel = PanelImpl(maxPower)
        panel.isClean = false

        repeat(1000) { panel.simulateWear() }

        assertFalse(panel.isClean, "Non esiste pulizia automatica")
    }

    @Test
    fun `test simulateWear prima o poi sporca i pannelli`() {
        val panel = PanelImpl(maxPower)

        // Probabilita' 3% a tick: restare puliti per 2000 tick ha probabilita' ~1e-26.
        repeat(2000) { panel.simulateWear() }

        assertFalse(panel.isClean)
    }

    @Test
    fun `test simulateWear non sporca quasi mai in un solo tick`() {
        // Su 400 pannelli indipendenti, in un tick se ne sporcano circa il 3% (12).
        // Soglia larga (< 60) per evitare test instabili.
        val dirty = (1..400).count {
            val p = PanelImpl(maxPower)
            p.simulateWear()
            !p.isClean
        }

        assertTrue(dirty < 60, "Troppi pannelli sporcati in un tick: $dirty/400")
    }
}
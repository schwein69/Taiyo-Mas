package model

import kotlin.test.Test
import kotlin.test.assertEquals

class WeatherImplTest {

    @Test
    fun `lo stato iniziale e' SUNNY`() {
        assertEquals(WeatherStatus.SUNNY, WeatherImpl().status)
    }

    @Test
    fun `lo stato puo' essere impostato su ogni valore`() {
        val weather = WeatherImpl()

        WeatherStatus.entries.forEach {
            weather.status = it
            assertEquals(it, weather.status)
        }
    }

    @Test
    fun `impostare lo stesso stato due volte lo mantiene`() {
        val weather = WeatherImpl()

        weather.status = WeatherStatus.RAINY
        weather.status = WeatherStatus.RAINY

        assertEquals(WeatherStatus.RAINY, weather.status)
    }

    @Test
    fun `le istanze non condividono lo stato`() {
        val a = WeatherImpl()
        val b = WeatherImpl()

        a.status = WeatherStatus.NIGHT

        assertEquals(WeatherStatus.SUNNY, b.status)
    }

    @Test
    fun `Enum contiene i quattro stati supportati`() {
        assertEquals(
            setOf("SUNNY", "NIGHT", "FOGGY", "RAINY"),
            WeatherStatus.entries.map { it.name }.toSet()
        )
    }
}
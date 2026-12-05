package model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/**
 * Photovoltaic panels with random output and probabilistic dirt build-up.
 *
 * @property maxPowerKw nominal maximum output (kW).
 * @param initialEfficiency starting efficiency multiplier (1.0 = full).
 */
class PanelImpl(
    override val maxPowerKw: Double,
    initialEfficiency: Double = 1.00
) : Panel {

    companion object {
        /** Chance per tick that clean panels become dirty; there is no automatic cleaning. */
        private const val DIRT_CHANCE_PER_TICK = 0.03
    }

    /** Efficiency multiplier applied to the output. */
    override var efficiency: Double by mutableStateOf(initialEfficiency)

    /** False when dirty; dirty panels produce 80% of the normal output. */
    override var isClean: Boolean by mutableStateOf(true)

    /** Random base output in [1, maxPowerKw) kW times weather factor, efficiency and dirt factor. */
    override fun producePower(weatherEfficiencyFactor: Double): Double {
        val dirtFactor = if (isClean) 1.0 else 0.8
        return Random.nextDouble(1.0, maxPowerKw) * weatherEfficiencyFactor * efficiency * dirtFactor
    }

    /** Clean panels become dirty with probability [DIRT_CHANCE_PER_TICK]; dirty ones stay dirty. */
    override fun simulateWear() {
        if (isClean && Random.nextDouble() < DIRT_CHANCE_PER_TICK) {
            isClean = false
        }
    }
}
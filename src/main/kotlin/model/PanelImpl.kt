package model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

class PanelImpl(
    override val maxPowerKw: Double,
    initialEfficiency: Double = 1.00
) : Panel {

    companion object {
        // Probabilità che i pannelli si sporchino in un singolo tick,
        // se attualmente puliti. Una volta sporchi restano tali finché
        // non intervengono manualmente (nessuna pulizia automatica).
        private const val DIRT_CHANCE_PER_TICK = 0.03
    }

    override var efficiency: Double by mutableStateOf(initialEfficiency)

    override var isClean: Boolean by mutableStateOf(true)

    override fun producePower(weatherEfficiencyFactor: Double): Double {
        val dirtFactor = if (isClean) 1.0 else 0.8
        return Random.nextDouble(1.0, maxPowerKw) * weatherEfficiencyFactor * efficiency * dirtFactor
    }

    override fun simulateWear() {
        if (isClean && Random.nextDouble() < DIRT_CHANCE_PER_TICK) {
            isClean = false
        }
    }
}
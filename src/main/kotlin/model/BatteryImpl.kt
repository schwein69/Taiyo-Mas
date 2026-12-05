package model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Simple battery model whose charge is always kept within [0, capacityKw].
 *
 * @property capacityKw maximum storage capacity.
 * @param initialChargeKw starting charge.
 */
class BatteryImpl(
    override val capacityKw: Double,
    initialChargeKw: Double
) : Battery {

    /** Energy currently stored; changes only through [charge] and [discharge]. */
    override var currentChargeKw: Double by mutableStateOf(initialChargeKw)
        private set

    /** Truncated integer percentage of [capacityKw]. */
    override val soc: Int
        get() = ((currentChargeKw / capacityKw) * 100).toInt()

    /** Subtracts [amountKw], clamping the charge at 0. */
    override fun discharge(amountKw: Double) {
        currentChargeKw = (currentChargeKw - amountKw).coerceIn(0.0, capacityKw)
    }

    /** Adds [amountKw], clamping the charge at [capacityKw]. */
    override fun charge(amountKw: Double) {
        currentChargeKw = (currentChargeKw + amountKw).coerceIn(0.0, capacityKw)
    }
}
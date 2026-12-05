package model

/** System-wide operating strategies; each one changes how the EV is funded and how the battery is used. */
enum class Mode {
    /** EV is funded by PV plus the contractual grid power; the battery follows the net flow. */
    BALANCED,

    /** EV is funded by PV plus the battery (max 3 kW); when the battery is empty, by the contractual grid power. */
    ECO,

    /** EV is funded by PV only; panels feed the grid and the battery agent bypasses the battery. */
    SELLING
}
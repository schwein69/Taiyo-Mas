package model

/**
 * Rappresenta le strategie operative a livello di sistema per TAIYO-MAS.
 * Ogni modalità determina un comportamento fisicamente distinto per
 * batteria e ricarica EV.
 */
enum class Mode {
    /** Battery charges/discharges normally based on net flow; EV draws its
     *  charging budget from PV + grid, independently of the battery. */
    BALANCED,

    /** EV charging budget comes only from PV + battery, never the grid
     *  directly. If PV + battery can't cover the house's overall deficit
     *  (battery depleted), the grid steps in passively via the normal
     *  net-flow physics — not as a budget granted to the EV itself. */
    ECO,

    /** Battery bypassed entirely: PV goes straight to loads, excess to
     *  grid. Battery stays still — no charging, no discharging. */
    SELLING
}
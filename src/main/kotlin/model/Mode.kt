package model

/**
 * Rappresenta le strategie operative a livello di sistema per TAIYO-MAS.
 * Ogni modalità determina un comportamento fisicamente distinto per
 * batteria e ricarica EV (vedi TaiyoEnvironment + battery.asl/car.asl).
 */
enum class Mode {
    /** Battery charges/discharges normally based on net flow; EV charges when budget allows. */
    BALANCED,

    /** Battery bypassed : PV goes straight to loads, excess to grid. EV charging unaffected. */
    DIRECT,

    /** Battery is forced to discharge into the grid at maximum rate; EV charging paused. */
    SELLING
}
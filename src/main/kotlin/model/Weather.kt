package model

/** Weather conditions supported by the simulation. */
enum class WeatherStatus {
    SUNNY,
    NIGHT,
    FOGGY,
    RAINY
}

/** Contract for the weather state of the TAIYO-MAS system. */
interface Weather {
    /** Current weather condition. */
    var status: WeatherStatus
}
package model

/**
 * Rappresenta i possibili stati climatici supportati dalla simulazione.
 */
enum class WeatherStatus {
    SUNNY,
    NIGHT,
    FOGGY,
    RAINY
}

/**
 * Interfaccia che definisce il contratto per la gestione dello stato meteo
 * e dei suoi effetti sui componenti del sistema TAIYO-MAS.
 */
interface Weather {
    /** Lo stato climatico corrente del sistema. */
    var status: WeatherStatus
}


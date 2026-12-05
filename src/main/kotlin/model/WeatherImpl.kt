package model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Observable weather state; starts SUNNY. */
class WeatherImpl : Weather {
    /** Current condition; changes trigger Compose recomposition. */
    override var status: WeatherStatus by mutableStateOf(WeatherStatus.SUNNY)
}
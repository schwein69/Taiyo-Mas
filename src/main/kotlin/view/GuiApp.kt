package view

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import interfaces.Taiyo
import model.TaiyoImpl

object GuiApp {
    /** Single model instance read by the dashboard and written by `TaiyoEnvironment`. */
    val sharedModel: Taiyo = TaiyoImpl()

    /** Counter observed by Compose: each increment forces the dashboard to recompose. */
    var triggerUpdate by mutableStateOf(0)
        private set

    /** Signals that the model changed; called by the environment after each successful action. */
    fun notifyModelChanged() {
        triggerUpdate++
    }
}

/** Starts the Jason MAS on a background thread, then opens the dashboard window. */
fun main() = application {
    Thread {
        try {
            jason.infra.centralised.RunCentralisedMAS.main(arrayOf("taiyo_simulation.mas2j"))
        } catch (e: Exception) {
            System.err.println("Errore avvio MAS: ${e.message}")
        }
    }.start()

    Window(
        onCloseRequest = ::exitApplication,
        title = "TAIYO-MAS Smart Home Dashboard",
        state = WindowState(size = DpSize(1100.dp, 820.dp))
    ) {
        TaiyoDashboard()
    }
}
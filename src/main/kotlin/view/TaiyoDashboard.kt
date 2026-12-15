package view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun TaiyoDashboard() {
    // Reading the counter makes this composable recompose after every model update.
    @Suppress("UNUSED_VARIABLE")
    val updateCount = GuiApp.triggerUpdate
    val model = GuiApp.sharedModel

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = EcoColors.Background) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Yellow band, same as the top of the presentation slides.
                Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(EcoColors.Yellow))

                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HeaderBar(model)
                    EnergyFlowDiagram(model, Modifier.weight(1f))
                    TotalsBar(model)
                }
            }
        }
    }
}
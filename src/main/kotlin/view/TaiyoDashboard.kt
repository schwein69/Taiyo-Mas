package view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HeaderBar(model)
                    KpiRow(model)

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            PanelsCard(model)
                            BatteryCard(model)
                            CarCard(model)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HouseGridCard(model)
                            SystemStatusCard(model)
                        }
                    }
                }
            }
        }
    }
}
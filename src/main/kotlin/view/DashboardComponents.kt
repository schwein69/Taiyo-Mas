package view

import androidx.compose.foundation.layout.*
import androidx.compose.material.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import interfaces.Taiyo
import model.Mode
import kotlin.math.abs

// Shows current solar production and whether the panels need cleaning.
@Composable
fun PanelsCard(model: Taiyo) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = 4.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Pannelli Solari", fontWeight = FontWeight.Bold)
            Text("Produzione attuale: ${String.format("%.2f", model.currentPvFlow)} kW")
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (model.panels.isClean) "Stato: Puliti" else "Stato: Sporchi (-20% efficienza)",
                color = if (model.panels.isClean) Color(0xFF4CAF50) else Color(0xFFFF9800)
            )
        }
    }
}

// Shows the home battery's state of charge and current flow.
@Composable
fun BatteryCard(model: Taiyo) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = 4.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Accumulo (Batteria)", fontWeight = FontWeight.Bold)
            Text("SoC: ${model.battery.soc}% (${String.format("%.2f", model.battery.currentChargeKw)} kWh)")
            LinearProgressIndicator(
                progress = model.battery.soc / 100f,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
            Text("Flusso: ${String.format("%.2f", model.currentBatteryFlow)} kW")
        }
    }
}

// Shows the EV's plug/charging status and state of charge.
@Composable
fun CarCard(model: Taiyo) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = 4.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Auto Elettrica (EV)", fontWeight = FontWeight.Bold)
            Text("stato: ${if (model.car.isPluggedIn) "Collegata" else "In viaggio / Scollegata"}")
            Text("In Ricarica: ${if (model.car.isCharging) "SÌ" else "NO"}")
            Spacer(modifier = Modifier.height(8.dp))
            Text("SoC: ${model.car.soc}% (${String.format("%.2f", model.car.currentChargeKwh)} kWh su ${String.format("%.1f", model.car.batteryCapacityKwh)} kWh)")
            LinearProgressIndicator(
                progress = model.car.soc / 100f,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
        }
    }
}

// Shows house consumption, grid import/export, and running totals.
@Composable
fun HouseGridCard(model: Taiyo) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = 4.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Casa & Rete", fontWeight = FontWeight.Bold)
            Text("Consumo Casa (istantaneo): ${String.format("%.2f", model.house.currentConsumptionKw)} kW")
            Spacer(modifier = Modifier.height(12.dp))
            Text("Flusso di Rete Attuale:", fontWeight = FontWeight.SemiBold)
            if (model.currentGridFlow < 0.0) {
                Text("↓ Prelevando da Rete: ${String.format("%.2f", abs(model.currentGridFlow))} kW", color = Color.Red)
            } else if (model.currentGridFlow > 0.0) {
                Text("↑ Immettendo in Rete: ${String.format("%.2f", model.currentGridFlow)} kW", color = Color(0xFF4CAF50))
            } else {
                Text("Equilibrio perfetto (0.00 kW)", color = Color.Gray)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Contatori Energia (Totale):", fontWeight = FontWeight.SemiBold)
            Text("Energia Acquistata: ${String.format("%.2f", model.totalGridPurchased)} kWh", color = Color.Red)
            Text("Energia Venduta: ${String.format("%.2f", model.totalGridInjected)} kWh", color = Color(0xFF4CAF50))
            Spacer(modifier = Modifier.height(12.dp))
            val gridStatus = if (model.house.isBlackout) "BLACKOUT" else "Connessa"
            Text("Stato Rete Esterna: $gridStatus", color = if (model.house.isBlackout) Color.Red else Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

// Read-only summary of everything the system decided on its own this
// tick: weather, blackout status, and the current operating mode.
// There is nothing to click here — see house_grid.asl for how the mode
// itself gets picked (STRIPS planning) and TaiyoEnvironment's autopilot
// for weather/car/blackout events.
@Composable
fun SystemStatusCard(model: Taiyo) {
    Card(modifier = Modifier.fillMaxWidth(), elevation = 4.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Stato Autonomo del Sistema", fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            Text("Meteo attuale: ${model.weather.status.name}")

            Spacer(modifier = Modifier.height(4.dp))
            val blackoutStatus = if (model.house.isBlackout) "BLACKOUT in corso" else "Rete stabile"
            Text(blackoutStatus, color = if (model.house.isBlackout) Color.Red else Color(0xFF4CAF50))

            Spacer(modifier = Modifier.height(4.dp))
            val modeLabel = when (model.mode) {
                Mode.BALANCED -> "BALANCED"
                Mode.ECO -> "ECO"
                Mode.SELLING -> "SELLING"
            }
            Text("Modalità operativa: $modeLabel", fontWeight = FontWeight.SemiBold)
        }
    }
}
package view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import interfaces.Taiyo
import model.Mode
import kotlin.math.abs

/** Eco palette shared with the project presentation. */
object EcoColors {
    val Background = Color(0xFFEEF8FD)
    val Card = Color.White
    val Ink = Color(0xFF1F3D36)
    val Muted = Color(0xFF5B7A72)
    val Azure = Color(0xFF0B6FB5)
    val Green = Color(0xFF1F7A4D)
    val GreenSoft = Color(0xFFDDF1E5)
    val Yellow = Color(0xFFFFD23F)
    val YellowDark = Color(0xFF8A6400)
    val Alert = Color(0xFFB3372B)
    val Line = Color(0xFFCFE3EE)
}

private fun kw(v: Double) = String.format("%.2f kW", v)

/** White rounded card with a coloured title and a thin accent border. */
@Composable
fun EcoCard(
    title: String,
    accent: Color = EcoColors.Azure,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = EcoColors.Card,
        border = BorderStroke(1.5.dp, EcoColors.Line),
        elevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(title, color = accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

/** Small rounded label used for modes and statuses. */
@Composable
fun Pill(text: String, background: Color, textColor: Color) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(50)).background(background)
            .padding(horizontal = 14.dp, vertical = 5.dp)
    ) {
        Text(text, color = textColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

/** Large number with a caption, used in the top KPI row. */
@Composable
fun KpiTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        backgroundColor = EcoColors.Card,
        border = BorderStroke(1.5.dp, EcoColors.Line),
        elevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(label, color = EcoColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(value, color = accent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Label on the left, value on the right. */
@Composable
private fun InfoRow(label: String, value: String, valueColor: Color = EcoColors.Ink) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = EcoColors.Muted, fontSize = 15.sp)
        Text(value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Progress bar with the eco colours. */
@Composable
private fun Bar(progress: Float, color: Color) {
    LinearProgressIndicator(
        progress = progress.coerceIn(0f, 1f),
        color = color,
        backgroundColor = EcoColors.Line,
        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).padding(vertical = 0.dp)
    )
}

/** Header: title, tick and the three status pills (mode, grid, weather). */
@Composable
fun HeaderBar(model: Taiyo) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text("TAIYO-MAS", color = EcoColors.Azure, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Text(
                "Smart home · Tick ${model.timeStep}",
                color = EcoColors.Muted, fontSize = 15.sp, fontFamily = FontFamily.Monospace
            )
        }
        val (modeBg, modeFg) = when (model.mode) {
            Mode.BALANCED -> EcoColors.Azure to Color.White
            Mode.ECO -> EcoColors.Green to Color.White
            Mode.SELLING -> EcoColors.Yellow to EcoColors.YellowDark
        }
        Pill("MODE ${model.mode.name}", modeBg, modeFg)
        Spacer(Modifier.width(10.dp))
        if (model.house.isBlackout) Pill("BLACKOUT", EcoColors.Alert, Color.White)
        else Pill("GRID OK", EcoColors.GreenSoft, EcoColors.Green)
        Spacer(Modifier.width(10.dp))
        Pill(model.weather.status.name, Color(0xFFD8ECF8), EcoColors.Azure)
    }
}

/** Top row with the four instantaneous power flows. */
@Composable
fun KpiRow(model: Taiyo) {
    val grid = model.currentGridFlow
    val gridLabel = if (grid < 0.0) "Rete (prelievo)" else if (grid > 0.0) "Rete (immissione)" else "Rete"
    val gridColor = if (grid < 0.0) EcoColors.Alert else EcoColors.Green
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
        KpiTile("Fotovoltaico", kw(model.currentPvFlow), EcoColors.YellowDark, Modifier.weight(1f))
        KpiTile("Consumo casa", kw(model.house.currentConsumptionKw), EcoColors.Ink, Modifier.weight(1f))
        KpiTile(gridLabel, kw(abs(grid)), gridColor, Modifier.weight(1f))
        KpiTile("Batteria", String.format("%+.2f kW", model.currentBatteryFlow), EcoColors.Azure, Modifier.weight(1f))
    }
}

// Shows current solar production and whether the panels need cleaning.
@Composable
fun PanelsCard(model: Taiyo) {
    EcoCard("Pannelli solari", EcoColors.YellowDark) {
        InfoRow("Produzione", kw(model.currentPvFlow))
        if (model.panels.isClean) {
            InfoRow("Stato", "Puliti", EcoColors.Green)
        } else {
            InfoRow("Stato", "Sporchi (-20% efficienza)", EcoColors.YellowDark)
        }
    }
}

// Shows the home battery's state of charge and current flow.
@Composable
fun BatteryCard(model: Taiyo) {
    EcoCard("Accumulo (batteria)", EcoColors.Azure) {
        InfoRow("SoC", "${model.battery.soc}% · ${String.format("%.2f", model.battery.currentChargeKw)} kWh")
        Spacer(Modifier.height(6.dp))
        Bar(model.battery.soc / 100f, EcoColors.Azure)
        Spacer(Modifier.height(8.dp))
        val flow = model.currentBatteryFlow
        val label = if (flow > 0.1) "In carica" else if (flow < -0.1) "In scarica" else "Fermo"
        InfoRow("Flusso", "$label · ${kw(abs(flow))}")
    }
}

// Shows the EV's plug/charging status and state of charge.
@Composable
fun CarCard(model: Taiyo) {
    EcoCard("Auto elettrica (EV)", EcoColors.Green) {
        InfoRow("Stato", if (model.car.isPluggedIn) "Collegata" else "In viaggio / scollegata")
        InfoRow(
            "In ricarica", if (model.car.isCharging) "SÌ" else "NO",
            if (model.car.isCharging) EcoColors.Green else EcoColors.Muted
        )
        Spacer(Modifier.height(6.dp))
        InfoRow(
            "SoC",
            "${model.car.soc}% · ${String.format("%.1f", model.car.currentChargeKwh)} / " +
                    "${String.format("%.1f", model.car.batteryCapacityKwh)} kWh"
        )
        Spacer(Modifier.height(6.dp))
        Bar(model.car.soc / 100f, if (model.car.soc < 15) EcoColors.Alert else EcoColors.Green)
    }
}

// Shows grid import/export and the running energy totals.
@Composable
fun HouseGridCard(model: Taiyo) {
    EcoCard("Casa e rete", EcoColors.Azure) {
        val grid = model.currentGridFlow
        when {
            grid < 0.0 -> InfoRow("Flusso di rete", "↓ prelievo ${kw(abs(grid))}", EcoColors.Alert)
            grid > 0.0 -> InfoRow("Flusso di rete", "↑ immissione ${kw(grid)}", EcoColors.Green)
            else -> InfoRow("Flusso di rete", "equilibrio (0.00 kW)", EcoColors.Muted)
        }
        Spacer(Modifier.height(8.dp))
        Text("Contatori energia", color = EcoColors.Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        InfoRow("Acquistata", "${String.format("%.2f", model.totalGridPurchased)} kWh", EcoColors.Alert)
        InfoRow("Venduta", "${String.format("%.2f", model.totalGridInjected)} kWh", EcoColors.Green)
    }
}

// Shows weather, grid state and the operating mode chosen by the house_grid agent.
@Composable
fun SystemStatusCard(model: Taiyo) {
    EcoCard("Stato autonomo del sistema", EcoColors.Green) {
        InfoRow("Meteo", model.weather.status.name)
        if (model.house.isBlackout) {
            InfoRow("Rete", "BLACKOUT in corso", EcoColors.Alert)
        } else {
            InfoRow("Rete", "Stabile", EcoColors.Green)
        }
        InfoRow("Modalità operativa", model.mode.name, EcoColors.Azure)
    }
}
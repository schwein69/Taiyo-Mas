package view

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import interfaces.Taiyo

private val BLOCK_W = 236.dp
private val BLOCK_H = 132.dp
private val LABEL_W = 92.dp
private val LABEL_H = 28.dp
private const val MIN_KW = 0.05
private val PvColor = Color(0xFFF2B705)

/** One block per agent, positioned as a fraction of the diagram area. */
private enum class Node(val title: String, val agent: String, val fx: Float, val fy: Float) {
    WEATHER("Meteo", "weather", 0.14f, 0.15f),
    PANELS("Pannelli", "panels", 0.50f, 0.15f),
    BATTERY("Batteria", "battery", 0.14f, 0.50f),
    HOUSE("Casa", "house_grid", 0.50f, 0.50f),
    GRID("Rete", "grid", 0.86f, 0.50f),
    CAR("Auto", "car", 0.50f, 0.86f)
}

/** Fixed links, drawn faintly even when nothing flows. */
private val Links = listOf(
    Node.WEATHER to Node.PANELS, Node.PANELS to Node.HOUSE, Node.BATTERY to Node.HOUSE,
    Node.GRID to Node.HOUSE, Node.CAR to Node.HOUSE
)

private class Flow(val from: Node, val to: Node, val kw: Double, val color: Color)

private fun flow(from: Node, to: Node, kw: Double, color: Color) =
    if (kw > MIN_KW) Flow(from, to, kw, color) else null

/** Active flows. Sign conventions: battery + = charging, grid + = injection, - = import. */
private fun activeFlows(m: Taiyo) = listOfNotNull(
    flow(Node.PANELS, Node.HOUSE, m.currentPvFlow, PvColor),
    flow(Node.HOUSE, Node.BATTERY, m.currentBatteryFlow, EcoColors.Azure),
    flow(Node.BATTERY, Node.HOUSE, -m.currentBatteryFlow, EcoColors.Azure),
    flow(Node.HOUSE, Node.GRID, m.currentGridFlow, EcoColors.Green),
    flow(Node.GRID, Node.HOUSE, -m.currentGridFlow, EcoColors.Alert),
    flow(Node.HOUSE, Node.CAR, if (m.car.isCharging) m.house.evChargerKw else 0.0, EcoColors.Green)
)

/** What a block shows. */
private class Info(
    val value: String,
    val detail: String,
    val accent: Color,
    val valueColor: Color = EcoColors.Ink,
    val detailColor: Color = EcoColors.Muted,
    val progress: Float? = null,
    val barColor: Color = accent
)

private fun kw(value: Double) = String.format("%.2f kW", value)

private fun alertIf(condition: Boolean, normal: Color) = if (condition) EcoColors.Alert else normal

private fun info(node: Node, m: Taiyo): Info = when (node) {
    Node.WEATHER -> Info(m.weather.status.name, "Cambia ogni 3 secondi", EcoColors.Azure, valueColor = EcoColors.Azure)
    Node.PANELS -> Info(
        kw(m.currentPvFlow), if (m.panels.isClean) "Puliti" else "Sporchi, -20%", PvColor,
        valueColor = EcoColors.YellowDark
    )
    Node.BATTERY -> Info(
        "${m.battery.soc}%",
        when {
            m.currentBatteryFlow > MIN_KW -> "In carica"
            m.currentBatteryFlow < -MIN_KW -> "In scarica"
            else -> "Ferma"
        },
        EcoColors.Azure, progress = m.battery.soc / 100f, barColor = alertIf(m.battery.soc < 20, EcoColors.Azure)
    )
    Node.HOUSE -> Info(
        kw(m.house.currentConsumptionKw),
        "${m.mode.name} · " + when {
            m.house.isBlackout -> "BLACKOUT"
            !m.house.isGridConnected -> "Isola"
            m.house.areLoadsDisconnected -> "Carichi staccati"
            else -> "Carichi connessi"
        },
        EcoColors.Green, detailColor = alertIf(m.house.isBlackout, EcoColors.Muted)
    )
    Node.GRID -> Info(
        if (m.house.isBlackout) "BLACKOUT" else "Connessa",
        when {
            m.currentGridFlow < -MIN_KW -> "Prelievo ${kw(-m.currentGridFlow)}"
            m.currentGridFlow > MIN_KW -> "Immissione ${kw(m.currentGridFlow)}"
            else -> "In equilibrio"
        },
        alertIf(m.house.isBlackout, EcoColors.Green), valueColor = alertIf(m.house.isBlackout, EcoColors.Green)
    )
    Node.CAR -> Info(
        "${m.car.soc}%",
        when {
            !m.car.isPluggedIn -> "In viaggio / scollegata"
            m.car.isCharging -> "Collegata, in ricarica"
            else -> "Collegata, ferma"
        },
        EcoColors.Green, progress = m.car.soc / 100f, barColor = alertIf(m.car.soc < 15, EcoColors.Green)
    )
}

/** Line plus 4 dots moving from source to target; thickness grows with kW. */
private fun DrawScope.drawFlow(from: Offset, to: Offset, flow: Flow, phase: Float) {
    val width = (3 + flow.kw.toFloat()).coerceAtMost(10f).dp.toPx()
    drawLine(flow.color.copy(alpha = 0.35f), from, to, width)
    repeat(4) { i ->
        drawCircle(flow.color, width, lerp(from, to, (phase + i / 4f) % 1f))
    }
}

/** Real-time energy-flow diagram: one block per agent, animated arrows for the power flows. */
@Composable
fun EnergyFlowDiagram(model: Taiyo, modifier: Modifier = Modifier) {
    val flows = activeFlows(model)
    val phase by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing))
    )

    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Box of size (w, h) centred on a point given as a fraction of the area.
        fun place(fx: Float, fy: Float, w: Dp, h: Dp) = Modifier.offset(maxWidth * fx - w / 2, maxHeight * fy - h / 2)
        fun between(a: Node, b: Node) = place((a.fx + b.fx) / 2, (a.fy + b.fy) / 2, LABEL_W, LABEL_H)

        Canvas(Modifier.fillMaxSize()) {
            fun pos(n: Node) = Offset(size.width * n.fx, size.height * n.fy)
            Links.forEach { (a, b) -> drawLine(EcoColors.Line, pos(a), pos(b), 3.dp.toPx(), StrokeCap.Round) }
            flows.forEach { drawFlow(pos(it.from), pos(it.to), it, phase) }
        }

        flows.forEach { Label(kw(it.kw), it.color, between(it.from, it.to)) }
        Label(model.weather.status.name, EcoColors.Muted, between(Node.WEATHER, Node.PANELS))

        Node.entries.forEach { Block(it, info(it, model), place(it.fx, it.fy, BLOCK_W, BLOCK_H)) }
    }
}

/** Small rounded label with a coloured border. */
@Composable
private fun Label(text: String, color: Color, modifier: Modifier) {
    Box(
        modifier.size(LABEL_W, LABEL_H).clip(RoundedCornerShape(50)).background(Color.White)
            .border(1.5.dp, color, RoundedCornerShape(50)),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

/** Agent block: title and agent name, main value, optional bar, detail line. */
@Composable
private fun Block(node: Node, info: Info, modifier: Modifier) {
    Card(
        modifier.size(BLOCK_W, BLOCK_H),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = Color.White,
        border = BorderStroke(2.dp, info.accent),
        elevation = 4.dp
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(node.title, color = info.accent, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                Text(node.agent, color = EcoColors.Muted, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
            }
            Text(info.value, color = info.valueColor, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            info.progress?.let {
                LinearProgressIndicator(
                    progress = it.coerceIn(0f, 1f), color = info.barColor, backgroundColor = EcoColors.Line,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                )
            }
            Text(info.detail, color = info.detailColor, fontSize = 14.sp, maxLines = 2)
        }
    }
}
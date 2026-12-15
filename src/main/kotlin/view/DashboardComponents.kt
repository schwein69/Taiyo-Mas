package view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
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

/** Eco palette shared with the project presentation. */
object EcoColors {
    val Background = Color(0xFFEEF8FD)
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

/** Bottom bar with the cumulative grid energy counters. */
@Composable
fun TotalsBar(model: Taiyo) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Energia dalla rete", color = EcoColors.Muted, fontSize = 14.sp)
        Pill("Acquistata ${String.format("%.2f", model.totalGridPurchased)} kWh", Color(0xFFF6DAD6), EcoColors.Alert)
        Pill("Venduta ${String.format("%.2f", model.totalGridInjected)} kWh", EcoColors.GreenSoft, EcoColors.Green)
    }
}
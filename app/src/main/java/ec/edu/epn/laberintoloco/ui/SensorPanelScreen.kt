package ec.edu.epn.laberintoloco.ui

import android.hardware.Sensor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ec.edu.epn.laberintoloco.sensores.SensorHub
import ec.edu.epn.laberintoloco.ui.theme.Bola
import ec.edu.epn.laberintoloco.ui.theme.Estrella
import ec.edu.epn.laberintoloco.ui.theme.Fondo
import ec.edu.epn.laberintoloco.ui.theme.Meta
import ec.edu.epn.laberintoloco.ui.theme.Tarjeta
import ec.edu.epn.laberintoloco.ui.theme.Texto
import ec.edu.epn.laberintoloco.ui.theme.TextoSuave
import java.util.Locale
import kotlin.math.abs

private fun fmt(v: Float) = String.format(Locale.US, "%.2f", v)

@Composable
fun SensorPanelScreen(sensores: SensorHub, onVolver: () -> Unit) {
    SensorLifecycle(sensores)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onVolver) { Text("‹ Volver") }
            Text("Panel de sensores", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        Text(
            "Los sensores se registran solo mientras esta pantalla o el juego están visibles, y se liberan al salir o al minimizar la app para ahorrar batería.",
            style = MaterialTheme.typography.bodySmall,
            color = TextoSuave,
        )
        Text(
            if (sensores.running) "● Sensores registrados y escuchando" else "○ Sensores liberados",
            color = if (sensores.running) Meta else Bola,
            fontWeight = FontWeight.Bold,
        )

        TarjetaSensor("📱", "Acelerómetro", sensores.accelerometer, "m/s²") {
            val a = sensores.accel
            BarraEje("X", a.x, 20f)
            BarraEje("Y", a.y, 20f)
            BarraEje("Z", a.z, 20f)
            Text("Magnitud ${fmt(a.magnitude)} m/s² (en reposo es cerca de 9.81)", style = MaterialTheme.typography.bodySmall)
            Text("Sacudidas detectadas ${sensores.shakeCount}", color = Estrella, fontWeight = FontWeight.Bold)
        }

        TarjetaSensor("🌀", "Giroscopio", sensores.gyroscope, "rad/s") {
            val g = sensores.gyro
            BarraEje("X", g.x, 8f)
            BarraEje("Y", g.y, 8f)
            BarraEje("Z", g.z, 8f)
            Text("Gira la muñeca rápido (eje Z) para provocar un salto.", style = MaterialTheme.typography.bodySmall)
            Text("Giros rápidos detectados ${sensores.twistCount}", color = Estrella, fontWeight = FontWeight.Bold)
        }

        TarjetaSensor("✋", "Proximidad", sensores.proximity, "cm") { sensor ->
            Indicador(
                activo = sensores.proximityNear,
                textoActivo = "CERCA · algo tapa el sensor",
                textoInactivo = "LEJOS · nada encima",
            )
            if (sensores.proximityCm < 0f) {
                Text(
                    "Todavía no llegan lecturas. En varios Xiaomi este sensor es virtual y solo funciona en llamadas, por eso la app usa también el sensor de luz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSuave,
                )
            } else {
                Text(
                    "Distancia reportada ${fmt(sensores.proximityCm)} cm (rango máximo ${fmt(sensor.maximumRange)} cm)",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        TarjetaSensor("💡", "Luz ambiental", sensores.light, "lux") {
            Indicador(
                activo = sensores.lightCovered,
                textoActivo = "TAPADO · la luz cayó de golpe",
                textoInactivo = "Con luz · nada encima",
            )
            Text(
                "Luz actual ${fmt(sensores.lux)} lux · Referencia ${fmt(sensores.luxBaseline)} lux",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "Se considera tapado cuando la luz baja a menos del 12 % de la referencia. Tapa la zona de la cámara frontal para probarlo.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSuave,
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Tarjeta),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("⏸ Pausa del juego", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Indicador(
                    activo = sensores.isNear,
                    textoActivo = "PANTALLA TAPADA · el juego se pausaría",
                    textoInactivo = "Pantalla libre",
                )
                Text("Veces tapado ${sensores.nearCount}", color = Estrella, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Indicador(activo: Boolean, textoActivo: String, textoInactivo: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (activo) Bola else Meta.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (activo) textoActivo else textoInactivo,
            fontWeight = FontWeight.Bold,
            color = Texto,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TarjetaSensor(
    emoji: String,
    titulo: String,
    sensor: Sensor?,
    unidad: String,
    contenido: @Composable ColumnScope.(Sensor) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Tarjeta),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, fontSize = 24.sp, modifier = Modifier.padding(end = 8.dp))
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (sensor == null) {
                Text("No disponible en este teléfono", color = Bola)
            } else {
                Text("${sensor.name} · ${sensor.vendor}", style = MaterialTheme.typography.bodySmall, color = TextoSuave)
                Text(
                    "Rango ${fmt(sensor.maximumRange)} $unidad · Resolución ${sensor.resolution} · Consumo ${fmt(sensor.power)} mA",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextoSuave,
                )
                contenido(sensor)
            }
        }
    }
}

@Composable
private fun BarraEje(eje: String, valor: Float, maximo: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(eje, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
        Box(
            Modifier
                .weight(1f)
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Fondo)
        ) {
            val fraccion = (valor / maximo).coerceIn(-1f, 1f)
            Canvas(Modifier.fillMaxSize()) {
                val mitad = size.width / 2f
                val ancho = mitad * abs(fraccion)
                val izquierda = if (fraccion >= 0f) mitad else mitad - ancho
                drawRect(
                    color = if (fraccion >= 0f) Meta else Estrella,
                    topLeft = Offset(izquierda, 0f),
                    size = Size(ancho, size.height),
                )
                drawLine(
                    color = TextoSuave,
                    start = Offset(mitad, 0f),
                    end = Offset(mitad, size.height),
                    strokeWidth = 2f,
                )
            }
        }
        Text(
            fmt(valor),
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.End,
            modifier = Modifier.width(70.dp),
        )
    }
}

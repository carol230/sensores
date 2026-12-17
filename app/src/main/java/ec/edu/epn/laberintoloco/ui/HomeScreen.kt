package ec.edu.epn.laberintoloco.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ec.edu.epn.laberintoloco.datos.BestTimes
import ec.edu.epn.laberintoloco.game.Level
import ec.edu.epn.laberintoloco.game.Levels
import ec.edu.epn.laberintoloco.sensores.SensorHub
import ec.edu.epn.laberintoloco.ui.theme.Bola
import ec.edu.epn.laberintoloco.ui.theme.BolaClara
import ec.edu.epn.laberintoloco.ui.theme.BolaOscura
import ec.edu.epn.laberintoloco.ui.theme.Estrella
import ec.edu.epn.laberintoloco.ui.theme.Meta
import ec.edu.epn.laberintoloco.ui.theme.Muro
import ec.edu.epn.laberintoloco.ui.theme.Piso
import ec.edu.epn.laberintoloco.ui.theme.Tarjeta
import ec.edu.epn.laberintoloco.ui.theme.Texto
import ec.edu.epn.laberintoloco.ui.theme.TextoSuave

@Composable
fun HomeScreen(
    sensores: SensorHub,
    tiempos: BestTimes,
    onJugar: (Int) -> Unit,
    onPanel: () -> Unit,
) {
    var ayuda by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        BolitaAnimada()
        Text(
            "Laberinto Loco",
            fontSize = 40.sp,
            fontWeight = FontWeight.Black,
            color = Texto,
        )
        Text(
            "Inclina, gira, tapa y agita tu teléfono para llevar la bolita hasta la meta.",
            textAlign = TextAlign.Center,
            color = TextoSuave,
        )

        Spacer(Modifier.height(4.dp))
        Levels.all.forEachIndexed { i, nivel ->
            TarjetaNivel(numero = i + 1, nivel = nivel, mejor = tiempos.get(i), onClick = { onJugar(i) })
        }

        Spacer(Modifier.height(4.dp))
        Button(onClick = onPanel, modifier = Modifier.fillMaxWidth()) {
            Text("📡  Panel de sensores")
        }
        OutlinedButton(onClick = { ayuda = true }, modifier = Modifier.fillMaxWidth()) {
            Text("¿Cómo se juega?")
        }

        Spacer(Modifier.height(4.dp))
        Text("Sensores de este teléfono", style = MaterialTheme.typography.labelLarge, color = TextoSuave)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Disponible("Acelerómetro", sensores.accelerometer != null, Modifier.weight(1f))
            Disponible("Giroscopio", sensores.gyroscope != null, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Disponible("Proximidad", sensores.proximity != null, Modifier.weight(1f))
            Disponible("Luz", sensores.light != null, Modifier.weight(1f))
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "EPN · Aplicaciones Móviles · Tarea 06",
            style = MaterialTheme.typography.labelSmall,
            color = TextoSuave,
        )
    }

    if (ayuda) {
        AlertDialog(
            onDismissRequest = { ayuda = false },
            confirmButton = { TextButton(onClick = { ayuda = false }) { Text("¡Entendido!") } },
            title = { Text("Cómo se juega") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📱 Inclina el teléfono para mover la bolita (acelerómetro).")
                    Text("🌀 Gira la muñeca rápido, como un volante, para saltar sobre los hoyos (giroscopio).")
                    Text("✋ Tapa la parte de arriba de la pantalla para pausar y oscurecerla (proximidad).")
                    Text("💥 Agita el teléfono con fuerza para reiniciar el nivel (acelerómetro).")
                    Text("⭐ Recoge las estrellas y llega a la meta verde en el menor tiempo.")
                    Text(
                        "Al iniciar cada nivel hay una cuenta regresiva. La posición en que sostengas el teléfono se toma como posición neutra.",
                        color = TextoSuave,
                    )
                }
            },
        )
    }
}

@Composable
private fun TarjetaNivel(numero: Int, nivel: Level, mejor: Float?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Tarjeta)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "$numero",
            fontSize = 28.sp,
            fontWeight = FontWeight.Black,
            color = Estrella,
            modifier = Modifier.padding(end = 16.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(nivel.name, fontWeight = FontWeight.Bold, color = Texto)
            Text(nivel.hint, style = MaterialTheme.typography.bodySmall, color = TextoSuave)
            Text(
                if (mejor != null) "Récord ${formatoTiempo(mejor)}" else "Sin récord todavía",
                style = MaterialTheme.typography.labelMedium,
                color = if (mejor != null) Meta else TextoSuave,
            )
        }
        Text("▶", fontSize = 22.sp, color = Meta)
    }
}

@Composable
private fun Disponible(nombre: String, ok: Boolean, modifier: Modifier = Modifier) {
    Text(
        (if (ok) "✓ " else "✗ ") + nombre,
        style = MaterialTheme.typography.labelSmall,
        color = if (ok) Meta else Bola,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
            .background(Tarjeta, RoundedCornerShape(50))
            .padding(horizontal = 4.dp, vertical = 6.dp),
    )
}

/** Logo animado: una bolita que rueda de lado a lado sobre un muro. */
@Composable
private fun BolitaAnimada() {
    val transicion = rememberInfiniteTransition(label = "bolita")
    val avance by transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "avance",
    )
    Canvas(Modifier.size(width = 200.dp, height = 70.dp)) {
        val alto = size.height
        drawRoundRect(
            color = Piso,
            size = size,
            cornerRadius = CornerRadius(alto * 0.3f),
        )
        drawRoundRect(
            color = Muro,
            topLeft = Offset(alto * 0.2f, alto * 0.72f),
            size = Size(size.width - alto * 0.4f, alto * 0.14f),
            cornerRadius = CornerRadius(alto * 0.07f),
        )
        val radio = alto * 0.22f
        val x = alto * 0.2f + radio + (size.width - alto * 0.4f - radio * 2f) * avance
        val centro = Offset(x, alto * 0.72f - radio)
        drawCircle(color = Color.Black.copy(alpha = 0.3f), radius = radio, center = centro + Offset(4f, 6f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BolaClara, Bola, BolaOscura),
                center = centro - Offset(radio * 0.35f, radio * 0.4f),
                radius = radio * 1.5f,
            ),
            radius = radio,
            center = centro,
        )
    }
}

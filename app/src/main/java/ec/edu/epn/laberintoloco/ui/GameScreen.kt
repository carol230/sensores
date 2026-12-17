package ec.edu.epn.laberintoloco.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ec.edu.epn.laberintoloco.datos.BestTimes
import ec.edu.epn.laberintoloco.game.GameEngine
import ec.edu.epn.laberintoloco.game.GameEvent
import ec.edu.epn.laberintoloco.game.Level
import ec.edu.epn.laberintoloco.game.Levels
import ec.edu.epn.laberintoloco.sensores.Feedback
import ec.edu.epn.laberintoloco.sensores.SensorHub
import ec.edu.epn.laberintoloco.ui.theme.Bola
import ec.edu.epn.laberintoloco.ui.theme.Estrella
import ec.edu.epn.laberintoloco.ui.theme.Meta
import ec.edu.epn.laberintoloco.ui.theme.Tarjeta
import ec.edu.epn.laberintoloco.ui.theme.Texto
import ec.edu.epn.laberintoloco.ui.theme.TextoSuave
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.ceil

private class Resultado(
    val tiempo: Float,
    val estrellas: Int,
    val totalEstrellas: Int,
    val caidas: Int,
    val record: Boolean,
    val mejor: Float?,
)

/** Posición "neutra" del teléfono, se toma al terminar la cuenta regresiva. */
private class Calibracion {
    var x = 0f
    var y = 0f
}

fun formatoTiempo(segundos: Float): String = String.format(Locale.US, "%.2f s", segundos)

@Composable
fun GameScreen(
    nivelIndex: Int,
    sensores: SensorHub,
    feedback: Feedback,
    tiempos: BestTimes,
    onSiguiente: (Int) -> Unit,
    onSalir: () -> Unit,
) {
    SensorLifecycle(sensores)
    MantenerPantallaEncendida()

    val nivel = Levels.all[nivelIndex]
    val esUltimo = nivelIndex == Levels.all.lastIndex
    val engine = remember(nivelIndex) { GameEngine(nivel) }
    val calibracion = remember { Calibracion() }

    var frame by remember { mutableLongStateOf(0L) }
    var cuentaAtras by remember { mutableFloatStateOf(3f) }
    var pausaManual by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<Resultado?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var mensajeId by remember { mutableIntStateOf(0) }

    val tapado = sensores.isNear
    val enPausa = pausaManual || tapado
    val enPausaActual by rememberUpdatedState(enPausa)

    fun avisar(texto: String) {
        mensaje = texto
        mensajeId++
    }

    fun reiniciar() {
        engine.reset()
        resultado = null
        cuentaAtras = 3f
        pausaManual = false
    }

    fun intentarSaltar() {
        if (!enPausaActual && cuentaAtras <= 0f && resultado == null) {
            engine.jump()
        }
    }

    // El mensaje flotante desaparece solo
    LaunchedEffect(mensajeId) {
        if (mensajeId > 0) {
            delay(1500)
            mensaje = null
        }
    }

    // Conexión de los gestos detectados por los sensores con el juego
    DisposableEffect(sensores, engine) {
        sensores.onTwist = { intentarSaltar() }
        sensores.onShake = {
            if (!enPausaActual && resultado == null && cuentaAtras <= 0f) {
                reiniciar()
                avisar("¡Sacudida! Nivel reiniciado")
            }
        }
        sensores.onProximityChanged = { cerca -> if (cerca) feedback.tap() }
        onDispose {
            sensores.onTwist = null
            sensores.onShake = null
            sensores.onProximityChanged = null
        }
    }

    // Bucle del juego, sincronizado con los cuadros de la pantalla
    LaunchedEffect(engine) {
        var ultimo = 0L
        while (true) {
            withFrameNanos { ahora ->
                val dt = if (ultimo == 0L) 0f else ((ahora - ultimo) / 1_000_000_000f).coerceAtMost(0.05f)
                ultimo = ahora
                if (resultado == null && !enPausaActual) {
                    if (cuentaAtras > 0f) {
                        cuentaAtras = (cuentaAtras - dt).coerceAtLeast(0f)
                        if (cuentaAtras == 0f) {
                            calibracion.x = sensores.tiltX.coerceIn(-6f, 6f)
                            calibracion.y = sensores.tiltY.coerceIn(-6f, 6f)
                        }
                    } else {
                        engine.update(dt, sensores.tiltX - calibracion.x, sensores.tiltY - calibracion.y)
                        for (evento in engine.drainEvents()) {
                            when (evento) {
                                is GameEvent.Bump -> feedback.bump(evento.strength)
                                GameEvent.Star -> {
                                    feedback.star()
                                    avisar("+1 estrella")
                                }
                                GameEvent.Fall -> {
                                    feedback.fall()
                                    avisar("¡Al hoyo! Vuelves al inicio")
                                }
                                GameEvent.Jump -> {
                                    feedback.jump()
                                    avisar("¡Salto!")
                                }
                                GameEvent.Win -> {
                                    feedback.win()
                                    val anterior = tiempos.get(nivelIndex)
                                    val record = tiempos.submit(nivelIndex, engine.elapsed)
                                    resultado = Resultado(
                                        tiempo = engine.elapsed,
                                        estrellas = engine.collected.size,
                                        totalEstrellas = nivel.stars.size,
                                        caidas = engine.falls,
                                        record = record,
                                        mejor = if (record) engine.elapsed else anterior,
                                    )
                                }
                            }
                        }
                    }
                }
                frame = ahora
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Marcador superior
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onSalir) { Text("‹ Menú") }
                Marcador(engine = engine, nivel = nivel, nivelIndex = nivelIndex, tick = { frame }, modifier = Modifier.weight(1f))
                TextButton(onClick = { pausaManual = !pausaManual }) {
                    Text(if (pausaManual) "Seguir" else "Pausa")
                }
            }

            // Laberinto
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .pointerInput(sensores.gyroscope == null) {
                        // Respaldo para teléfonos sin giroscopio: doble toque para saltar
                        detectTapGestures(onDoubleTap = {
                            if (sensores.gyroscope == null) intentarSaltar()
                        })
                    }
            ) {
                val t = (frame / 1_000_000L % 1_000_000L) / 1000f
                dibujarJuego(engine, t)
            }

            // Ayudas de control según los sensores disponibles
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pista("📱", "Inclina", sensores.accelerometer != null, Modifier.weight(1f))
                Pista(
                    "🌀",
                    if (sensores.gyroscope != null) "Gira: salta" else "2 toques: salta",
                    true,
                    Modifier.weight(1f),
                )
                Pista("✋", "Tapa: pausa", sensores.canDetectCover, Modifier.weight(1f))
                Pista("💥", "Agita: reinicia", sensores.accelerometer != null, Modifier.weight(1f))
            }
        }

        // Mensaje flotante
        mensaje?.let { texto ->
            Surface(
                color = Tarjeta,
                shape = RoundedCornerShape(50),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp),
            ) {
                Text(
                    texto,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Cuenta regresiva y calibración
        if (cuentaAtras > 0f && resultado == null && !enPausa) {
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "${ceil(cuentaAtras).toInt()}",
                    fontSize = 96.sp,
                    fontWeight = FontWeight.Black,
                    color = Estrella,
                )
                Text(
                    "Sostén el teléfono en tu posición cómoda.\nEsa será tu posición neutra.",
                    textAlign = TextAlign.Center,
                    color = Texto,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                )
            }
        }

        // Pausa (manual o por el sensor de proximidad)
        if (enPausa && resultado == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (tapado) 0.94f else 0.75f))
                    .pointerInput(Unit) { detectTapGestures { } },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (tapado) {
                        Text("✋", fontSize = 64.sp)
                        Text("Modo ahorro", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            (if (sensores.lightCovered && !sensores.proximityNear) "El sensor de luz está tapado." else "El sensor de proximidad está tapado.") +
                                "\nDestapa la parte de arriba de la pantalla para seguir.",
                            textAlign = TextAlign.Center,
                            color = TextoSuave,
                            modifier = Modifier.padding(16.dp),
                        )
                    } else {
                        Text("Pausa", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { pausaManual = false }) { Text("Continuar") }
                        OutlinedButton(onClick = { reiniciar() }) { Text("Reiniciar nivel") }
                        TextButton(onClick = onSalir) { Text("Volver al menú") }
                    }
                }
            }
        }

        // Resultado al llegar a la meta
        resultado?.let { res ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .pointerInput(Unit) { detectTapGestures { } },
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Tarjeta),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(if (esUltimo) "🏆" else "🎉", fontSize = 56.sp)
                        Text(
                            if (esUltimo) "¡Completaste el laberinto!" else "¡Meta!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text("Tiempo ${formatoTiempo(res.tiempo)}", color = Texto)
                        Text("Estrellas ${res.estrellas} de ${res.totalEstrellas}", color = Estrella)
                        Text("Caídas ${res.caidas}", color = TextoSuave)
                        if (res.record) {
                            Text("¡Nuevo récord!", color = Meta, fontWeight = FontWeight.Bold)
                        } else {
                            res.mejor?.let { Text("Récord ${formatoTiempo(it)}", color = TextoSuave) }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (!esUltimo) {
                            Button(onClick = { onSiguiente(nivelIndex + 1) }) { Text("Siguiente nivel") }
                        }
                        OutlinedButton(onClick = { reiniciar() }) { Text("Repetir") }
                        TextButton(onClick = onSalir) { Text("Menú") }
                    }
                }
            }
        }
    }
}

@Composable
private fun Marcador(
    engine: GameEngine,
    nivel: Level,
    nivelIndex: Int,
    tick: () -> Long,
    modifier: Modifier = Modifier,
) {
    tick() // lee el cuadro actual para refrescar el tiempo en pantalla
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "Nivel ${nivelIndex + 1} · ${nivel.name}",
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            "⏱ ${formatoTiempo(engine.elapsed)}   ⭐ ${engine.collected.size}/${nivel.stars.size}   🕳 ${engine.falls}",
            color = TextoSuave,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun Pista(emoji: String, texto: String, activo: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(if (activo) Tarjeta else Bola.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 18.sp)
        Text(
            if (activo) texto else "Sin sensor",
            style = MaterialTheme.typography.labelSmall,
            color = if (activo) Texto else TextoSuave,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

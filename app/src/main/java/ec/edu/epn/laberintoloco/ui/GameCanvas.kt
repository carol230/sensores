package ec.edu.epn.laberintoloco.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import ec.edu.epn.laberintoloco.game.Cell
import ec.edu.epn.laberintoloco.game.GameEngine
import ec.edu.epn.laberintoloco.ui.theme.Bola
import ec.edu.epn.laberintoloco.ui.theme.BolaClara
import ec.edu.epn.laberintoloco.ui.theme.BolaOscura
import ec.edu.epn.laberintoloco.ui.theme.Estrella
import ec.edu.epn.laberintoloco.ui.theme.Fondo
import ec.edu.epn.laberintoloco.ui.theme.Hoyo
import ec.edu.epn.laberintoloco.ui.theme.HoyoBorde
import ec.edu.epn.laberintoloco.ui.theme.Meta
import ec.edu.epn.laberintoloco.ui.theme.Muro
import ec.edu.epn.laberintoloco.ui.theme.MuroSombra
import ec.edu.epn.laberintoloco.ui.theme.Piso
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Dibuja el laberinto, las estrellas y la bolita. t es el tiempo en segundos para animaciones. */
fun DrawScope.dibujarJuego(engine: GameEngine, t: Float) {
    val nivel = engine.level
    val celda = min(size.width / nivel.cols, size.height / nivel.rows)
    val ox = (size.width - celda * nivel.cols) / 2f
    val oy = (size.height - celda * nivel.rows) / 2f
    fun punto(c: Float, r: Float) = Offset(ox + c * celda, oy + r * celda)

    // Piso
    drawRoundRect(
        color = Piso,
        topLeft = Offset(ox, oy),
        size = Size(celda * nivel.cols, celda * nivel.rows),
        cornerRadius = CornerRadius(celda * 0.4f),
    )

    // Casillas
    for (r in 0 until nivel.rows) {
        for (c in 0 until nivel.cols) {
            val izq = ox + c * celda
            val arriba = oy + r * celda
            when (nivel.cellAt(c, r)) {
                Cell.WALL -> {
                    drawRoundRect(
                        color = MuroSombra,
                        topLeft = Offset(izq + celda * 0.03f, arriba + celda * 0.08f),
                        size = Size(celda * 0.94f, celda * 0.9f),
                        cornerRadius = CornerRadius(celda * 0.22f),
                    )
                    drawRoundRect(
                        color = Muro,
                        topLeft = Offset(izq + celda * 0.03f, arriba + celda * 0.02f),
                        size = Size(celda * 0.94f, celda * 0.86f),
                        cornerRadius = CornerRadius(celda * 0.22f),
                    )
                }

                Cell.HOLE -> {
                    val centro = punto(c + 0.5f, r + 0.5f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Hoyo, Hoyo, HoyoBorde),
                            center = centro,
                            radius = celda * 0.42f,
                        ),
                        radius = celda * 0.42f,
                        center = centro,
                    )
                }

                Cell.GOAL -> {
                    val centro = punto(c + 0.5f, r + 0.5f)
                    val pulso = 0.5f + 0.5f * sin(t * 4f)
                    drawCircle(
                        color = Meta.copy(alpha = 0.18f + 0.22f * pulso),
                        radius = celda * (0.40f + 0.08f * pulso),
                        center = centro,
                    )
                    drawCircle(color = Meta, radius = celda * 0.27f, center = centro)
                    drawCircle(color = Fondo, radius = celda * 0.12f, center = centro)
                }

                Cell.FLOOR -> Unit
            }
        }
    }

    // Estrellas
    nivel.stars.forEachIndexed { i, (c, r) ->
        if (i !in engine.collected) {
            dibujarEstrella(punto(c + 0.5f, r + 0.5f), celda * 0.3f, t * 1.5f + i)
        }
    }

    // Bolita
    val radioBase = engine.radius * celda

    if (engine.fallProgress >= 0f) {
        // Animación de caída: se mueve al centro del hoyo y se encoge
        val p = engine.fallProgress.coerceIn(0f, 1f)
        val pos = lerp(
            punto(engine.fallFromX, engine.fallFromY),
            punto(engine.fallX, engine.fallY),
            (p * 3f).coerceAtMost(1f),
        )
        val radio = radioBase * (1f - p)
        if (radio > 0.5f) {
            drawCircle(brush = brochaBola(pos, radio), radius = radio, center = pos, alpha = 1f - 0.5f * p)
        }
        return
    }

    val pos = punto(engine.x, engine.y)
    val salto = if (engine.isJumping) sin(PI.toFloat() * engine.jumpProgress) else 0f
    val radio = radioBase * (1f + 0.45f * salto)
    val sombra = Offset(
        radioBase * 0.25f + celda * 0.35f * salto,
        radioBase * 0.35f + celda * 0.45f * salto,
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.35f - 0.15f * salto),
        radius = radioBase * (1f - 0.2f * salto),
        center = pos + sombra,
    )
    drawCircle(brush = brochaBola(pos, radio), radius = radio, center = pos)
}

private fun brochaBola(pos: Offset, radio: Float) = Brush.radialGradient(
    colors = listOf(BolaClara, Bola, BolaOscura),
    center = pos - Offset(radio * 0.35f, radio * 0.4f),
    radius = radio * 1.5f,
)

private fun DrawScope.dibujarEstrella(centro: Offset, radio: Float, angulo: Float) {
    val path = Path()
    for (k in 0 until 10) {
        val rr = if (k % 2 == 0) radio else radio * 0.45f
        val a = angulo + k * PI.toFloat() / 5f - PI.toFloat() / 2f
        val px = centro.x + rr * cos(a)
        val py = centro.y + rr * sin(a)
        if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawCircle(color = Estrella.copy(alpha = 0.18f), radius = radio * 1.5f, center = centro)
    drawPath(path = path, color = Estrella)
}

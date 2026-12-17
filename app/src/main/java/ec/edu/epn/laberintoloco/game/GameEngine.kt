package ec.edu.epn.laberintoloco.game

import kotlin.math.floor
import kotlin.math.sqrt

/** Eventos que el motor emite para que la interfaz dé sonido, vibración o mensajes. */
sealed interface GameEvent {
    data class Bump(val strength: Float) : GameEvent
    data object Star : GameEvent
    data object Fall : GameEvent
    data object Jump : GameEvent
    data object Win : GameEvent
}

/**
 * Física de la bolita. Las posiciones están en unidades de casilla
 * (la casilla (c, r) ocupa de c a c+1 y de r a r+1).
 * No depende de Android, por eso se puede probar de forma aislada.
 */
class GameEngine(val level: Level) {

    val radius = 0.28f

    var x = 0f
        private set
    var y = 0f
        private set
    private var vx = 0f
    private var vy = 0f

    var elapsed = 0f
        private set
    var falls = 0
        private set
    var finished = false
        private set

    private var jumpTimer = 0f
    private var jumpCooldown = 0f
    private var bumpCooldown = 0f

    /** -1 cuando no está cayendo; de 0 a 1 durante la animación de caída. */
    var fallProgress = -1f
        private set
    var fallX = 0f
        private set
    var fallY = 0f
        private set
    var fallFromX = 0f
        private set
    var fallFromY = 0f
        private set

    val collected = mutableSetOf<Int>()
    private val events = mutableListOf<GameEvent>()

    val isJumping: Boolean get() = jumpTimer > 0f
    val jumpProgress: Float get() = if (jumpTimer > 0f) 1f - jumpTimer / JUMP_TIME else 0f
    val canJump: Boolean get() = jumpCooldown <= 0f && fallProgress < 0f && !finished

    init {
        reset()
    }

    fun reset() {
        placeAtStart()
        elapsed = 0f
        falls = 0
        finished = false
        jumpCooldown = 0f
        bumpCooldown = 0f
        collected.clear()
        events.clear()
    }

    private fun placeAtStart() {
        x = level.startCol + 0.5f
        y = level.startRow + 0.5f
        vx = 0f
        vy = 0f
        jumpTimer = 0f
        fallProgress = -1f
    }

    /** Inicia un salto (lo dispara el giroscopio). Devuelve false si no se pudo. */
    fun jump(): Boolean {
        if (!canJump) return false
        jumpTimer = JUMP_TIME
        jumpCooldown = JUMP_COOLDOWN
        events.add(GameEvent.Jump)
        return true
    }

    fun drainEvents(): List<GameEvent> {
        if (events.isEmpty()) return emptyList()
        val copy = events.toList()
        events.clear()
        return copy
    }

    /**
     * Avanza la simulación.
     * @param tiltX aceleración del eje X del teléfono (m/s²), ya calibrada
     * @param tiltY aceleración del eje Y del teléfono (m/s²), ya calibrada
     */
    fun update(dt: Float, tiltX: Float, tiltY: Float) {
        if (finished || dt <= 0f) return

        if (fallProgress >= 0f) {
            fallProgress += dt / FALL_TIME
            if (fallProgress >= 1f) placeAtStart()
            return
        }

        elapsed += dt
        if (jumpTimer > 0f) jumpTimer = (jumpTimer - dt).coerceAtLeast(0f)
        if (jumpCooldown > 0f) jumpCooldown -= dt
        if (bumpCooldown > 0f) bumpCooldown -= dt

        // Si el lado derecho del teléfono sube, X es positivo y la bolita rueda a la izquierda.
        // Si la parte de arriba sube, Y es positivo y la bolita rueda hacia abajo de la pantalla.
        vx += -tiltX * TILT_GAIN * dt
        vy += tiltY * TILT_GAIN * dt

        val damping = (1f - FRICTION * dt).coerceIn(0f, 1f)
        vx *= damping
        vy *= damping

        val speed = sqrt(vx * vx + vy * vy)
        if (speed > MAX_SPEED) {
            vx = vx / speed * MAX_SPEED
            vy = vy / speed * MAX_SPEED
        }

        val h = dt / SUBSTEPS
        repeat(SUBSTEPS) {
            x += vx * h
            y += vy * h
            resolveWalls()
        }

        checkStars()
        checkHoles()
        checkGoal()
    }

    /** Colisión círculo contra casillas de muro, con rebote. */
    private fun resolveWalls() {
        val c0 = floor(x - radius).toInt()
        val c1 = floor(x + radius).toInt()
        val r0 = floor(y - radius).toInt()
        val r1 = floor(y + radius).toInt()
        for (r in r0..r1) {
            for (c in c0..c1) {
                if (level.cellAt(c, r) != Cell.WALL) continue

                val nearestX = x.coerceIn(c.toFloat(), c + 1f)
                val nearestY = y.coerceIn(r.toFloat(), r + 1f)
                val dx = x - nearestX
                val dy = y - nearestY
                val d = sqrt(dx * dx + dy * dy)
                if (d >= radius) continue

                val nx: Float
                val ny: Float
                if (d < 1e-5f) {
                    // El centro quedó dentro del muro: se empuja en contra de la velocidad.
                    val sp = sqrt(vx * vx + vy * vy)
                    if (sp < 1e-5f) {
                        nx = 0f; ny = -1f
                    } else {
                        nx = -vx / sp; ny = -vy / sp
                    }
                } else {
                    nx = dx / d
                    ny = dy / d
                }
                val penetration = radius - d
                x += nx * penetration
                y += ny * penetration

                val vn = vx * nx + vy * ny
                if (vn < 0f) {
                    vx -= (1f + BOUNCE) * vn * nx
                    vy -= (1f + BOUNCE) * vn * ny
                    if (-vn > 1.2f && bumpCooldown <= 0f) {
                        events.add(GameEvent.Bump((-vn / MAX_SPEED).coerceIn(0f, 1f)))
                        bumpCooldown = 0.12f
                    }
                }
            }
        }
    }

    private fun checkStars() {
        level.stars.forEachIndexed { i, (c, r) ->
            if (i !in collected) {
                val dx = x - (c + 0.5f)
                val dy = y - (r + 0.5f)
                if (dx * dx + dy * dy < STAR_RADIUS * STAR_RADIUS) {
                    collected.add(i)
                    events.add(GameEvent.Star)
                }
            }
        }
    }

    private fun checkHoles() {
        if (isJumping) return
        val c = floor(x).toInt()
        val r = floor(y).toInt()
        if (level.cellAt(c, r) != Cell.HOLE) return
        val dx = x - (c + 0.5f)
        val dy = y - (r + 0.5f)
        if (dx * dx + dy * dy < HOLE_RADIUS * HOLE_RADIUS) {
            fallFromX = x
            fallFromY = y
            fallX = c + 0.5f
            fallY = r + 0.5f
            fallProgress = 0f
            falls++
            vx = 0f
            vy = 0f
            events.add(GameEvent.Fall)
        }
    }

    private fun checkGoal() {
        val c = floor(x).toInt()
        val r = floor(y).toInt()
        if (level.cellAt(c, r) != Cell.GOAL) return
        val dx = x - (c + 0.5f)
        val dy = y - (r + 0.5f)
        if (dx * dx + dy * dy < GOAL_RADIUS * GOAL_RADIUS) {
            finished = true
            vx = 0f
            vy = 0f
            events.add(GameEvent.Win)
        }
    }

    companion object {
        const val TILT_GAIN = 1.7f      // casillas/s² por cada m/s² de inclinación
        const val FRICTION = 1.1f
        const val MAX_SPEED = 6.5f      // casillas por segundo
        const val BOUNCE = 0.35f
        const val SUBSTEPS = 5
        const val JUMP_TIME = 0.9f
        const val JUMP_COOLDOWN = 1.3f
        const val FALL_TIME = 0.7f
        const val HOLE_RADIUS = 0.34f
        const val STAR_RADIUS = 0.45f
        const val GOAL_RADIUS = 0.4f
    }
}

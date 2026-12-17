package ec.edu.epn.laberintoloco.sensores

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    val magnitude: Float get() = sqrt(x * x + y * y + z * z)
}

/**
 * Centraliza el uso y la administración de los sensores de la app.
 *
 *  Acelerómetro: inclinación (con filtro paso bajo) y detección de sacudidas.
 *  Giroscopio: detección de giros rápidos de muñeca (eje Z) para saltar.
 *  Proximidad: detecta cuando algo tapa la parte superior de la pantalla.
 *  Luz: respaldo de la proximidad. Muchos Xiaomi usan un sensor de proximidad
 *       virtual que solo funciona en llamadas, así que también se detecta
 *       "pantalla tapada" cuando la luz ambiental cae de golpe casi a cero.
 *
 * Los listeners solo se registran con start() y se liberan con stop().
 * La interfaz llama a esos métodos según el ciclo de vida (ver SensorLifecycle).
 */
class SensorHub(context: Context) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    val gyroscope: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    val proximity: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val proximityWakeUp: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY, true)
    val light: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    /** Hay alguna forma de detectar que se tapa la pantalla. */
    val canDetectCover: Boolean get() = proximity != null || light != null

    // Valores para mostrar en pantalla (estado observable de Compose)
    var accel by mutableStateOf(Vec3())
        private set
    var gyro by mutableStateOf(Vec3())
        private set
    var proximityCm by mutableFloatStateOf(-1f)
        private set
    var proximityNear by mutableStateOf(false)
        private set
    var lux by mutableFloatStateOf(-1f)
        private set
    var luxBaseline by mutableFloatStateOf(-1f)
        private set
    var lightCovered by mutableStateOf(false)
        private set

    /** Pantalla tapada, por el sensor de proximidad o por el de luz. */
    var isNear by mutableStateOf(false)
        private set
    var running by mutableStateOf(false)
        private set
    var shakeCount by mutableIntStateOf(0)
        private set
    var twistCount by mutableIntStateOf(0)
        private set
    var nearCount by mutableIntStateOf(0)
        private set

    // Inclinación filtrada para el juego (no necesita ser estado observable)
    var tiltX = 0f
        private set
    var tiltY = 0f
        private set

    // Acciones que la pantalla de juego conecta
    var onShake: (() -> Unit)? = null
    var onTwist: (() -> Unit)? = null
    var onProximityChanged: ((Boolean) -> Unit)? = null

    private var lastSpikeNs = 0L
    private var lastShakeNs = 0L
    private var lastTwistNs = 0L

    fun start() {
        if (running) return
        accelerometer?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        gyroscope?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        proximity?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        // Algunos teléfonos solo entregan datos por la variante "wake up" del sensor
        if (proximityWakeUp != null && proximityWakeUp != proximity) {
            sensorManager.registerListener(this, proximityWakeUp, SensorManager.SENSOR_DELAY_NORMAL)
        }
        light?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        running = true
    }

    fun stop() {
        if (!running) return
        sensorManager.unregisterListener(this)
        running = false
        proximityNear = false
        lightCovered = false
        luxBaseline = -1f
        updateCovered()
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> handleAccelerometer(event)
            Sensor.TYPE_GYROSCOPE -> handleGyroscope(event)
            Sensor.TYPE_PROXIMITY -> handleProximity(event)
            Sensor.TYPE_LIGHT -> handleLight(event)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun handleAccelerometer(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        accel = Vec3(x, y, z)

        // Filtro paso bajo: suaviza el temblor de la mano
        tiltX += LOW_PASS * (x - tiltX)
        tiltY += LOW_PASS * (y - tiltY)

        // Sacudida: dos picos fuertes de aceleración en menos de 0.6 s
        val magnitude = sqrt(x * x + y * y + z * z)
        val now = event.timestamp
        if (magnitude > SHAKE_THRESHOLD && now - lastSpikeNs > 100_000_000L) {
            val closeToPrevious = now - lastSpikeNs < 600_000_000L
            lastSpikeNs = now
            if (closeToPrevious && now - lastShakeNs > 1_500_000_000L) {
                lastShakeNs = now
                shakeCount++
                onShake?.invoke()
            }
        }
    }

    private fun handleGyroscope(event: SensorEvent) {
        val g = Vec3(event.values[0], event.values[1], event.values[2])
        gyro = g
        // Giro de muñeca: rotación rápida sobre el eje Z (como un volante)
        val now = event.timestamp
        if (abs(g.z) > TWIST_THRESHOLD && now - lastTwistNs > 600_000_000L) {
            lastTwistNs = now
            twistCount++
            onTwist?.invoke()
        }
    }

    private fun handleProximity(event: SensorEvent) {
        val distance = event.values[0]
        proximityCm = distance
        // Muchos teléfonos solo reportan 0 (cerca) o el rango máximo (lejos)
        proximityNear = distance < min(event.sensor.maximumRange, NEAR_CM)
        updateCovered()
    }

    /**
     * Se guarda una "luz de referencia" que sube de inmediato y baja despacio.
     * Si la luz cae por debajo del 12 % de esa referencia (y a menos de 25 lux),
     * se considera que algo tapa el sensor. Se destapa al recuperar parte de la luz.
     */
    private fun handleLight(event: SensorEvent) {
        val value = event.values[0]
        lux = value
        if (luxBaseline < 0f) luxBaseline = value

        if (!lightCovered) {
            luxBaseline = if (value > luxBaseline) value else luxBaseline + BASELINE_DECAY * (value - luxBaseline)
            if (luxBaseline >= MIN_BASELINE_LUX && value < luxBaseline * COVER_RATIO && value < COVER_MAX_LUX) {
                lightCovered = true
            }
        } else if (value > min(luxBaseline * UNCOVER_RATIO, UNCOVER_MAX_LUX)) {
            lightCovered = false
        }
        updateCovered()
    }

    private fun updateCovered() {
        val covered = proximityNear || lightCovered
        if (covered != isNear) {
            isNear = covered
            if (covered) nearCount++
            onProximityChanged?.invoke(covered)
        }
    }

    companion object {
        const val LOW_PASS = 0.25f
        const val SHAKE_THRESHOLD = 20f    // m/s², cerca de 2 g
        const val TWIST_THRESHOLD = 5f     // rad/s
        const val NEAR_CM = 4f

        const val BASELINE_DECAY = 0.03f
        const val MIN_BASELINE_LUX = 10f   // con menos luz no se usa el respaldo
        const val COVER_RATIO = 0.12f
        const val COVER_MAX_LUX = 25f
        const val UNCOVER_RATIO = 0.35f
        const val UNCOVER_MAX_LUX = 40f
    }
}

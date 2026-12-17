package ec.edu.epn.laberintoloco

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Bolita Loca: una sola pantalla que usa 4 sensores.
 *
 *  Acelerómetro -> inclinar mueve la bolita; agitar reinicia los puntos.
 *  Giroscopio   -> un giro rápido de muñeca cambia el color de la bolita.
 *  Proximidad   -> si algo tapa el sensor, el juego se pausa.
 *  Luz          -> respaldo de la proximidad: si la luz baja mucho, también se pausa.
 */
class MainActivity : ComponentActivity(), SensorEventListener {

    // ---------- Sensores ----------
    private lateinit var sensorManager: SensorManager
    private var acelerometro: Sensor? = null
    private var giroscopio: Sensor? = null
    private var proximidad: Sensor? = null
    private var luz: Sensor? = null

    // ---------- Valores que se muestran en pantalla ----------
    private var ax by mutableFloatStateOf(0f)
    private var ay by mutableFloatStateOf(0f)
    private var az by mutableFloatStateOf(0f)
    private var gz by mutableFloatStateOf(0f)
    private var distancia by mutableFloatStateOf(-1f)
    private var lux by mutableFloatStateOf(-1f)

    private var tapadoPorProximidad by mutableStateOf(false)
    private var tapadoPorLuz by mutableStateOf(false)

    // ---------- Estado del juego ----------
    private var puntos by mutableIntStateOf(0)
    private var colorBola by mutableIntStateOf(0)
    private var bolaX by mutableFloatStateOf(-1f)
    private var bolaY by mutableFloatStateOf(-1f)
    private var metaX by mutableFloatStateOf(-1f)
    private var metaY by mutableFloatStateOf(-1f)
    private var vx = 0f
    private var vy = 0f
    private var ancho = 0f
    private var alto = 0f
    private var ultimoGiro = 0L
    private var ultimaSacudida = 0L

    private val colores = listOf(
        Color(0xFFFF5D73), Color(0xFFFFD447), Color(0xFF4DA3FF), Color(0xFFB57BFF), Color(0xFFFF9F43),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // 1. Obtener el SensorManager y cada sensor (puede ser null si el teléfono no lo tiene)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        giroscopio = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        proximidad = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        luz = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Pantalla()
            }
        }
    }

    // 2. Registrar los sensores cuando la app está visible
    override fun onResume() {
        super.onResume()
        acelerometro?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        giroscopio?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        proximidad?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        luz?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }

    // 3. Liberar los sensores cuando la app deja de verse (ahorra batería)
    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    // 4. Recibir los datos de los sensores
    override fun onSensorChanged(event: SensorEvent) {
        val ahora = System.currentTimeMillis()
        when (event.sensor.type) {

            Sensor.TYPE_ACCELEROMETER -> {
                ax = event.values[0]
                ay = event.values[1]
                az = event.values[2]
                // Agitar: la fuerza total pasa de 20 m/s² (en reposo es 9.8)
                val fuerza = sqrt(ax * ax + ay * ay + az * az)
                if (fuerza > 20f && ahora - ultimaSacudida > 1000) {
                    ultimaSacudida = ahora
                    puntos = 0
                    vibrar(300)
                }
            }

            Sensor.TYPE_GYROSCOPE -> {
                gz = event.values[2]
                // Giro rápido de muñeca: más de 5 rad/s en el eje Z
                if (abs(gz) > 5f && ahora - ultimoGiro > 500) {
                    ultimoGiro = ahora
                    colorBola = (colorBola + 1) % colores.size
                    vibrar(40)
                }
            }

            Sensor.TYPE_PROXIMITY -> {
                distancia = event.values[0]
                tapadoPorProximidad = distancia < event.sensor.maximumRange
            }

            Sensor.TYPE_LIGHT -> {
                lux = event.values[0]
                tapadoPorLuz = lux < 10f
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    // ---------- Lógica del juego ----------
    private fun moverBola(dt: Float) {
        if (ancho == 0f) return
        val radio = ancho * 0.05f

        // Si el lado derecho sube, X es positivo y la bolita va a la izquierda
        vx += -ax * 500f * dt
        vy += ay * 500f * dt
        vx *= 0.98f
        vy *= 0.98f
        bolaX += vx * dt
        bolaY += vy * dt

        // Rebote en los bordes
        if (bolaX < radio) { bolaX = radio; vx = -vx * 0.5f }
        if (bolaX > ancho - radio) { bolaX = ancho - radio; vx = -vx * 0.5f }
        if (bolaY < radio) { bolaY = radio; vy = -vy * 0.5f }
        if (bolaY > alto - radio) { bolaY = alto - radio; vy = -vy * 0.5f }

        // ¿Llegó a la meta?
        val dx = bolaX - metaX
        val dy = bolaY - metaY
        if (sqrt(dx * dx + dy * dy) < radio * 2f) {
            puntos++
            vibrar(80)
            nuevaMeta()
        }
    }

    private fun nuevaMeta() {
        val margen = ancho * 0.1f
        metaX = Random.nextFloat() * (ancho - 2 * margen) + margen
        metaY = Random.nextFloat() * (alto - 2 * margen) + margen
    }

    private fun vibrar(ms: Long) {
        val vibrador: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }
        vibrador.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    // ---------- Interfaz ----------
    @Composable
    private fun Pantalla() {
        val pausado = tapadoPorProximidad || tapadoPorLuz

        // Bucle del juego: se ejecuta en cada cuadro de la pantalla
        LaunchedEffect(Unit) {
            var anterior = 0L
            while (true) {
                withFrameNanos { tiempo ->
                    val dt = if (anterior == 0L) 0f else ((tiempo - anterior) / 1_000_000_000f).coerceAtMost(0.05f)
                    anterior = tiempo
                    if (!tapadoPorProximidad && !tapadoPorLuz) moverBola(dt)
                }
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF15122E))
                .safeDrawingPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Bolita Loca", fontSize = 32.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("Puntos $puntos", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD447))

            // Zona de juego
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF26214F))
                    .onSizeChanged {
                        ancho = it.width.toFloat()
                        alto = it.height.toFloat()
                        if (bolaX < 0f) {
                            bolaX = ancho / 2
                            bolaY = alto / 2
                            nuevaMeta()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val radio = size.width * 0.05f
                    drawCircle(Color(0xFF2EE6A6), radius = radio * 1.3f, center = Offset(metaX, metaY))
                    drawCircle(colores[colorBola], radius = radio, center = Offset(bolaX, bolaY))
                }
                if (pausado) {
                    Text(
                        "✋ Pausa\nDestapa la parte de arriba del teléfono",
                        textAlign = TextAlign.Center,
                        color = Color.White,
                        fontSize = 20.sp,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.85f))
                            .padding(top = 120.dp),
                    )
                }
            }

            // Valores de los sensores en tiempo real
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF2F2961))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Lectura("📱 Acelerómetro", if (acelerometro == null) "no disponible" else "X ${f(ax)}  Y ${f(ay)}  Z ${f(az)}")
                Lectura("🌀 Giroscopio Z", if (giroscopio == null) "no disponible" else "${f(gz)} rad/s")
                Lectura("✋ Proximidad", if (proximidad == null) "no disponible" else if (distancia < 0) "sin datos" else "${f(distancia)} cm")
                Lectura("💡 Luz", if (luz == null) "no disponible" else if (lux < 0) "sin datos" else "${f(lux)} lux")
            }

            Text(
                "Inclina para mover · Gira la muñeca para cambiar de color · Agita para reiniciar · Tapa arriba para pausar",
                fontSize = 12.sp,
                color = Color(0xFFB9B3E0),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    @Composable
    private fun Lectura(nombre: String, valor: String) {
        Text("$nombre   $valor", color = Color.White, fontSize = 14.sp)
    }

    private fun f(valor: Float) = String.format(Locale.US, "%.1f", valor)
}

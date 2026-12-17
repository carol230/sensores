package ec.edu.epn.laberintoloco

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ec.edu.epn.laberintoloco.datos.BestTimes
import ec.edu.epn.laberintoloco.sensores.Feedback
import ec.edu.epn.laberintoloco.sensores.SensorHub
import ec.edu.epn.laberintoloco.ui.App
import ec.edu.epn.laberintoloco.ui.theme.LaberintoTheme

class MainActivity : ComponentActivity() {

    private lateinit var sensores: SensorHub
    private lateinit var feedback: Feedback
    private lateinit var tiempos: BestTimes

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sensores = SensorHub(applicationContext)
        feedback = Feedback(applicationContext)
        tiempos = BestTimes(applicationContext)
        setContent {
            LaberintoTheme {
                App(sensores = sensores, feedback = feedback, tiempos = tiempos)
            }
        }
    }

    override fun onDestroy() {
        // Liberación final de recursos
        sensores.stop()
        feedback.release()
        super.onDestroy()
    }
}

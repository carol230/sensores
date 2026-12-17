package ec.edu.epn.laberintoloco.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ec.edu.epn.laberintoloco.datos.BestTimes
import ec.edu.epn.laberintoloco.sensores.Feedback
import ec.edu.epn.laberintoloco.sensores.SensorHub
import ec.edu.epn.laberintoloco.ui.theme.Fondo

sealed interface Pantalla {
    data object Inicio : Pantalla
    data class Juego(val nivel: Int) : Pantalla
    data object Panel : Pantalla
}

@Composable
fun App(sensores: SensorHub, feedback: Feedback, tiempos: BestTimes) {
    var pantalla by remember { mutableStateOf<Pantalla>(Pantalla.Inicio) }

    BackHandler(enabled = pantalla != Pantalla.Inicio) {
        pantalla = Pantalla.Inicio
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Fondo)
            .safeDrawingPadding()
    ) {
        when (val p = pantalla) {
            Pantalla.Inicio -> HomeScreen(
                sensores = sensores,
                tiempos = tiempos,
                onJugar = { pantalla = Pantalla.Juego(it) },
                onPanel = { pantalla = Pantalla.Panel },
            )

            is Pantalla.Juego -> key(p.nivel) {
                GameScreen(
                    nivelIndex = p.nivel,
                    sensores = sensores,
                    feedback = feedback,
                    tiempos = tiempos,
                    onSiguiente = { pantalla = Pantalla.Juego(it) },
                    onSalir = { pantalla = Pantalla.Inicio },
                )
            }

            Pantalla.Panel -> SensorPanelScreen(
                sensores = sensores,
                onVolver = { pantalla = Pantalla.Inicio },
            )
        }
    }
}

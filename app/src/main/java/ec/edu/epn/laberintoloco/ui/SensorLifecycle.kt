package ec.edu.epn.laberintoloco.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ec.edu.epn.laberintoloco.sensores.SensorHub

/**
 * Administración de sensores según el ciclo de vida.
 * Se registran en ON_RESUME y se liberan en ON_PAUSE o al salir de la pantalla,
 * así no consumen batería cuando la app está en segundo plano.
 */
@Composable
fun SensorLifecycle(sensores: SensorHub) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, sensores) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> sensores.start()
                Lifecycle.Event.ON_PAUSE -> sensores.stop()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            sensores.stop()
        }
    }
}

/** Evita que la pantalla se apague sola mientras se juega. */
@Composable
fun MantenerPantallaEncendida() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

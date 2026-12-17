package ec.edu.epn.laberintoloco.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Fondo = Color(0xFF15122E)
val Piso = Color(0xFF26214F)
val Tarjeta = Color(0xFF2F2961)
val Muro = Color(0xFF7B6CF6)
val MuroSombra = Color(0xFF4A3FB3)
val Hoyo = Color(0xFF05040F)
val HoyoBorde = Color(0xFF3A335F)
val Meta = Color(0xFF2EE6A6)
val Estrella = Color(0xFFFFD447)
val Bola = Color(0xFFFF5D73)
val BolaClara = Color(0xFFFFC2CB)
val BolaOscura = Color(0xFFB3123A)
val Texto = Color(0xFFF4F1FF)
val TextoSuave = Color(0xFFB9B3E0)

private val esquema = darkColorScheme(
    primary = Meta,
    onPrimary = Color(0xFF00382A),
    secondary = Estrella,
    onSecondary = Color(0xFF3A2E00),
    tertiary = Bola,
    background = Fondo,
    onBackground = Texto,
    surface = Piso,
    onSurface = Texto,
    surfaceVariant = Tarjeta,
    onSurfaceVariant = TextoSuave,
)

@Composable
fun LaberintoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = esquema, content = content)
}

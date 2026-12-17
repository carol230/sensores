# Laberinto Loco

Tarea 06 de Aplicaciones Móviles (ISWD713), Escuela Politécnica Nacional.

Laberinto Loco es un juego para Android en el que se guía una bolita por un laberinto usando los sensores del teléfono. No hay botones de dirección, todo el control sale del movimiento del dispositivo. Corresponde a la opción 8 (libre) de la tarea, porque combina el acelerómetro, el giroscopio, el sensor de proximidad y el sensor de luz en una sola experiencia.

## Integrantes

1. Ivonne Ayala
2. David Morales

## Cómo se juega

| Acción en el teléfono | Sensor | Efecto en el juego |
|---|---|---|
| Inclinar | Acelerómetro | La bolita rueda hacia el lado que baja |
| Girar la muñeca rápido, como un volante | Giroscopio (eje Z) | La bolita salta y puede pasar sobre los hoyos |
| Tapar la parte de arriba de la pantalla | Proximidad y luz | El juego se pausa y la pantalla se oscurece (modo ahorro) |
| Agitar con fuerza | Acelerómetro | El nivel se reinicia |

El objetivo es llegar a la meta verde en el menor tiempo posible, recogiendo las estrellas y sin caer en los hoyos. Si la bolita cae en un hoyo, vuelve al inicio del nivel. La app guarda el mejor tiempo de cada nivel.

El juego tiene tres niveles.

1. **Calentamiento.** Sirve para aprender a inclinar el teléfono, no tiene hoyos.
2. **Zona de hoyos.** Se pueden esquivar los hoyos o saltarlos para tomar atajos.
3. **Gran final.** No existe un camino sin saltar, así que hay que usar el giroscopio sí o sí.

Además, la app incluye un **Panel de sensores** que muestra en tiempo real los valores de cada eje, el nombre, el fabricante, el rango, la resolución y el consumo de cada sensor, junto con contadores de sacudidas, giros y veces que se tapó la pantalla. También muestra la luz ambiental en lux.

## Uso y administración de los sensores

Toda la lógica de sensores está en la clase `SensorHub` (paquete `sensores`).

**Detección de disponibilidad.** Los sensores se obtienen con `SensorManager.getDefaultSensor`. Si el teléfono no tiene alguno, la app lo indica en la pantalla de inicio y en el panel. El acelerómetro es obligatorio. Si falta el giroscopio, el salto se hace con doble toque. Si falta el sensor de proximidad, la pausa se detecta con el sensor de luz, y si no hay ninguno de los dos, se usa el botón de pausa.

**Registro según el ciclo de vida.** Los listeners se registran solo cuando la pantalla de juego o el panel están visibles (evento `ON_RESUME`) y se liberan con `unregisterListener` cuando la app pasa a segundo plano (evento `ON_PAUSE`) o cuando se sale de esa pantalla. En el menú principal no hay ningún sensor activo, así la app no gasta batería sin necesidad. Esto se implementa en `SensorLifecycle.kt` con un `LifecycleEventObserver`.

**Frecuencia de muestreo.** El acelerómetro y el giroscopio usan `SENSOR_DELAY_GAME` porque el juego necesita respuesta rápida. La proximidad usa `SENSOR_DELAY_NORMAL` porque solo cambia entre cerca y lejos, y la luz usa `SENSOR_DELAY_UI`.

**Procesamiento de datos.**

1. *Inclinación.* Se aplica un filtro paso bajo (factor 0.25) a los ejes X e Y del acelerómetro para suavizar el temblor de la mano.
2. *Calibración.* Al terminar la cuenta regresiva de cada nivel, se toma la posición actual del teléfono como posición neutra. Así se puede jugar sosteniendo el teléfono inclinado de forma cómoda, sin tener que ponerlo totalmente horizontal.
3. *Sacudida.* Se calcula la magnitud de la aceleración. Si hay dos picos mayores a 20 m/s² en menos de 0.6 segundos, se considera una sacudida.
4. *Giro de muñeca.* Si la velocidad angular en el eje Z supera 5 rad/s, se dispara un salto. Hay un tiempo de espera entre giros para evitar saltos repetidos.
5. *Proximidad.* Se considera "cerca" cuando la distancia reportada es menor al rango máximo del sensor y menor a 4 cm, ya que muchos teléfonos solo reportan 0 o el valor máximo. Se escucha tanto la versión normal del sensor como la versión *wake up*, porque algunos teléfonos solo entregan datos por una de ellas.
6. *Luz como respaldo de la proximidad.* Varios teléfonos Xiaomi tienen un sensor de proximidad virtual que solo funciona durante las llamadas. Por eso la app guarda una luz de referencia, que sube de inmediato y baja despacio, y considera que la pantalla está tapada cuando la luz cae por debajo del 12 % de esa referencia y a menos de 25 lux. La pantalla se considera destapada cuando la luz recupera parte de su valor. Así la pausa funciona en esos teléfonos tapando la zona de la cámara frontal.

**Respuesta al usuario.** Los choques contra los muros, las estrellas, los saltos, las caídas y la llegada a la meta tienen vibración (intensidad proporcional al golpe cuando el teléfono lo permite) y sonidos cortos generados con `ToneGenerator`. La pantalla se mantiene encendida mientras se juega.

## Estructura del proyecto

```
app/src/main/java/ec/edu/epn/laberintoloco/
├── MainActivity.kt          Actividad principal
├── sensores/
│   ├── SensorHub.kt         Registro, lectura y procesamiento de los sensores
│   └── Feedback.kt          Vibración y sonidos
├── game/
│   ├── Levels.kt            Definición de los niveles
│   └── GameEngine.kt        Física de la bolita, colisiones, hoyos, saltos y meta
├── datos/
│   └── BestTimes.kt         Mejores tiempos con SharedPreferences
└── ui/
    ├── App.kt               Navegación entre pantallas
    ├── SensorLifecycle.kt   Registro y liberación de sensores según el ciclo de vida
    ├── HomeScreen.kt        Menú principal
    ├── GameScreen.kt        Pantalla de juego
    ├── GameCanvas.kt        Dibujo del laberinto
    ├── SensorPanelScreen.kt Panel de sensores en tiempo real
    └── theme/Theme.kt       Colores y tema
```

El motor del juego (`GameEngine`) no depende de Android. La física avanza en subpasos para que la bolita no atraviese los muros aunque vaya rápido, y las colisiones se resuelven como círculo contra casilla con un pequeño rebote.

## Tecnologías

1. Kotlin
2. Jetpack Compose con Material 3
3. Android SensorManager
4. Android 8.0 (API 26) o superior

## Cómo ejecutar la app

1. Clonar el repositorio y abrir la carpeta en Android Studio.
2. Esperar a que termine la sincronización de Gradle.
3. En el teléfono, activar las opciones de desarrollador y la depuración por USB.
4. Conectar el teléfono por cable, aceptar el permiso de depuración y presionar **Run** en Android Studio.

El emulador permite simular los sensores desde *Extended controls*, pero la experiencia real se aprecia en un teléfono físico.

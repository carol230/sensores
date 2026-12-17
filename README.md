# Bolita Loca

Tarea 06 de Aplicaciones Móviles (ISWD713), Escuela Politécnica Nacional.

Bolita Loca es una app para Android de una sola pantalla en la que se mueve una bolita con los sensores del teléfono. Corresponde a la opción 8 (libre) de la tarea, porque combina el acelerómetro, el giroscopio, el sensor de proximidad y el sensor de luz.

## Integrantes

1. Ivonne Ayala
2. David Morales

## Cómo funciona

| Acción en el teléfono | Sensor | Qué pasa |
|---|---|---|
| Inclinar | Acelerómetro | La bolita rueda hacia el lado que baja |
| Llevar la bolita al círculo verde | Acelerómetro | Se gana 1 punto y el círculo cambia de lugar |
| Agitar con fuerza | Acelerómetro | Los puntos vuelven a 0 |
| Girar la muñeca rápido | Giroscopio (eje Z) | La bolita cambia de color |
| Tapar la parte de arriba del teléfono | Proximidad y luz | El juego se pausa |

En la parte de abajo de la pantalla se muestran en tiempo real los valores de los cuatro sensores.

## Uso y administración de los sensores

Todo el código está en `MainActivity.kt`, que implementa `SensorEventListener`.

1. **Obtener los sensores.** En `onCreate` se obtiene el `SensorManager` y cada sensor con `getDefaultSensor`. Si el teléfono no tiene alguno, el valor es `null` y en pantalla aparece "no disponible".
2. **Registrar.** En `onResume` se registra cada sensor con `registerListener`. El acelerómetro y el giroscopio usan `SENSOR_DELAY_GAME` porque el juego necesita respuesta rápida, y la proximidad y la luz usan `SENSOR_DELAY_NORMAL`.
3. **Liberar.** En `onPause` se llama a `unregisterListener` para que los sensores no gasten batería cuando la app no está en pantalla.
4. **Leer los datos.** En `onSensorChanged` se revisa el tipo de sensor y se aplica una regla sencilla.

| Sensor | Regla |
|---|---|
| Acelerómetro | Los ejes X e Y mueven la bolita. Si la fuerza total pasa de 20 m/s² (en reposo es 9.8), es una sacudida |
| Giroscopio | Si la velocidad de giro en el eje Z pasa de 5 rad/s, es un giro de muñeca |
| Proximidad | Si la distancia es menor al rango máximo del sensor, algo lo está tapando |
| Luz | Si la luz baja de 10 lux, algo está tapando el teléfono |

El sensor de luz se usa como respaldo porque varios teléfonos Xiaomi tienen un sensor de proximidad virtual que solo funciona durante las llamadas.

## Tecnologías

1. Kotlin
2. Jetpack Compose
3. Android SensorManager
4. Android 8.0 (API 26) o superior

## Cómo ejecutar la app

1. Clonar el repositorio y abrir la carpeta en Android Studio.
2. En el teléfono, activar las opciones de desarrollador y la depuración por USB.
3. Conectar el teléfono por cable y presionar **Run** en Android Studio.

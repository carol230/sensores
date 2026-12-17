package ec.edu.epn.laberintoloco.datos

import android.content.Context

/** Guarda el mejor tiempo de cada nivel en SharedPreferences. */
class BestTimes(context: Context) {

    private val prefs = context.getSharedPreferences("mejores_tiempos", Context.MODE_PRIVATE)

    fun get(level: Int): Float? =
        prefs.getFloat("nivel_$level", -1f).takeIf { it > 0f }

    /** Devuelve true si el tiempo es un nuevo récord. */
    fun submit(level: Int, seconds: Float): Boolean {
        val best = get(level)
        if (best == null || seconds < best) {
            prefs.edit().putFloat("nivel_$level", seconds).apply()
            return true
        }
        return false
    }
}

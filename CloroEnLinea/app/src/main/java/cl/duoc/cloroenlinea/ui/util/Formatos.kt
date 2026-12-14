package cl.duoc.cloroenlinea.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Formatos de texto en español de Chile (coma decimal, fecha dd-MM-yyyy). */
object Formatos {
    private val locale: Locale = Locale.forLanguageTag("es-CL")

    /** Siempre 2 decimales (respuesta 3): 3,50 ppm */
    fun ppm(valor: Double): String = String.format(locale, "%.2f ppm", valor)

    fun decimal(valor: Double): String = String.format(locale, "%.2f", valor)

    fun fechaHora(millis: Long): String = SimpleDateFormat("dd-MM-yyyy HH:mm", locale).format(Date(millis))

    fun fechaCorta(millis: Long): String = SimpleDateFormat("dd-MM HH:mm", locale).format(Date(millis))

    fun coordenadas(lat: Double, lng: Double): String = String.format(Locale.US, "%.5f, %.5f", lat, lng)

    /** "hace 5 min", "hace 2 h 10 min", "hace 3 días" */
    fun haceCuanto(millis: Long, ahora: Long = System.currentTimeMillis()): String {
        val minutos = ((ahora - millis) / 60_000).coerceAtLeast(0)
        return when {
            minutos < 1 -> "hace un momento"
            minutos < 60 -> "hace $minutos min"
            minutos < 24 * 60 -> "hace ${duracion(minutos)}"
            else -> "hace ${minutos / (24 * 60)} día(s)"
        }
    }

    /** Duración entre dos instantes: "2 h 15 min" */
    fun duracion(desde: Long, hasta: Long): String = duracion(((hasta - desde) / 60_000).coerceAtLeast(0))

    private fun duracion(minutos: Long): String {
        val h = minutos / 60
        val m = minutos % 60
        return when {
            h == 0L -> "$m min"
            m == 0L -> "$h h"
            else -> "$h h $m min"
        }
    }
}

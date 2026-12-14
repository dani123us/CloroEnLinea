package cl.duoc.cloroenlinea.domain

/** Parámetros generales de la app (respuestas 10 y 11 del caso). */
object Config {
    /** Cada cuánto la app pide lecturas nuevas al microservicio mientras está abierta. */
    const val INTERVALO_SINCRONIZACION_MS = 5 * 60 * 1000L

    /** La primera vez se descargan los últimos 30 días de historial. */
    const val DIAS_HISTORIAL = 30

    /** Contraseña de todos los usuarios ficticios. */
    const val PASSWORD_DEMO = "Cloro123"
}

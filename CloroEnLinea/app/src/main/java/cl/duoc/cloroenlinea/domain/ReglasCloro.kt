package cl.duoc.cloroenlinea.domain

import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.TipoDesviacion

/**
 * Rangos de cloro libre en ppm (respuesta 1 del caso).
 * Es una data class para que los rangos sean configurables (respuesta 4).
 */
data class RangoCloro(
    val minNormal: Double = 3.0,
    val maxNormal: Double = 5.0,
    val minAdvertencia: Double = 2.0,
    val maxAdvertencia: Double = 6.0
)

/**
 * Reglas de negocio del cloro. No depende de Android ni de la UI:
 * se puede probar con pruebas unitarias (ver ReglasCloroTest).
 * Los microservicios usan exactamente la misma regla.
 */
object ReglasCloro {

    val RANGO_POR_DEFECTO = RangoCloro()

    /**
     * Normal:      3,00 a 5,00 ppm
     * Advertencia: 2,00 a menos de 3,00  o  sobre 5,00 hasta 6,00
     * Crítico:     menos de 2,00  o  sobre 6,00
     */
    fun evaluar(valorPpm: Double, rango: RangoCloro = RANGO_POR_DEFECTO): EstadoCloro = when {
        valorPpm < rango.minAdvertencia || valorPpm > rango.maxAdvertencia -> EstadoCloro.CRITICO
        valorPpm < rango.minNormal || valorPpm > rango.maxNormal -> EstadoCloro.ADVERTENCIA
        else -> EstadoCloro.NORMAL
    }

    /** Devuelve si falta o sobra cloro. Si el valor es normal devuelve null (no hay desviación). */
    fun tipoDesviacion(valorPpm: Double, rango: RangoCloro = RANGO_POR_DEFECTO): TipoDesviacion? = when {
        valorPpm < rango.minNormal -> TipoDesviacion.BAJO
        valorPpm > rango.maxNormal -> TipoDesviacion.ALTO
        else -> null
    }

    /** Las acciones correctivas se diferencian según el tipo de desviación (respuesta 5). */
    fun accionSugerida(tipo: TipoDesviacion): String = when (tipo) {
        TipoDesviacion.BAJO ->
            "Revisar la bomba dosificadora y el nivel del estanque de cloro. Purgar la línea y volver a medir en el extremo del bebedero."
        TipoDesviacion.ALTO ->
            "Reducir la dosificación y diluir con agua sin clorar. Verificar consumo de agua de las aves y volver a medir."
    }

    /** Catálogo de acciones para el formulario de acción correctiva. */
    val TIPOS_ACCION = listOf(
        "Ajuste de dosificación",
        "Purga o lavado de línea",
        "Revisión de bomba dosificadora",
        "Reposición de cloro en estanque",
        "Dilución con agua sin clorar",
        "Otra acción"
    )
}

package cl.duoc.cloroenlinea.domain.model

/**
 * Tipos fijos del negocio. Room los guarda en la base de datos como texto (su nombre),
 * y los microservicios los envían con el mismo nombre en el JSON.
 */

/** Perfiles de usuario definidos en el caso (pregunta 13). */
enum class Rol(val etiqueta: String) {
    OPERARIO("Operario"),
    SUPERVISOR("Supervisor"),
    JEFATURA("Jefatura"),
    ADMINISTRADOR("Administrador")
}

/** Estado de una medición de cloro libre según los rangos (pregunta 1). */
enum class EstadoCloro(val etiqueta: String) {
    NORMAL("Normal"),
    ADVERTENCIA("Advertencia"),
    CRITICO("Crítico")
}

/** Una desviación puede ser por falta o por exceso de cloro (pregunta 5). */
enum class TipoDesviacion(val etiqueta: String) {
    BAJO("Cloro insuficiente"),
    ALTO("Cloro excesivo")
}

enum class EstadoAlerta(val etiqueta: String) {
    ABIERTA("Abierta"),
    CERRADA("Cerrada")
}

/** Tipo de punto de medición en la red de agua (pregunta 4 y 7). */
enum class TipoPunto(val etiqueta: String) {
    TANQUE("Estanque"),
    LINEA("Línea de distribución"),
    BEBEDERO("Extremo de bebedero")
}

/** De dónde viene la medición: el sistema de monitoreo (sensores) o un registro manual. */
enum class OrigenMedicion(val etiqueta: String) {
    API("Sistema de monitoreo"),
    MANUAL("Registro manual")
}

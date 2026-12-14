package cl.duoc.cloroenlinea.data.repository

import cl.duoc.cloroenlinea.data.remote.OpenMeteoService
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.descripcionClima
import cl.duoc.cloroenlinea.data.remote.llamarApi

/** Clima actual en un punto, ya listo para mostrar. */
data class Clima(
    val temperatura: Double,
    val humedad: Int?,
    val viento: Double?,
    val descripcion: String,
    val hora: String?
) {
    /** Con calor las aves toman más agua y el cloro se consume más rápido. */
    val calorAlto: Boolean get() = temperatura >= 28.0
}

/**
 * API EXTERNA (Open-Meteo). No se guarda en Room ni pasa por los microservicios:
 * es información de contexto que se consulta cada vez que se abre el detalle de un punto.
 */
class ClimaRepository(private val api: OpenMeteoService) {

    suspend fun obtenerClima(latitud: Double, longitud: Double): ResultadoApi<Clima> =
        when (val r = llamarApi { api.climaActual(latitud, longitud) }) {
            is ResultadoApi.Exito -> {
                val actual = r.datos.current
                if (actual?.temperatura == null) ResultadoApi.Error(0, "Open-Meteo no entregó datos de clima")
                else ResultadoApi.Exito(
                    Clima(
                        temperatura = actual.temperatura,
                        humedad = actual.humedad,
                        viento = actual.viento,
                        descripcion = descripcionClima(actual.codigoClima),
                        hora = actual.time?.substringAfter('T')
                    )
                )
            }
            is ResultadoApi.Error -> r
            ResultadoApi.SinConexion -> ResultadoApi.SinConexion
        }
}

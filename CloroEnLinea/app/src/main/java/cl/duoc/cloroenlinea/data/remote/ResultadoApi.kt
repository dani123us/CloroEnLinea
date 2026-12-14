package cl.duoc.cloroenlinea.data.remote

import com.google.gson.JsonParser
import java.io.IOException
import retrofit2.HttpException
import retrofit2.Response

/**
 * Resultado de cualquier llamada HTTP, sin excepciones hacia arriba:
 *  - Exito: llegaron los datos.
 *  - SinConexion: no se pudo llegar al servidor (modo avión, servidor apagado, IP incorrecta).
 *  - Error: el servidor respondió con un código de error (400, 403, 404, 409...) y su mensaje.
 */
sealed interface ResultadoApi<out T> {
    data class Exito<T>(val datos: T) : ResultadoApi<T>
    data object SinConexion : ResultadoApi<Nothing>
    data class Error(val codigo: Int, val mensaje: String) : ResultadoApi<Nothing>
}

/**
 * Ejecuta una llamada a la API y convierte las excepciones en un ResultadoApi.
 * Uso: val r = llamarApi { api.puntos() }
 */
suspend fun <T> llamarApi(llamada: suspend () -> T): ResultadoApi<T> = try {
    ResultadoApi.Exito(llamada())
} catch (e: HttpException) {
    ResultadoApi.Error(e.code(), mensajeDeError(e.response()))
} catch (e: IOException) {
    ResultadoApi.SinConexion
}

/** Para endpoints DELETE que devuelven Response<Unit> (204 sin contenido). */
suspend fun llamarApiSinCuerpo(llamada: suspend () -> Response<Unit>): ResultadoApi<Unit> =
    when (val r = llamarApi(llamada)) {
        is ResultadoApi.Exito ->
            if (r.datos.isSuccessful) ResultadoApi.Exito(Unit)
            else ResultadoApi.Error(r.datos.code(), mensajeDeError(r.datos))
        is ResultadoApi.Error -> r
        ResultadoApi.SinConexion -> ResultadoApi.SinConexion
    }

/** Los microservicios responden los errores como {"mensaje": "..."}: se extrae ese texto. */
internal fun mensajeDeError(respuesta: Response<*>?): String {
    val cuerpo = try { respuesta?.errorBody()?.string() } catch (e: IOException) { null }
    val mensaje = try {
        cuerpo?.let { JsonParser.parseString(it).asJsonObject.get("mensaje")?.asString }
    } catch (e: RuntimeException) {
        null
    }
    return mensaje ?: "Error del servidor (${respuesta?.code() ?: "desconocido"})"
}

/** Texto para mostrar al usuario cuando una operación remota falla. */
fun ResultadoApi<*>.mensajeParaUsuario(): String? = when (this) {
    is ResultadoApi.Exito -> null
    ResultadoApi.SinConexion -> "No hay conexión con el servidor. Revisa que los microservicios estén encendidos."
    is ResultadoApi.Error -> mensaje
}

package cl.duoc.cloroenlinea.data.remote.dto

import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.OrigenMedicion
import cl.duoc.cloroenlinea.domain.model.Rol
import cl.duoc.cloroenlinea.domain.model.TipoDesviacion
import cl.duoc.cloroenlinea.domain.model.TipoPunto
import com.google.gson.annotations.SerializedName

/*
 * DTO = Data Transfer Object: la forma exacta del JSON que viaja por la red.
 * Se separan de las entidades de Room para que un cambio en la API no rompa la base local.
 * Gson convierte JSON <-> estas clases automáticamente (los nombres de campo deben coincidir).
 */

// ---------- ms-monitoreo ----------

data class GranjaDto(
    val id: String,
    val nombre: String,
    val comuna: String
)

data class PuntoDto(
    val codigo: String,
    val granjaId: String,
    val galpon: String,
    val tipo: TipoPunto,
    val ubicacion: String,
    val latitud: Double,
    val longitud: Double
)

data class MedicionDto(
    val id: Long? = null,
    val puntoCodigo: String,
    val valorPpm: Double,
    val fechaHora: Long,
    val estado: EstadoCloro? = null,
    val origen: OrigenMedicion? = null,
    val usuarioId: Long? = null,
    val observacion: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null
)

// ---------- ms-alertas ----------

data class AlertaDto(
    val id: Long,
    val puntoCodigo: String,
    val granjaId: String,
    val medicionId: Long?,
    val tipo: TipoDesviacion,
    val gravedad: EstadoCloro,
    val valorPpm: Double,
    val estado: EstadoAlerta,
    val fechaCreacion: Long,
    val fechaCierre: Long?,
    val cerradaPorId: Long?,
    val cerradaPorNombre: String?,
    val comentarioCierre: String?
)

data class AccionDto(
    val id: Long? = null,
    val alertaId: Long? = null,
    val tipoAccion: String,
    val descripcion: String,
    val usuarioId: Long,
    val usuarioNombre: String,
    val fechaHora: Long = 0,
    val fotoPath: String? = null
)

data class CierreRequest(
    val usuarioId: Long,
    val usuarioNombre: String,
    val rol: String,
    val comentario: String
)

// ---------- ms-usuarios ----------

data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: Rol,
    val activo: Boolean,
    val granjaIds: List<String>
)

data class LoginRequest(val email: String, val password: String)

data class RegistroRequest(
    val nombre: String,
    val email: String,
    val password: String,
    val granjaId: String,
    val pregunta: String,
    val respuesta: String
)

data class PreguntaDto(val email: String, val pregunta: String)

data class RecuperarRequest(val email: String, val respuesta: String, val nuevaPassword: String)

data class CambioUsuarioRequest(val rol: Rol, val activo: Boolean)

/** Modificación de perfil: passwordActual y passwordNueva van en null si solo se cambia el nombre. */
data class CambioPerfilRequest(val nombre: String, val passwordActual: String?, val passwordNueva: String?)

// ---------- API externa: Open-Meteo ----------

/** Respuesta de https://api.open-meteo.com/v1/forecast?...&current=... */
data class ClimaResponse(
    val current: ClimaActualDto?
)

data class ClimaActualDto(
    val time: String?,
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("relative_humidity_2m") val humedad: Int?,
    @SerializedName("weather_code") val codigoClima: Int?,
    @SerializedName("wind_speed_10m") val viento: Double?
)

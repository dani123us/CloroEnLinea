package cl.duoc.cloroenlinea.data.remote

import cl.duoc.cloroenlinea.data.remote.dto.AccionDto
import cl.duoc.cloroenlinea.data.remote.dto.CambioPerfilRequest
import cl.duoc.cloroenlinea.data.remote.dto.CambioUsuarioRequest
import cl.duoc.cloroenlinea.data.remote.dto.LoginRequest
import cl.duoc.cloroenlinea.data.remote.dto.PreguntaDto
import cl.duoc.cloroenlinea.data.remote.dto.RecuperarRequest
import cl.duoc.cloroenlinea.data.remote.dto.RegistroRequest
import cl.duoc.cloroenlinea.data.remote.dto.UsuarioDto
import cl.duoc.cloroenlinea.data.remote.dto.AlertaDto
import cl.duoc.cloroenlinea.data.remote.dto.CierreRequest
import cl.duoc.cloroenlinea.data.remote.dto.ClimaResponse
import cl.duoc.cloroenlinea.data.remote.dto.GranjaDto
import cl.duoc.cloroenlinea.data.remote.dto.MedicionDto
import cl.duoc.cloroenlinea.data.remote.dto.PuntoDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/*
 * Interfaces de Retrofit: cada función es un endpoint. Retrofit genera el código HTTP.
 * Son "suspend" para que la llamada se haga fuera del hilo principal (corrutinas).
 */

/** Microservicio propio ms-monitoreo (puerto 8081): granjas, puntos y mediciones. */
interface MonitoreoApiService {

    @GET("api/granjas")
    suspend fun granjas(): List<GranjaDto>

    @GET("api/puntos")
    suspend fun puntos(): List<PuntoDto>

    @POST("api/puntos")
    suspend fun crearPunto(@Body punto: PuntoDto): PuntoDto

    @PUT("api/puntos/{codigo}")
    suspend fun actualizarPunto(@Path("codigo") codigo: String, @Body punto: PuntoDto): PuntoDto

    @DELETE("api/puntos/{codigo}")
    suspend fun eliminarPunto(@Path("codigo") codigo: String): Response<Unit>

    /** granjas = "G1,G2"; desde = fecha en milisegundos. */
    @GET("api/mediciones")
    suspend fun mediciones(@Query("granjas") granjas: String, @Query("desde") desde: Long): List<MedicionDto>

    @POST("api/mediciones")
    suspend fun registrarMedicion(@Body medicion: MedicionDto): MedicionDto

    /** Pide al "sistema de monitoreo" una lectura nueva por punto (simulación de sensores). */
    @POST("api/mediciones/lecturas")
    suspend fun solicitarLecturas(@Query("granjas") granjas: String): List<MedicionDto>
}

/** Microservicio propio ms-alertas (puerto 8082): alertas y acciones correctivas. */
interface AlertasApiService {

    @GET("api/alertas")
    suspend fun alertas(@Query("granjas") granjas: String): List<AlertaDto>

    @PUT("api/alertas/{id}/cerrar")
    suspend fun cerrarAlerta(@Path("id") id: Long, @Body request: CierreRequest): AlertaDto

    @GET("api/alertas/{id}/acciones")
    suspend fun acciones(@Path("id") alertaId: Long): List<AccionDto>

    @POST("api/alertas/{id}/acciones")
    suspend fun crearAccion(@Path("id") alertaId: Long, @Body accion: AccionDto): AccionDto

    @PUT("api/acciones/{id}")
    suspend fun actualizarAccion(@Path("id") id: Long, @Body accion: AccionDto): AccionDto

    @DELETE("api/acciones/{id}")
    suspend fun eliminarAccion(@Path("id") id: Long): Response<Unit>
}

/** API EXTERNA Open-Meteo (gratuita, sin API key): clima actual en la ubicación de la granja. */
interface OpenMeteoService {

    @GET("v1/forecast")
    suspend fun climaActual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") variables: String = "temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m",
        @Query("timezone") zonaHoraria: String = "auto"
    ): ClimaResponse
}

/** Microservicio propio ms-usuarios (puerto 8083): cuentas, roles y recuperación de contraseña. */
interface UsuariosApiService {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): UsuarioDto

    @POST("api/auth/registro")
    suspend fun registrar(@Body request: RegistroRequest): UsuarioDto

    @GET("api/auth/pregunta")
    suspend fun pregunta(@Query("email") email: String): PreguntaDto

    @POST("api/auth/recuperar")
    suspend fun recuperar(@Body request: RecuperarRequest): Response<Unit>

    /** Solo administrador: el encabezado dice quién hace la petición (el servidor revisa su rol). */
    @GET("api/usuarios")
    suspend fun usuarios(@Header("X-Usuario-Id") adminId: Long): List<UsuarioDto>

    @PUT("api/usuarios/{id}")
    suspend fun actualizarUsuario(
        @Header("X-Usuario-Id") adminId: Long,
        @Path("id") id: Long,
        @Body cambio: CambioUsuarioRequest
    ): UsuarioDto

    /** Modificación de perfil: el encabezado debe ser el mismo usuario que se modifica. */
    @PUT("api/usuarios/{id}/perfil")
    suspend fun actualizarPerfil(
        @Header("X-Usuario-Id") usuarioId: Long,
        @Path("id") id: Long,
        @Body cambio: CambioPerfilRequest
    ): UsuarioDto
}

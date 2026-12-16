package cl.duoc.cloroenlinea.data.remote

import cl.duoc.cloroenlinea.BuildConfig
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Crea los clientes Retrofit. Hay uno por servidor porque cada uno tiene su propia URL base:
 *  - ms-monitoreo  → BuildConfig.MS_MONITOREO_URL (ej: http://10.0.2.2:8081/)
 *  - ms-alertas    → BuildConfig.MS_ALERTAS_URL   (ej: http://10.0.2.2:8082/)
 *  - ms-usuarios   → BuildConfig.MS_USUARIOS_URL  (ej: http://10.0.2.2:8083/)
 *  - Open-Meteo    → https://api.open-meteo.com/  (API externa)
 */
object RetrofitClient {

    /** OkHttp hace la conexión HTTP. El interceptor imprime cada petición en el Logcat. */
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            })
            .build()
    }

    fun <T> crear(baseUrl: String, servicio: Class<T>): T =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create()) // JSON <-> objetos Kotlin
            .build()
            .create(servicio)

    val monitoreo: MonitoreoApiService by lazy { crear(BuildConfig.MS_MONITOREO_URL, MonitoreoApiService::class.java) }
    val alertas: AlertasApiService by lazy { crear(BuildConfig.MS_ALERTAS_URL, AlertasApiService::class.java) }
    val usuarios: UsuariosApiService by lazy { crear(BuildConfig.MS_USUARIOS_URL, UsuariosApiService::class.java) }
    val openMeteo: OpenMeteoService by lazy { crear(BuildConfig.OPEN_METEO_URL, OpenMeteoService::class.java) }
}

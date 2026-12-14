package cl.duoc.cloroenlinea.data.repository

import cl.duoc.cloroenlinea.data.remote.OpenMeteoService
import cl.duoc.cloroenlinea.data.remote.ResultadoApi
import cl.duoc.cloroenlinea.data.remote.RetrofitClient
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Prueba de la API EXTERNA con un servidor HTTP falso (MockWebServer).
 * Aquí NO se mockea Retrofit: se usa el cliente real y se verifica que arme bien la URL
 * y que convierta bien el JSON de Open-Meteo. El "servidor" responde lo que nosotros definimos.
 */
class ClimaRepositoryTest {

    private lateinit var servidor: MockWebServer
    private lateinit var repo: ClimaRepository

    @Before
    fun preparar() {
        servidor = MockWebServer()
        servidor.start()
        val api = RetrofitClient.crear(servidor.url("/").toString(), OpenMeteoService::class.java)
        repo = ClimaRepository(api)
    }

    @After
    fun cerrar() = servidor.shutdown()

    @Test
    fun convierteLaRespuestaDeOpenMeteo() = runTest {
        servidor.enqueue(
            MockResponse().setBody(
                """{"latitude":-33.68,"longitude":-71.21,"current":{"time":"2026-11-26T14:00","temperature_2m":29.4,
                   "relative_humidity_2m":35,"weather_code":0,"wind_speed_10m":12.0}}"""
            )
        )

        val r = repo.obtenerClima(-33.68, -71.21)

        val clima = (r as ResultadoApi.Exito).datos
        assertEquals(29.4, clima.temperatura, 0.001)
        assertEquals("Despejado", clima.descripcion)
        assertEquals("14:00", clima.hora)
        assertTrue(clima.calorAlto)
        val url = servidor.takeRequest().requestUrl!!
        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("-33.68", url.queryParameter("latitude"))
    }

    @Test
    fun respuestaSinDatosOConError() = runTest {
        servidor.enqueue(MockResponse().setBody("""{"current":null}"""))
        assertTrue(repo.obtenerClima(0.0, 0.0) is ResultadoApi.Error)

        servidor.enqueue(MockResponse().setResponseCode(400).setBody("""{"reason":"Latitud inválida"}"""))
        assertEquals(400, (repo.obtenerClima(0.0, 0.0) as ResultadoApi.Error).codigo)
    }

    @Test
    fun servidorApagadoEsSinConexion() = runTest {
        servidor.shutdown()
        assertEquals(ResultadoApi.SinConexion, repo.obtenerClima(0.0, 0.0))
    }

    @Test
    fun temperaturaNormalNoEsCalorAlto() {
        assertFalse(Clima(20.0, 50, 5.0, "Nublado", null).calorAlto)
    }
}

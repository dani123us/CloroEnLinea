package cl.duoc.cloroenlinea.domain

import cl.duoc.cloroenlinea.domain.validacion.Validadores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Las validaciones están fuera de la UI, por eso se pueden probar así de simple. */
class ValidadoresTest {

    @Test
    fun email() {
        assertNotNull(Validadores.validarEmail(""))
        assertNotNull(Validadores.validarEmail("operario"))
        assertNotNull(Validadores.validarEmail("operario@cloro"))
        assertNull(Validadores.validarEmail("operario@cloro.cl"))
    }

    @Test
    fun password() {
        assertNotNull(Validadores.validarPassword(""))
        assertNotNull(Validadores.validarPassword("12345"))
        assertNull(Validadores.validarPassword("Cloro123"))
    }

    @Test
    fun nivelDeCloro() {
        assertNotNull(Validadores.validarNivelCloro(""))
        assertNotNull(Validadores.validarNivelCloro("abc"))
        assertNotNull(Validadores.validarNivelCloro("3,555"))   // más de 2 decimales
        assertNotNull(Validadores.validarNivelCloro("12"))      // fuera del instrumento
        assertNotNull(Validadores.validarNivelCloro("-1"))
        assertNull(Validadores.validarNivelCloro("3,50"))
        assertNull(Validadores.validarNivelCloro("3.5"))
        assertNull(Validadores.validarNivelCloro("0"))
    }

    @Test
    fun puntoYObservacion() {
        assertNotNull(Validadores.validarPunto(null))
        assertNotNull(Validadores.validarPunto(""))
        assertNull(Validadores.validarPunto("G1-BB-02"))
        assertNull(Validadores.validarObservacion("ok"))
        assertNotNull(Validadores.validarObservacion("x".repeat(201)))
    }

    @Test
    fun filtroDecimalAceptaSoloUnSeparador() {
        assertEquals("3,55", Validadores.filtrarDecimal("3.5.5"))
        assertEquals("12", Validadores.filtrarDecimal("1a2"))
    }

    @Test
    fun accionCorrectivaYCierre() {
        assertNotNull(Validadores.validarTipoAccion(null))
        assertNull(Validadores.validarTipoAccion("Purga"))
        assertNotNull(Validadores.validarDescripcionAccion(""))
        assertNotNull(Validadores.validarDescripcionAccion("corto"))
        assertNotNull(Validadores.validarDescripcionAccion("x".repeat(301)))
        assertNull(Validadores.validarDescripcionAccion("Se ajustó la bomba dosificadora"))
        assertNotNull(Validadores.validarComentarioCierre(""))
        assertNotNull(Validadores.validarComentarioCierre("ok"))
        assertNull(Validadores.validarComentarioCierre("Verificado en terreno"))
    }

    @Test
    fun puntoDeMedicion() {
        assertNotNull(Validadores.validarCodigoPunto(""))
        assertNotNull(Validadores.validarCodigoPunto("G1-bb-4"))
        assertNull(Validadores.validarCodigoPunto("G1-BB-04"))
        assertNotNull(Validadores.validarObligatorio(" ", "El galpón"))
        assertNull(Validadores.validarObligatorio("Galpón 4", "El galpón"))
        assertNotNull(Validadores.validarSeleccion(null, "la granja"))
        assertNull(Validadores.validarSeleccion("G1", "la granja"))
    }

    @Test
    fun coordenadas() {
        assertNotNull(Validadores.validarLatitud(""))
        assertNotNull(Validadores.validarLatitud("abc"))
        assertNotNull(Validadores.validarLatitud("-91"))
        assertNull(Validadores.validarLatitud("-33,6891"))
        assertNotNull(Validadores.validarLongitud("181"))
        assertNull(Validadores.validarLongitud("-71.2153"))
    }

    @Test
    fun registroDeUsuario() {
        assertNotNull(Validadores.validarNombre(""))
        assertNotNull(Validadores.validarNombre("Al"))
        assertNotNull(Validadores.validarNombre("Ana 123"))
        assertNotNull(Validadores.validarNombre("A".repeat(61)))
        assertNull(Validadores.validarNombre("Ana Pérez"))

        assertNotNull(Validadores.validarPasswordNueva("abc"))       // muy corta
        assertNotNull(Validadores.validarPasswordNueva("solotexto"))  // sin números
        assertNotNull(Validadores.validarPasswordNueva("123456"))     // sin letras
        assertNull(Validadores.validarPasswordNueva("Cloro123"))

        assertNotNull(Validadores.validarConfirmacion("Cloro123", ""))
        assertEquals("Las contraseñas no coinciden", Validadores.validarConfirmacion("Cloro123", "Cloro124"))
        assertNull(Validadores.validarConfirmacion("Cloro123", "Cloro123"))

        assertNotNull(Validadores.validarRespuestaSeguridad(" "))
        assertNotNull(Validadores.validarRespuestaSeguridad("a"))
        assertNull(Validadores.validarRespuestaSeguridad("cloro"))
    }

    @Test
    fun cambioDeContrasenaEnPerfil() {
        assertNotNull(Validadores.validarCambioPassword("Cloro123", "abc"))       // muy corta
        assertNotNull(Validadores.validarCambioPassword("Cloro123", "solotexto")) // sin números
        assertNotNull(Validadores.validarCambioPassword("Cloro123", "Cloro123"))  // igual a la actual
        assertNull(Validadores.validarCambioPassword("Cloro123", "Nueva456"))
    }
}

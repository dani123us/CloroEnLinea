package cl.duoc.cloroenlinea.domain

import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.Rol
import cl.duoc.cloroenlinea.domain.model.TipoDesviacion
import cl.duoc.cloroenlinea.domain.model.UsuarioSesion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de los rangos del caso y de los permisos por rol. Se ejecutan con: ./gradlew test */
class ReglasCloroTest {

    @Test
    fun valoresNormales() {
        assertEquals(EstadoCloro.NORMAL, ReglasCloro.evaluar(3.0))
        assertEquals(EstadoCloro.NORMAL, ReglasCloro.evaluar(4.25))
        assertEquals(EstadoCloro.NORMAL, ReglasCloro.evaluar(5.0))
    }

    @Test
    fun valoresEnAdvertencia() {
        assertEquals(EstadoCloro.ADVERTENCIA, ReglasCloro.evaluar(2.0))
        assertEquals(EstadoCloro.ADVERTENCIA, ReglasCloro.evaluar(2.99))
        assertEquals(EstadoCloro.ADVERTENCIA, ReglasCloro.evaluar(5.01))
        assertEquals(EstadoCloro.ADVERTENCIA, ReglasCloro.evaluar(6.0))
    }

    @Test
    fun valoresCriticos() {
        assertEquals(EstadoCloro.CRITICO, ReglasCloro.evaluar(1.99))
        assertEquals(EstadoCloro.CRITICO, ReglasCloro.evaluar(0.0))
        assertEquals(EstadoCloro.CRITICO, ReglasCloro.evaluar(6.01))
    }

    @Test
    fun rangoConfigurable() {
        val estricto = RangoCloro(minNormal = 3.5, maxNormal = 4.5)
        assertEquals(EstadoCloro.ADVERTENCIA, ReglasCloro.evaluar(4.8, estricto))
        assertEquals(TipoDesviacion.ALTO, ReglasCloro.tipoDesviacion(4.8, estricto))
    }

    @Test
    fun tipoDeDesviacionYAccionSugerida() {
        assertEquals(TipoDesviacion.BAJO, ReglasCloro.tipoDesviacion(1.5))
        assertEquals(TipoDesviacion.BAJO, ReglasCloro.tipoDesviacion(2.8))
        assertEquals(TipoDesviacion.ALTO, ReglasCloro.tipoDesviacion(5.2))
        assertNull(ReglasCloro.tipoDesviacion(4.0))
        assertNotEquals(ReglasCloro.accionSugerida(TipoDesviacion.BAJO), ReglasCloro.accionSugerida(TipoDesviacion.ALTO))
        assertTrue(ReglasCloro.TIPOS_ACCION.isNotEmpty())
    }

    @Test
    fun permisosPorRol() {
        val operario = UsuarioSesion(1, "A", "a@cloro.cl", Rol.OPERARIO, listOf("G1"))
        val supervisor = operario.copy(rol = Rol.SUPERVISOR)
        val jefatura = operario.copy(rol = Rol.JEFATURA)

        assertTrue(operario.puedeRegistrarMediciones)
        assertFalse(operario.puedeCerrarAlertas)
        assertFalse(operario.veResumen)
        assertFalse(operario.puedeAdministrarPuntos)

        assertTrue(supervisor.puedeCerrarAlertas)
        assertTrue(supervisor.puedeAdministrarPuntos)

        assertFalse(jefatura.puedeRegistrarMediciones)
        assertTrue(jefatura.veResumen)
    }

    @Test
    fun hashDeContrasenaNoEsTextoPlano() {
        val hash = Seguridad.hashPassword("Operario@Cloro.cl ", "Cloro123")
        assertEquals(64, hash.length)
        assertNotEquals("Cloro123", hash)
        assertEquals(hash, Seguridad.hashPassword("operario@cloro.cl", "Cloro123")) // ignora mayúsculas y espacios
    }
}

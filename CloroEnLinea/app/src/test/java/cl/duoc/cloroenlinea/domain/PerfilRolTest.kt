package cl.duoc.cloroenlinea.domain

import cl.duoc.cloroenlinea.domain.model.PerfilAdministrador
import cl.duoc.cloroenlinea.domain.model.PerfilJefatura
import cl.duoc.cloroenlinea.domain.model.PerfilOperario
import cl.duoc.cloroenlinea.domain.model.PerfilRol
import cl.duoc.cloroenlinea.domain.model.PerfilSupervisor
import cl.duoc.cloroenlinea.domain.model.Rol
import cl.duoc.cloroenlinea.util.Datos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Herencia y polimorfismo: cada subclase de PerfilRol responde distinto a la misma pregunta. */
class PerfilRolTest {

    @Test
    fun cadaRolTieneSuSubclase() {
        assertSame(PerfilOperario, PerfilRol.de(Rol.OPERARIO))
        assertSame(PerfilSupervisor, PerfilRol.de(Rol.SUPERVISOR))
        assertSame(PerfilJefatura, PerfilRol.de(Rol.JEFATURA))
        assertSame(PerfilAdministrador, PerfilRol.de(Rol.ADMINISTRADOR))
        Rol.entries.forEach { assertEquals(it, PerfilRol.de(it).rol) }
    }

    @Test
    fun losCuatroRolesTienenPrivilegiosDistintos() {
        val privilegios = Rol.entries.map { PerfilRol.de(it).privilegios() }
        assertEquals(4, privilegios.toSet().size) // ningún par de roles tiene los mismos permisos

        assertEquals(listOf("Registrar mediciones y acciones correctivas"), PerfilOperario.privilegios())
        assertEquals(4, PerfilSupervisor.privilegios().size)
        assertEquals(listOf("Gestionar usuarios y roles"), PerfilAdministrador.privilegios())
        Rol.entries.forEach { assertTrue(PerfilRol.de(it).descripcion.isNotBlank()) }
    }

    @Test
    fun laSesionDelegaLosPermisosEnSuPerfil() {
        with(Datos.operario) {
            assertTrue(puedeRegistrarMediciones); assertFalse(puedeCerrarAlertas); assertFalse(veResumen)
            assertFalse(puedeAdministrarPuntos); assertFalse(puedeGestionarUsuarios)
        }
        with(Datos.supervisor) {
            assertTrue(puedeRegistrarMediciones); assertTrue(puedeCerrarAlertas); assertTrue(veResumen)
            assertTrue(puedeAdministrarPuntos); assertFalse(puedeGestionarUsuarios)
        }
        with(Datos.jefatura) {
            assertFalse(puedeRegistrarMediciones); assertFalse(puedeCerrarAlertas); assertTrue(veResumen)
            assertTrue(puedeAdministrarPuntos); assertFalse(puedeGestionarUsuarios)
        }
        with(Datos.administrador) {
            assertFalse(puedeRegistrarMediciones); assertFalse(puedeCerrarAlertas); assertFalse(veResumen)
            assertFalse(puedeAdministrarPuntos); assertTrue(puedeGestionarUsuarios)
        }
    }

    @Test
    fun hashDeLaRespuestaIgnoraMayusculasYEspacios() {
        assertEquals(Seguridad.hashRespuesta("a@b.cl", "cloro"), Seguridad.hashRespuesta("A@B.cl", "  CLORO "))
    }
}

package cl.duoc.cloro.usuarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.cloro.usuarios.dto.Dtos.CambioPerfilRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.CambioUsuarioRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.LoginRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.RecuperarRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.RegistroRequest;
import cl.duoc.cloro.usuarios.model.Rol;
import cl.duoc.cloro.usuarios.model.Usuario;
import cl.duoc.cloro.usuarios.repository.UsuarioRepository;
import cl.duoc.cloro.usuarios.service.NegocioException;
import cl.duoc.cloro.usuarios.service.UsuarioService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

/** Pruebas de las reglas de usuarios. El repositorio se simula con Mockito (sin base de datos). */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository repository;
    UsuarioService service;

    @BeforeEach
    void preparar() {
        service = new UsuarioService(repository);
    }

    private Usuario usuario(long id, String email, Rol rol) {
        return new Usuario(id, "Nombre", email, UsuarioService.hash(email, "Cloro123"), rol,
                "¿Mascota?", UsuarioService.hashRespuesta(email, "cloro"), List.of("G1"));
    }

    @Test
    void hashIgualAlDeLaApp() {
        // Mismo resultado que Seguridad.hashPassword("operario@cloro.cl", "Cloro123") en Kotlin
        assertEquals(UsuarioService.hash("operario@cloro.cl", "Cloro123"), UsuarioService.hash("  OPERARIO@cloro.cl ", "Cloro123"));
        assertEquals(64, UsuarioService.hash("a@b.cl", "x").length());
    }

    @Test
    void loginCorrectoIncorrectoYDesactivado() {
        Usuario u = usuario(1, "operario@cloro.cl", Rol.OPERARIO);
        when(repository.findByEmail("operario@cloro.cl")).thenReturn(Optional.of(u));

        assertEquals(1L, service.login(new LoginRequest("Operario@cloro.cl", "Cloro123")).getId());

        NegocioException mala = assertThrows(NegocioException.class,
                () -> service.login(new LoginRequest("operario@cloro.cl", "otra")));
        assertEquals(HttpStatus.UNAUTHORIZED, mala.getEstado());

        u.setActivo(false);
        NegocioException desactivada = assertThrows(NegocioException.class,
                () -> service.login(new LoginRequest("operario@cloro.cl", "Cloro123")));
        assertEquals(HttpStatus.FORBIDDEN, desactivada.getEstado());
    }

    @Test
    void registroCreaOperarioConIdSiguiente() {
        when(repository.existsByEmail("nuevo@cloro.cl")).thenReturn(false);
        when(repository.maxId()).thenReturn(16L);
        when(repository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        Usuario u = service.registrar(new RegistroRequest(" Ana Pérez ", "Nuevo@Cloro.cl", "secreta1", "G2", "¿Mascota?", "Firulais"));

        assertEquals(17L, u.getId());
        assertEquals("Ana Pérez", u.getNombre());
        assertEquals("nuevo@cloro.cl", u.getEmail());
        assertEquals(Rol.OPERARIO, u.getRol());            // nunca se registra con más privilegios
        assertEquals(List.of("G2"), u.getGranjaIds());
        assertEquals(UsuarioService.hash("nuevo@cloro.cl", "secreta1"), u.getPasswordHash());
    }

    @Test
    void registroConCorreoRepetidoDa409() {
        when(repository.existsByEmail("operario@cloro.cl")).thenReturn(true);
        NegocioException e = assertThrows(NegocioException.class,
                () -> service.registrar(new RegistroRequest("Ana", "operario@cloro.cl", "secreta1", "G1", "p", "r1")));
        assertEquals(HttpStatus.CONFLICT, e.getEstado());
        verify(repository, never()).save(any());
    }

    @Test
    void recuperarConRespuestaCorrectaCambiaLaContrasena() {
        Usuario u = usuario(1, "operario@cloro.cl", Rol.OPERARIO);
        when(repository.findByEmail("operario@cloro.cl")).thenReturn(Optional.of(u));

        assertEquals("¿Mascota?", service.preguntaDe("operario@cloro.cl"));

        NegocioException mala = assertThrows(NegocioException.class,
                () -> service.recuperar(new RecuperarRequest("operario@cloro.cl", "perro", "nueva123")));
        assertEquals(HttpStatus.BAD_REQUEST, mala.getEstado());

        service.recuperar(new RecuperarRequest("operario@cloro.cl", "  CLORO ", "nueva123")); // ignora mayúsculas/espacios
        assertEquals(UsuarioService.hash("operario@cloro.cl", "nueva123"), u.getPasswordHash());
        verify(repository).save(u);
    }

    @Test
    void correoInexistenteDa404() {
        when(repository.findByEmail("nadie@cloro.cl")).thenReturn(Optional.empty());
        NegocioException e = assertThrows(NegocioException.class, () -> service.preguntaDe("nadie@cloro.cl"));
        assertEquals(HttpStatus.NOT_FOUND, e.getEstado());
    }

    @Test
    void soloElAdministradorGestionaUsuarios() {
        Usuario admin = usuario(16, "admin@cloro.cl", Rol.ADMINISTRADOR);
        Usuario supervisor = usuario(10, "supervisor@cloro.cl", Rol.SUPERVISOR);
        Usuario operario = usuario(1, "operario@cloro.cl", Rol.OPERARIO);
        when(repository.findById(16L)).thenReturn(Optional.of(admin));
        when(repository.findById(10L)).thenReturn(Optional.of(supervisor));
        when(repository.findById(1L)).thenReturn(Optional.of(operario));
        when(repository.findAllByOrderByIdAsc()).thenReturn(List.of(operario, supervisor, admin));
        when(repository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        assertEquals(3, service.listar(16L).size());
        NegocioException sinPermiso = assertThrows(NegocioException.class, () -> service.listar(10L));
        assertEquals(HttpStatus.FORBIDDEN, sinPermiso.getEstado());
        assertThrows(NegocioException.class, () -> service.listar(null));

        Usuario cambiado = service.actualizar(16L, 1L, new CambioUsuarioRequest(Rol.JEFATURA, true));
        assertEquals(Rol.JEFATURA, cambiado.getRol());
        assertEquals(UsuarioService.TODAS_LAS_GRANJAS, cambiado.getGranjaIds()); // jefatura ve todas

        service.actualizar(16L, 10L, new CambioUsuarioRequest(Rol.SUPERVISOR, false));
        assertTrue(!supervisor.isActivo());

        NegocioException propio = assertThrows(NegocioException.class,
                () -> service.actualizar(16L, 16L, new CambioUsuarioRequest(Rol.OPERARIO, true)));
        assertEquals(HttpStatus.CONFLICT, propio.getEstado());

        when(repository.findById(99L)).thenReturn(Optional.empty());
        NegocioException noExiste = assertThrows(NegocioException.class,
                () -> service.actualizar(16L, 99L, new CambioUsuarioRequest(Rol.OPERARIO, true)));
        assertEquals(HttpStatus.NOT_FOUND, noExiste.getEstado());
    }

    @Test
    void modificarPerfilCambiaNombreYContrasena() {
        Usuario u = usuario(1, "operario@cloro.cl", Rol.OPERARIO);
        when(repository.findById(1L)).thenReturn(Optional.of(u));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        Usuario r = service.actualizarPerfil(1L, 1L, new CambioPerfilRequest("  Camila   Rojas ", "Cloro123", "Nueva456"));

        assertEquals("Camila Rojas", r.getNombre());
        assertEquals(UsuarioService.hash("operario@cloro.cl", "Nueva456"), r.getPasswordHash());
    }

    @Test
    void modificarPerfilSoloNombreNoTocaLaContrasena() {
        Usuario u = usuario(1, "operario@cloro.cl", Rol.OPERARIO);
        when(repository.findById(1L)).thenReturn(Optional.of(u));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));

        Usuario r = service.actualizarPerfil(1L, 1L, new CambioPerfilRequest("Camila Rojas", null, null));

        assertEquals(UsuarioService.hash("operario@cloro.cl", "Cloro123"), r.getPasswordHash());
    }

    @Test
    void modificarPerfilRechazaContrasenaActualIncorrectaYOtroUsuario() {
        Usuario u = usuario(1, "operario@cloro.cl", Rol.OPERARIO);
        when(repository.findById(1L)).thenReturn(Optional.of(u));

        NegocioException e = assertThrows(NegocioException.class,
                () -> service.actualizarPerfil(1L, 1L, new CambioPerfilRequest("Camila", "otra123", "Nueva456")));
        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());

        NegocioException ajeno = assertThrows(NegocioException.class,
                () -> service.actualizarPerfil(2L, 1L, new CambioPerfilRequest("Camila", null, null)));
        assertEquals(HttpStatus.FORBIDDEN, ajeno.getEstado());
        verify(repository, never()).save(any());
    }
}

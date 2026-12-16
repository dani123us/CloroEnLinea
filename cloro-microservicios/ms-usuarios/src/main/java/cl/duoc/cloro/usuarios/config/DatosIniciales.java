package cl.duoc.cloro.usuarios.config;

import static cl.duoc.cloro.usuarios.service.UsuarioService.TODAS_LAS_GRANJAS;
import static cl.duoc.cloro.usuarios.service.UsuarioService.hash;
import static cl.duoc.cloro.usuarios.service.UsuarioService.hashRespuesta;

import cl.duoc.cloro.usuarios.model.Rol;
import cl.duoc.cloro.usuarios.model.Usuario;
import cl.duoc.cloro.usuarios.repository.UsuarioRepository;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Carga los 16 usuarios de prueba la primera vez (mismos ids y correos que la app).
 * Contraseña de todos: Cloro123. Pregunta de seguridad de todos: mascota, respuesta "cloro".
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    public static final String PASSWORD_DEMO = "Cloro123";
    public static final String PREGUNTA_DEMO = "¿Cómo se llamaba tu primera mascota?";
    public static final String RESPUESTA_DEMO = "cloro";

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

    private final UsuarioRepository repository;

    public DatosIniciales(UsuarioRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;
        List<Usuario> usuarios = new ArrayList<>();
        usuarios.add(usuario(1L, "Camila Rojas", "operario@cloro.cl", Rol.OPERARIO, List.of("G1")));
        usuarios.add(usuario(2L, "Diego Fuentes", "operario2@cloro.cl", Rol.OPERARIO, List.of("G1")));
        usuarios.add(usuario(3L, "Valentina Soto", "operario3@cloro.cl", Rol.OPERARIO, List.of("G2")));
        usuarios.add(usuario(4L, "Matías Herrera", "operario4@cloro.cl", Rol.OPERARIO, List.of("G2")));
        usuarios.add(usuario(5L, "Fernanda Muñoz", "operario5@cloro.cl", Rol.OPERARIO, List.of("G3")));
        usuarios.add(usuario(6L, "Benjamín Castro", "operario6@cloro.cl", Rol.OPERARIO, List.of("G3")));
        usuarios.add(usuario(7L, "Javiera Pizarro", "operario7@cloro.cl", Rol.OPERARIO, List.of("G1", "G2")));
        usuarios.add(usuario(8L, "Tomás Navarro", "operario8@cloro.cl", Rol.OPERARIO, List.of("G2", "G3")));
        usuarios.add(usuario(9L, "Isidora Vega", "operario9@cloro.cl", Rol.OPERARIO, List.of("G3")));
        usuarios.add(usuario(10L, "Rodrigo Silva", "supervisor@cloro.cl", Rol.SUPERVISOR, List.of("G1", "G2")));
        usuarios.add(usuario(11L, "Paula Contreras", "supervisor2@cloro.cl", Rol.SUPERVISOR, List.of("G3")));
        usuarios.add(usuario(12L, "Andrés Morales", "supervisor3@cloro.cl", Rol.SUPERVISOR, List.of("G1")));
        usuarios.add(usuario(13L, "Carolina Díaz", "supervisor4@cloro.cl", Rol.SUPERVISOR, List.of("G2", "G3")));
        usuarios.add(usuario(14L, "Patricio Reyes", "jefatura@cloro.cl", Rol.JEFATURA, TODAS_LAS_GRANJAS));
        usuarios.add(usuario(15L, "Mónica Álvarez", "jefatura2@cloro.cl", Rol.JEFATURA, TODAS_LAS_GRANJAS));
        usuarios.add(usuario(16L, "Sofía Ramírez", "admin@cloro.cl", Rol.ADMINISTRADOR, TODAS_LAS_GRANJAS));
        repository.saveAll(usuarios);
        log.info("Datos iniciales cargados: {} usuarios", usuarios.size());
    }

    private static Usuario usuario(Long id, String nombre, String email, Rol rol, List<String> granjas) {
        return new Usuario(id, nombre, email, hash(email, PASSWORD_DEMO), rol,
                PREGUNTA_DEMO, hashRespuesta(email, RESPUESTA_DEMO), granjas);
    }
}

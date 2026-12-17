package cl.duoc.cloro.usuarios.service;

import cl.duoc.cloro.usuarios.dto.Dtos.CambioPerfilRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.CambioUsuarioRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.LoginRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.RecuperarRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.RegistroRequest;
import cl.duoc.cloro.usuarios.model.Rol;
import cl.duoc.cloro.usuarios.model.Usuario;
import cl.duoc.cloro.usuarios.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas de negocio de usuarios: login, registro, recuperación y gestión por el administrador. */
@Service
public class UsuarioService {

    /** Jefatura y Administrador ven todas las granjas. */
    public static final List<String> TODAS_LAS_GRANJAS = List.of("G1", "G2", "G3");

    private final UsuarioRepository repository;

    public UsuarioService(UsuarioRepository repository) {
        this.repository = repository;
    }

    // ---------- Inicio de sesión ----------

    public Usuario login(LoginRequest r) {
        String email = normalizar(r.email());
        Usuario u = repository.findByEmail(email).orElse(null);
        if (u == null || !u.getPasswordHash().equals(hash(email, r.password()))) {
            throw new NegocioException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }
        if (!u.isActivo()) {
            throw new NegocioException(HttpStatus.FORBIDDEN, "Tu cuenta está desactivada. Contacta al administrador.");
        }
        return u;
    }

    // ---------- Registro ----------

    /** Toda cuenta nueva parte como OPERARIO: solo el administrador puede darle más privilegios. */
    @Transactional
    public Usuario registrar(RegistroRequest r) {
        String email = normalizar(r.email());
        if (repository.existsByEmail(email)) {
            throw new NegocioException(HttpStatus.CONFLICT, "Ya existe una cuenta con el correo " + email);
        }
        Usuario nuevo = new Usuario(
                repository.maxId() + 1, r.nombre().trim(), email, hash(email, r.password()), Rol.OPERARIO,
                r.pregunta().trim(), hashRespuesta(email, r.respuesta()), List.of(r.granjaId()));
        return repository.save(nuevo);
    }

    // ---------- Recuperación de contraseña ----------

    public String preguntaDe(String email) {
        return buscarPorEmail(email).getPreguntaSeguridad();
    }

    @Transactional
    public void recuperar(RecuperarRequest r) {
        Usuario u = buscarPorEmail(r.email());
        if (!u.getRespuestaHash().equals(hashRespuesta(u.getEmail(), r.respuesta()))) {
            throw new NegocioException(HttpStatus.BAD_REQUEST, "La respuesta de seguridad no es correcta");
        }
        u.setPasswordHash(hash(u.getEmail(), r.nuevaPassword()));
        repository.save(u);
    }

    // ---------- Modificación de perfil (cada usuario el suyo) ----------

    @Transactional
    public Usuario actualizarPerfil(Long usuarioId, Long id, CambioPerfilRequest r) {
        if (usuarioId == null || !usuarioId.equals(id)) {
            throw new NegocioException(HttpStatus.FORBIDDEN, "Solo puedes modificar tu propio perfil");
        }
        Usuario u = repository.findById(id)
                .orElseThrow(() -> new NegocioException(HttpStatus.NOT_FOUND, "No existe el usuario " + id));
        if (r.passwordNueva() != null && !r.passwordNueva().isBlank()) {
            if (r.passwordActual() == null || !u.getPasswordHash().equals(hash(u.getEmail(), r.passwordActual()))) {
                throw new NegocioException(HttpStatus.BAD_REQUEST, "La contraseña actual no es correcta");
            }
            u.setPasswordHash(hash(u.getEmail(), r.passwordNueva()));
        }
        u.setNombre(r.nombre().trim().replaceAll("\\s+", " "));
        return repository.save(u);
    }

    // ---------- Gestión de usuarios (solo ADMINISTRADOR) ----------

    public List<Usuario> listar(Long adminId) {
        exigirAdministrador(adminId);
        return repository.findAllByOrderByIdAsc();
    }

    @Transactional
    public Usuario actualizar(Long adminId, Long id, CambioUsuarioRequest r) {
        exigirAdministrador(adminId);
        if (adminId.equals(id)) {
            throw new NegocioException(HttpStatus.CONFLICT, "No puedes cambiar tu propio rol ni desactivar tu cuenta");
        }
        Usuario u = repository.findById(id)
                .orElseThrow(() -> new NegocioException(HttpStatus.NOT_FOUND, "No existe el usuario " + id));
        u.setRol(r.rol());
        u.setActivo(r.activo());
        if (r.rol() == Rol.JEFATURA || r.rol() == Rol.ADMINISTRADOR) {
            u.setGranjaIds(TODAS_LAS_GRANJAS);
        }
        return repository.save(u);
    }

    private void exigirAdministrador(Long adminId) {
        boolean esAdmin = adminId != null && repository.findById(adminId)
                .map(u -> u.getRol() == Rol.ADMINISTRADOR && u.isActivo())
                .orElse(false);
        if (!esAdmin) {
            throw new NegocioException(HttpStatus.FORBIDDEN, "Solo un administrador puede gestionar usuarios");
        }
    }

    private Usuario buscarPorEmail(String email) {
        return repository.findByEmail(normalizar(email))
                .orElseThrow(() -> new NegocioException(HttpStatus.NOT_FOUND, "No existe una cuenta con ese correo"));
    }

    // ---------- Hash (igual al de la app: SHA-256 de "correo:texto") ----------

    public static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    public static String hash(String email, String texto) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest((normalizar(email) + ":" + texto).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }

    /** La respuesta se compara sin importar mayúsculas ni espacios extra. */
    public static String hashRespuesta(String email, String respuesta) {
        return hash(email, respuesta.trim().toLowerCase(Locale.ROOT));
    }
}

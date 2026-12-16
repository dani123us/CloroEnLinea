package cl.duoc.cloro.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio de USUARIOS (puerto 8083).
 * Responsable de: registro, inicio de sesión, recuperación de contraseña
 * y gestión de usuarios y roles por parte del administrador.
 */
@SpringBootApplication
public class MsUsuariosApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsUsuariosApplication.class, args);
    }
}

package cl.duoc.cloro.alertas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio de ALERTAS (puerto 8082).
 * Responsable de: detectar desviaciones (alertas), acciones correctivas y cierre de alertas.
 */
@SpringBootApplication
public class MsAlertasApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsAlertasApplication.class, args);
    }
}

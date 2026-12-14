package cl.duoc.cloro.monitoreo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservicio de MONITOREO (puerto 8081).
 * Responsable de: granjas, puntos de medición y mediciones de cloro libre.
 * Simula además el "sistema de monitoreo" que entrega lecturas nuevas.
 */
@SpringBootApplication
public class MsMonitoreoApplication {
    public static void main(String[] args) {
        SpringApplication.run(MsMonitoreoApplication.class, args);
    }
}

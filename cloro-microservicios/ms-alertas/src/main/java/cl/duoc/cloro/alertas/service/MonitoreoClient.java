package cl.duoc.cloro.alertas.service;

import cl.duoc.cloro.alertas.dto.Dtos.UltimaMedicion;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Comunicación ENTRE microservicios: ms-alertas le pregunta a ms-monitoreo
 * cuál es la última medición de un punto (necesario para cerrar una alerta).
 */
@Component
public class MonitoreoClient {

    private final RestClient restClient;

    public MonitoreoClient(@Value("${servicios.monitoreo.url}") String urlMonitoreo) {
        this.restClient = RestClient.builder().baseUrl(urlMonitoreo).build();
    }

    /**
     * GET /api/puntos/{codigo}/ultima-medicion en ms-monitoreo.
     * Vacío si el punto no tiene mediciones. Lanza 503 si ms-monitoreo no responde.
     */
    public Optional<UltimaMedicion> ultimaMedicion(String puntoCodigo) {
        try {
            return Optional.ofNullable(restClient.get()
                    .uri("/api/puntos/{codigo}/ultima-medicion", puntoCodigo)
                    .retrieve()
                    .body(UltimaMedicion.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new NegocioException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo consultar ms-monitoreo para verificar la última medición");
        }
    }
}

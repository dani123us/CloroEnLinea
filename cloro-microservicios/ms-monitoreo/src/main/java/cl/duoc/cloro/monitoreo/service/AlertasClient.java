package cl.duoc.cloro.monitoreo.service;

import cl.duoc.cloro.monitoreo.dto.EvaluacionRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Comunicación ENTRE microservicios: ms-monitoreo llama a ms-alertas por HTTP.
 * Si ms-alertas está apagado, la medición igual se guarda (solo se registra una advertencia en el log).
 */
@Component
public class AlertasClient {

    private static final Logger log = LoggerFactory.getLogger(AlertasClient.class);
    private final RestClient restClient;

    public AlertasClient(@Value("${servicios.alertas.url}") String urlAlertas) {
        this.restClient = RestClient.builder().baseUrl(urlAlertas).build();
    }

    /** POST /api/alertas/evaluar en ms-alertas. Devuelve true si se pudo avisar. */
    public boolean evaluar(EvaluacionRequest request) {
        try {
            restClient.post()
                    .uri("/api/alertas/evaluar")
                    .body(request)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RestClientException e) {
            log.warn("No se pudo contactar a ms-alertas: {}", e.getMessage());
            return false;
        }
    }
}

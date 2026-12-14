package cl.duoc.cloro.alertas.controller;

import cl.duoc.cloro.alertas.dto.Dtos.CierreRequest;
import cl.duoc.cloro.alertas.dto.Dtos.EvaluacionRequest;
import cl.duoc.cloro.alertas.model.Alerta;
import cl.duoc.cloro.alertas.service.AlertaService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de alertas.
 *  GET  /api/alertas?granjas=G1,G2
 *  GET  /api/alertas/{id}
 *  POST /api/alertas/evaluar       (lo llama ms-monitoreo)
 *  PUT  /api/alertas/{id}/cerrar   (lo llama la app)
 */
@RestController
@RequestMapping("/api/alertas")
public class AlertaController {

    private final AlertaService alertaService;

    public AlertaController(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    @GetMapping
    public List<Alerta> listar(@RequestParam(required = false) List<String> granjas) {
        return alertaService.listar(granjas);
    }

    @GetMapping("/{id}")
    public Alerta obtener(@PathVariable Long id) {
        return alertaService.obtener(id);
    }

    /** 201 con la alerta creada o escalada; 204 si la medición no requiere alerta. */
    @PostMapping("/evaluar")
    public ResponseEntity<Alerta> evaluar(@RequestBody EvaluacionRequest request) {
        return alertaService.evaluar(request)
                .map(a -> ResponseEntity.status(HttpStatus.CREATED).body(a))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/{id}/cerrar")
    public Alerta cerrar(@PathVariable Long id, @RequestBody CierreRequest request) {
        return alertaService.cerrar(id, request);
    }
}

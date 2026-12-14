package cl.duoc.cloro.alertas.controller;

import cl.duoc.cloro.alertas.model.AccionCorrectiva;
import cl.duoc.cloro.alertas.service.AccionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * CRUD de acciones correctivas.
 *  GET    /api/alertas/{alertaId}/acciones
 *  POST   /api/alertas/{alertaId}/acciones
 *  PUT    /api/acciones/{id}
 *  DELETE /api/acciones/{id}
 */
@RestController
public class AccionController {

    private final AccionService accionService;

    public AccionController(AccionService accionService) {
        this.accionService = accionService;
    }

    @GetMapping("/api/alertas/{alertaId}/acciones")
    public List<AccionCorrectiva> listar(@PathVariable Long alertaId) {
        return accionService.listar(alertaId);
    }

    @PostMapping("/api/alertas/{alertaId}/acciones")
    public ResponseEntity<AccionCorrectiva> crear(@PathVariable Long alertaId, @Valid @RequestBody AccionCorrectiva accion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(accionService.crear(alertaId, accion));
    }

    @PutMapping("/api/acciones/{id}")
    public AccionCorrectiva actualizar(@PathVariable Long id, @Valid @RequestBody AccionCorrectiva accion) {
        return accionService.actualizar(id, accion);
    }

    @DeleteMapping("/api/acciones/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        accionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}

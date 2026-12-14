package cl.duoc.cloro.monitoreo.controller;

import cl.duoc.cloro.monitoreo.model.Cliente; // NUEVO
import cl.duoc.cloro.monitoreo.model.Granja;
import cl.duoc.cloro.monitoreo.model.Medicion;
import cl.duoc.cloro.monitoreo.model.PuntoMedicion;
import cl.duoc.cloro.monitoreo.service.MedicionService;
import cl.duoc.cloro.monitoreo.service.PuntoService;
import jakarta.persistence.EntityManager;      // NUEVO
import jakarta.persistence.PersistenceContext; // NUEVO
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api")
public class PuntoController {

    private final PuntoService puntoService;
    private final MedicionService medicionService;

    // NUEVO: para consultar la tabla cliente sin crear un repositorio
    @PersistenceContext
    private EntityManager em;

    public PuntoController(PuntoService puntoService, MedicionService medicionService) {
        this.puntoService = puntoService;
        this.medicionService = medicionService;
    }

    // NUEVO: GET /api/clientes → lista todos los registros de la tabla cliente
    @GetMapping("/clientes")
    public List<Cliente> clientes() {
        return em.createQuery("SELECT c FROM Cliente c", Cliente.class).getResultList();
    }

    @GetMapping("/granjas")
    public List<Granja> granjas() {
        return puntoService.listarGranjas();
    }

    @GetMapping("/puntos")
    public List<PuntoMedicion> listar(@RequestParam(required = false) List<String> granjas) {
        return puntoService.listar(granjas);
    }

    @GetMapping("/puntos/{codigo}")
    public PuntoMedicion obtener(@PathVariable String codigo) {
        return puntoService.obtener(codigo);
    }

    @GetMapping("/puntos/{codigo}/ultima-medicion")
    public Medicion ultimaMedicion(@PathVariable String codigo) {
        return medicionService.ultimaDe(codigo);
    }

    /** @Valid activa las validaciones de la entidad: si fallan, responde 400 con el mensaje. */
    @PostMapping("/puntos")
    public ResponseEntity<PuntoMedicion> crear(@Valid @RequestBody PuntoMedicion punto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(puntoService.crear(punto));
    }

    @PutMapping("/puntos/{codigo}")
    public PuntoMedicion actualizar(@PathVariable String codigo, @Valid @RequestBody PuntoMedicion punto) {
        return puntoService.actualizar(codigo, punto);
    }

    @DeleteMapping("/puntos/{codigo}")
    public ResponseEntity<Void> eliminar(@PathVariable String codigo) {
        puntoService.eliminar(codigo);
        return ResponseEntity.noContent().build(); // 204: eliminado, sin contenido
    }
}
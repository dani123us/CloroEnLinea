package cl.duoc.cloro.monitoreo.controller;

import cl.duoc.cloro.monitoreo.model.Medicion;
import cl.duoc.cloro.monitoreo.service.MedicionService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de mediciones.
 *  GET  /api/mediciones?granjas=G1,G2&desde=1730000000000
 *  POST /api/mediciones                      (registro manual desde la app)
 *  POST /api/mediciones/lecturas?granjas=G1  (simula el sistema de monitoreo)
 */
@RestController
@RequestMapping("/api/mediciones")
public class MedicionController {

    private final MedicionService medicionService;

    public MedicionController(MedicionService medicionService) {
        this.medicionService = medicionService;
    }

    @GetMapping
    public List<Medicion> listar(@RequestParam(required = false) List<String> granjas,
                                 @RequestParam(defaultValue = "0") long desde) {
        return medicionService.listar(granjas, desde);
    }

    @PostMapping
    public ResponseEntity<Medicion> registrar(@Valid @RequestBody Medicion medicion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(medicionService.registrar(medicion));
    }

    @PostMapping("/lecturas")
    public List<Medicion> generarLecturas(@RequestParam(required = false) List<String> granjas) {
        return medicionService.generarLecturas(granjas);
    }
}

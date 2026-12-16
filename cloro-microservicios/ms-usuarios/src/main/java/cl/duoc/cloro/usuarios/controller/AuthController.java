package cl.duoc.cloro.usuarios.controller;

import cl.duoc.cloro.usuarios.dto.Dtos.LoginRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.PreguntaResponse;
import cl.duoc.cloro.usuarios.dto.Dtos.RecuperarRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.RegistroRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.UsuarioResponse;
import cl.duoc.cloro.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints públicos (no requieren sesión).
 *  POST /api/auth/login       → 200 usuario | 401 credenciales | 403 cuenta desactivada
 *  POST /api/auth/registro    → 201 usuario | 400 validación | 409 correo repetido
 *  GET  /api/auth/pregunta    → 200 pregunta de seguridad | 404 correo no existe
 *  POST /api/auth/recuperar   → 204 contraseña cambiada | 400 respuesta incorrecta
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioService service;

    public AuthController(UsuarioService service) {
        this.service = service;
    }

    @PostMapping("/login")
    public UsuarioResponse login(@Valid @RequestBody LoginRequest request) {
        return UsuarioResponse.de(service.login(request));
    }

    @PostMapping("/registro")
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponse.de(service.registrar(request)));
    }

    @GetMapping("/pregunta")
    public PreguntaResponse pregunta(@RequestParam String email) {
        return new PreguntaResponse(UsuarioService.normalizar(email), service.preguntaDe(email));
    }

    @PostMapping("/recuperar")
    public ResponseEntity<Void> recuperar(@Valid @RequestBody RecuperarRequest request) {
        service.recuperar(request);
        return ResponseEntity.noContent().build();
    }
}

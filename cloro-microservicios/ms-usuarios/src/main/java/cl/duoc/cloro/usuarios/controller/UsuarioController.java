package cl.duoc.cloro.usuarios.controller;

import cl.duoc.cloro.usuarios.dto.Dtos.CambioPerfilRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.CambioUsuarioRequest;
import cl.duoc.cloro.usuarios.dto.Dtos.UsuarioResponse;
import cl.duoc.cloro.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gestión de usuarios, solo para ADMINISTRADOR.
 * El encabezado X-Usuario-Id indica quién hace la petición; el servicio verifica su rol (403 si no es admin).
 *  GET /api/usuarios        → lista de usuarios
 *  PUT /api/usuarios/{id}   → cambia rol y estado activo/inactivo
 */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    public static final String ENCABEZADO_USUARIO = "X-Usuario-Id";

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping
    public List<UsuarioResponse> listar(@RequestHeader(ENCABEZADO_USUARIO) Long adminId) {
        return service.listar(adminId).stream().map(UsuarioResponse::de).toList();
    }

    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@RequestHeader(ENCABEZADO_USUARIO) Long adminId,
                                      @PathVariable Long id,
                                      @Valid @RequestBody CambioUsuarioRequest request) {
        return UsuarioResponse.de(service.actualizar(adminId, id, request));
    }

    /** Modificación de perfil: el encabezado debe ser el mismo usuario que se modifica. */
    @PutMapping("/{id}/perfil")
    public UsuarioResponse actualizarPerfil(@RequestHeader(ENCABEZADO_USUARIO) Long usuarioId,
                                            @PathVariable Long id,
                                            @Valid @RequestBody CambioPerfilRequest request) {
        return UsuarioResponse.de(service.actualizarPerfil(usuarioId, id, request));
    }
}

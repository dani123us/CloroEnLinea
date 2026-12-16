package cl.duoc.cloro.usuarios.service;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio con su código HTTP. ManejadorErrores la convierte en {"mensaje": "..."}.
 * Ej: 401 credenciales incorrectas, 403 sin permiso, 404 no existe, 409 correo repetido.
 */
public class NegocioException extends RuntimeException {

    private final HttpStatus estado;

    public NegocioException(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() {
        return estado;
    }
}

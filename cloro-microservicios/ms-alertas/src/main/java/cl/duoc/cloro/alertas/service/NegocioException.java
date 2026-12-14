package cl.duoc.cloro.alertas.service;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio con su código HTTP. ManejadorErrores la convierte en {"mensaje": "..."}.
 * Ej: 404 alerta no existe, 403 sin permiso, 409 no se cumple una regla de cierre.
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

    public static NegocioException noEncontrado(String mensaje) {
        return new NegocioException(HttpStatus.NOT_FOUND, mensaje);
    }

    public static NegocioException conflicto(String mensaje) {
        return new NegocioException(HttpStatus.CONFLICT, mensaje);
    }

    public static NegocioException sinPermiso(String mensaje) {
        return new NegocioException(HttpStatus.FORBIDDEN, mensaje);
    }
}

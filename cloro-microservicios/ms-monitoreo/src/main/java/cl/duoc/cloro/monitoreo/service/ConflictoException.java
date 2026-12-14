package cl.duoc.cloro.monitoreo.service;

/** Se transforma en una respuesta HTTP 409 (ver ManejadorErrores). Ej: código de punto repetido. */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}

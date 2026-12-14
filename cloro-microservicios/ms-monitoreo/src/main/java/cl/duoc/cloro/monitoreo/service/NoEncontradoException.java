package cl.duoc.cloro.monitoreo.service;

/** Se transforma en una respuesta HTTP 404 (ver ManejadorErrores). */
public class NoEncontradoException extends RuntimeException {
    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}

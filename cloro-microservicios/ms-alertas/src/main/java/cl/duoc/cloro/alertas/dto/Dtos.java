package cl.duoc.cloro.alertas.dto;

/**
 * Objetos que viajan por la red y no son tablas.
 * Un "record" de Java es una clase inmutable con constructor y getters automáticos.
 */
public final class Dtos {
    private Dtos() { }

    /** Lo envía ms-monitoreo cada vez que guarda una medición. */
    public record EvaluacionRequest(
            String puntoCodigo,
            String granjaId,
            Long medicionId,
            double valorPpm,
            long fechaHora
    ) { }

    /** Lo envía la app para cerrar una alerta. */
    public record CierreRequest(
            Long usuarioId,
            String usuarioNombre,
            String rol,
            String comentario
    ) { }

    /** Respuesta de ms-monitoreo a GET /api/puntos/{codigo}/ultima-medicion (solo los campos que se usan). */
    public record UltimaMedicion(
            Long id,
            double valorPpm,
            long fechaHora,
            String estado
    ) { }
}

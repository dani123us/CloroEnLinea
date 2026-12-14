package cl.duoc.cloro.monitoreo.dto;

/**
 * Datos que ms-monitoreo le envía a ms-alertas cada vez que guarda una medición,
 * para que ms-alertas decida si crea (o escala) una alerta.
 * Un "record" de Java es una clase inmutable con constructor y getters automáticos.
 */
public record EvaluacionRequest(
        String puntoCodigo,
        String granjaId,
        Long medicionId,
        double valorPpm,
        long fechaHora
) { }

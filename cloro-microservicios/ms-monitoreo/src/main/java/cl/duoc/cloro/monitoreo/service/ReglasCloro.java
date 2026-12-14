package cl.duoc.cloro.monitoreo.service;

import cl.duoc.cloro.monitoreo.model.Enums.EstadoCloro;

/**
 * Rangos de cloro libre (respuesta 1 del caso). Es la misma regla que usa la app,
 * así el estado se calcula igual en el servidor y en el teléfono.
 *  Normal:      3,00 a 5,00 ppm
 *  Advertencia: 2,00 a menos de 3,00  o  más de 5,00 hasta 6,00
 *  Crítico:     menos de 2,00  o  más de 6,00
 */
public final class ReglasCloro {

    private ReglasCloro() { }

    public static EstadoCloro evaluar(double ppm) {
        if (ppm < 2.0 || ppm > 6.0) return EstadoCloro.CRITICO;
        if (ppm < 3.0 || ppm > 5.0) return EstadoCloro.ADVERTENCIA;
        return EstadoCloro.NORMAL;
    }
}

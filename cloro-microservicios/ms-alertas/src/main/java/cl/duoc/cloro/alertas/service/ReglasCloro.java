package cl.duoc.cloro.alertas.service;

import cl.duoc.cloro.alertas.model.Enums.EstadoCloro;
import cl.duoc.cloro.alertas.model.Enums.TipoDesviacion;

/** Rangos de cloro libre (respuesta 1 del caso). Misma regla que la app y ms-monitoreo. */
public final class ReglasCloro {

    private ReglasCloro() { }

    public static EstadoCloro evaluar(double ppm) {
        if (ppm < 2.0 || ppm > 6.0) return EstadoCloro.CRITICO;
        if (ppm < 3.0 || ppm > 5.0) return EstadoCloro.ADVERTENCIA;
        return EstadoCloro.NORMAL;
    }

    /** null si el valor está en rango normal (no hay desviación). */
    public static TipoDesviacion tipoDesviacion(double ppm) {
        if (ppm < 3.0) return TipoDesviacion.BAJO;
        if (ppm > 5.0) return TipoDesviacion.ALTO;
        return null;
    }
}

package cl.duoc.cloro.alertas.model;

/** Tipos fijos del negocio. JPA los guarda como texto (@Enumerated(EnumType.STRING)). */
public final class Enums {
    private Enums() { }

    public enum EstadoCloro { NORMAL, ADVERTENCIA, CRITICO }

    /** BAJO = falta cloro, ALTO = exceso de cloro (respuesta 5 del caso). */
    public enum TipoDesviacion { BAJO, ALTO }

    public enum EstadoAlerta { ABIERTA, CERRADA }
}

package cl.duoc.cloro.monitoreo.model;

/** Tipos fijos del negocio. JPA los guarda como texto (@Enumerated(EnumType.STRING)). */
public final class Enums {
    private Enums() { }

    public enum EstadoCloro { NORMAL, ADVERTENCIA, CRITICO }

    public enum TipoPunto { TANQUE, LINEA, BEBEDERO }

    public enum OrigenMedicion { API, MANUAL }
}

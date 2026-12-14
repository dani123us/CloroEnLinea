package cl.duoc.cloro.monitoreo.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Tabla "puntos_medicion". Es el recurso con CRUD completo desde la app
 * (crear, listar, editar y eliminar puntos).
 * Las anotaciones de validación hacen que Spring rechace datos inválidos con un 400.
 */
@Entity
@Table(name = "puntos_medicion")
public class PuntoMedicion {

    @Id
    @NotBlank(message = "El código es obligatorio")
    @Pattern(regexp = "^G\\d+-[A-Z]{2}-\\d{2}$", message = "Formato de código inválido (ej: G1-BB-04)")
    private String codigo;

    @NotBlank(message = "La granja es obligatoria")
    private String granjaId;

    @NotBlank(message = "El galpón es obligatorio")
    private String galpon;

    @NotNull(message = "El tipo de punto es obligatorio")
    @Enumerated(EnumType.STRING)
    private Enums.TipoPunto tipo;

    @NotBlank(message = "La ubicación es obligatoria")
    private String ubicacion;

    @DecimalMin(value = "-90.0", message = "Latitud inválida")
    @DecimalMax(value = "90.0", message = "Latitud inválida")
    private double latitud;

    @DecimalMin(value = "-180.0", message = "Longitud inválida")
    @DecimalMax(value = "180.0", message = "Longitud inválida")
    private double longitud;

    public PuntoMedicion() { }

    public PuntoMedicion(String codigo, String granjaId, String galpon, Enums.TipoPunto tipo,
                         String ubicacion, double latitud, double longitud) {
        this.codigo = codigo;
        this.granjaId = granjaId;
        this.galpon = galpon;
        this.tipo = tipo;
        this.ubicacion = ubicacion;
        this.latitud = latitud;
        this.longitud = longitud;
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getGranjaId() { return granjaId; }
    public void setGranjaId(String granjaId) { this.granjaId = granjaId; }
    public String getGalpon() { return galpon; }
    public void setGalpon(String galpon) { this.galpon = galpon; }
    public Enums.TipoPunto getTipo() { return tipo; }
    public void setTipo(Enums.TipoPunto tipo) { this.tipo = tipo; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
    public double getLatitud() { return latitud; }
    public void setLatitud(double latitud) { this.latitud = latitud; }
    public double getLongitud() { return longitud; }
    public void setLongitud(double longitud) { this.longitud = longitud; }
}

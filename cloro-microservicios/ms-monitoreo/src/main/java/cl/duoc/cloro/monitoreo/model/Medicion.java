package cl.duoc.cloro.monitoreo.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Tabla "mediciones". Por trazabilidad (respuesta 17 del caso) las mediciones
 * no se editan ni se eliminan: solo se crean y se consultan.
 */
@Entity
@Table(name = "mediciones", indexes = {
        @Index(columnList = "puntoCodigo"),
        @Index(columnList = "fechaHora")
})
public class Medicion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El punto es obligatorio")
    private String puntoCodigo;

    @DecimalMin(value = "0.0", message = "El nivel de cloro no puede ser negativo")
    @DecimalMax(value = "10.0", message = "Fuera del rango del instrumento (0 a 10 ppm)")
    private double valorPpm;

    private long fechaHora;

    @Enumerated(EnumType.STRING)
    private Enums.EstadoCloro estado;

    @Enumerated(EnumType.STRING)
    private Enums.OrigenMedicion origen;

    private Long usuarioId;

    @Size(max = 200, message = "La observación admite máximo 200 caracteres")
    private String observacion;

    private Double latitud;
    private Double longitud;

    public Medicion() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPuntoCodigo() { return puntoCodigo; }
    public void setPuntoCodigo(String puntoCodigo) { this.puntoCodigo = puntoCodigo; }
    public double getValorPpm() { return valorPpm; }
    public void setValorPpm(double valorPpm) { this.valorPpm = valorPpm; }
    public long getFechaHora() { return fechaHora; }
    public void setFechaHora(long fechaHora) { this.fechaHora = fechaHora; }
    public Enums.EstadoCloro getEstado() { return estado; }
    public void setEstado(Enums.EstadoCloro estado) { this.estado = estado; }
    public Enums.OrigenMedicion getOrigen() { return origen; }
    public void setOrigen(Enums.OrigenMedicion origen) { this.origen = origen; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }
    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }
}

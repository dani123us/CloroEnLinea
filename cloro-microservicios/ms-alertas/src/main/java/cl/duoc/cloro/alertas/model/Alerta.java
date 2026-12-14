package cl.duoc.cloro.alertas.model;

import cl.duoc.cloro.alertas.model.Enums.EstadoAlerta;
import cl.duoc.cloro.alertas.model.Enums.EstadoCloro;
import cl.duoc.cloro.alertas.model.Enums.TipoDesviacion;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** Tabla "alertas": una desviación de cloro detectada en un punto (respuesta 19 del caso). */
@Entity
@Table(name = "alertas", indexes = {
        @Index(columnList = "puntoCodigo"),
        @Index(columnList = "estado")
})
public class Alerta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String puntoCodigo;
    private String granjaId;
    private Long medicionId;

    @Enumerated(EnumType.STRING)
    private TipoDesviacion tipo;

    @Enumerated(EnumType.STRING)
    private EstadoCloro gravedad;   // ADVERTENCIA o CRITICO

    private double valorPpm;

    @Enumerated(EnumType.STRING)
    private EstadoAlerta estado = EstadoAlerta.ABIERTA;

    private long fechaCreacion;
    private Long fechaCierre;
    private Long cerradaPorId;
    private String cerradaPorNombre;
    private String comentarioCierre;

    public Alerta() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPuntoCodigo() { return puntoCodigo; }
    public void setPuntoCodigo(String puntoCodigo) { this.puntoCodigo = puntoCodigo; }
    public String getGranjaId() { return granjaId; }
    public void setGranjaId(String granjaId) { this.granjaId = granjaId; }
    public Long getMedicionId() { return medicionId; }
    public void setMedicionId(Long medicionId) { this.medicionId = medicionId; }
    public TipoDesviacion getTipo() { return tipo; }
    public void setTipo(TipoDesviacion tipo) { this.tipo = tipo; }
    public EstadoCloro getGravedad() { return gravedad; }
    public void setGravedad(EstadoCloro gravedad) { this.gravedad = gravedad; }
    public double getValorPpm() { return valorPpm; }
    public void setValorPpm(double valorPpm) { this.valorPpm = valorPpm; }
    public EstadoAlerta getEstado() { return estado; }
    public void setEstado(EstadoAlerta estado) { this.estado = estado; }
    public long getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(long fechaCreacion) { this.fechaCreacion = fechaCreacion; }
    public Long getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(Long fechaCierre) { this.fechaCierre = fechaCierre; }
    public Long getCerradaPorId() { return cerradaPorId; }
    public void setCerradaPorId(Long cerradaPorId) { this.cerradaPorId = cerradaPorId; }
    public String getCerradaPorNombre() { return cerradaPorNombre; }
    public void setCerradaPorNombre(String cerradaPorNombre) { this.cerradaPorNombre = cerradaPorNombre; }
    public String getComentarioCierre() { return comentarioCierre; }
    public void setComentarioCierre(String comentarioCierre) { this.comentarioCierre = comentarioCierre; }
}

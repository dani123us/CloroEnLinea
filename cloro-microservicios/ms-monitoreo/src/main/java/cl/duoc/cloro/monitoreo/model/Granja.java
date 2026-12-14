package cl.duoc.cloro.monitoreo.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabla "granjas". */
@Entity
@Table(name = "granjas")
public class Granja {

    @Id
    private String id;      // ej: "G1"
    private String nombre;
    private String comuna;

    public Granja() { }

    public Granja(String id, String nombre, String comuna) {
        this.id = id;
        this.nombre = nombre;
        this.comuna = comuna;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getComuna() { return comuna; }
    public void setComuna(String comuna) { this.comuna = comuna; }
}

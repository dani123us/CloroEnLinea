package cl.duoc.cloro.monitoreo.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cliente")
public class Cliente {

    @Id
    private String rut;
    private String nombre;
    private String direccion;

    public Cliente() { }

    public Cliente(String rut, String nombre, String direccion) {
        this.rut = rut;
        this.nombre = nombre;
        this.direccion = direccion;
    }

    public String getRut() { return rut; }
    public String getNombre() { return nombre; }
    public String getDireccion() { return direccion; }
}
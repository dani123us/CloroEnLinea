package cl.duoc.cloro.usuarios.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

/**
 * Tabla "usuarios". La contraseña y la respuesta de seguridad se guardan como hash SHA-256,
 * nunca en texto plano. Las granjas asignadas van en la tabla "usuario_granjas".
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    private Long id;                 // lo asigna el servicio (máximo + 1) para mantener los ids de la app

    private String nombre;

    @Column(unique = true, nullable = false)
    private String email;

    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private Rol rol;

    private boolean activo = true;

    private String preguntaSeguridad;

    private String respuestaHash;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "usuario_granjas", joinColumns = @JoinColumn(name = "usuario_id"))
    @Column(name = "granja_id")
    private List<String> granjaIds = new ArrayList<>();

    public Usuario() { }

    public Usuario(Long id, String nombre, String email, String passwordHash, Rol rol,
                   String preguntaSeguridad, String respuestaHash, List<String> granjaIds) {
        this.id = id;
        this.nombre = nombre;
        this.email = email;
        this.passwordHash = passwordHash;
        this.rol = rol;
        this.preguntaSeguridad = preguntaSeguridad;
        this.respuestaHash = respuestaHash;
        this.granjaIds = new ArrayList<>(granjaIds);
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Rol getRol() { return rol; }
    public void setRol(Rol rol) { this.rol = rol; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public String getPreguntaSeguridad() { return preguntaSeguridad; }
    public String getRespuestaHash() { return respuestaHash; }
    public List<String> getGranjaIds() { return granjaIds; }
    public void setGranjaIds(List<String> granjaIds) { this.granjaIds = new ArrayList<>(granjaIds); }
}

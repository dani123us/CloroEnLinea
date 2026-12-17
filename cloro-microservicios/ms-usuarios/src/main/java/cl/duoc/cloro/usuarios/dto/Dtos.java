package cl.duoc.cloro.usuarios.dto;

import cl.duoc.cloro.usuarios.model.Rol;
import cl.duoc.cloro.usuarios.model.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Objetos que viajan en el JSON de las peticiones y respuestas.
 * Las respuestas NUNCA incluyen hashes de contraseña ni de la respuesta de seguridad.
 */
public final class Dtos {

    private Dtos() { }

    public record LoginRequest(
            @NotBlank(message = "El correo es obligatorio") @Email(message = "Correo inválido") String email,
            @NotBlank(message = "La contraseña es obligatoria") String password) { }

    public record RegistroRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(min = 3, max = 60, message = "El nombre debe tener entre 3 y 60 caracteres") String nombre,
            @NotBlank(message = "El correo es obligatorio") @Email(message = "Correo inválido") String email,
            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String password,
            @NotBlank(message = "La granja es obligatoria")
            @Pattern(regexp = "^G\\d+$", message = "Granja inválida") String granjaId,
            @NotBlank(message = "La pregunta de seguridad es obligatoria") String pregunta,
            @NotBlank(message = "La respuesta de seguridad es obligatoria")
            @Size(min = 2, message = "La respuesta debe tener al menos 2 caracteres") String respuesta) { }

    public record RecuperarRequest(
            @NotBlank(message = "El correo es obligatorio") @Email(message = "Correo inválido") String email,
            @NotBlank(message = "La respuesta de seguridad es obligatoria") String respuesta,
            @NotBlank(message = "La nueva contraseña es obligatoria")
            @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String nuevaPassword) { }

    public record CambioUsuarioRequest(
            @NotNull(message = "El rol es obligatorio") Rol rol,
            @NotNull(message = "Indica si la cuenta está activa") Boolean activo) { }

    /** Modificación de perfil: el usuario cambia su nombre y, si quiere, su contraseña. */
    public record CambioPerfilRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(min = 3, max = 60, message = "El nombre debe tener entre 3 y 60 caracteres") String nombre,
            String passwordActual,
            @Size(min = 6, message = "La contraseña nueva debe tener al menos 6 caracteres") String passwordNueva) { }

    public record PreguntaResponse(String email, String pregunta) { }

    public record UsuarioResponse(Long id, String nombre, String email, Rol rol, boolean activo, List<String> granjaIds) {
        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail(), u.getRol(), u.isActivo(), List.copyOf(u.getGranjaIds()));
        }
    }
}

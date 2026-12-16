package cl.duoc.cloro.usuarios.repository;

import cl.duoc.cloro.usuarios.model.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Usuario> findAllByOrderByIdAsc();

    /** Id más alto registrado (0 si no hay usuarios). El nuevo usuario recibe este valor + 1. */
    @Query("SELECT COALESCE(MAX(u.id), 0) FROM Usuario u")
    long maxId();
}

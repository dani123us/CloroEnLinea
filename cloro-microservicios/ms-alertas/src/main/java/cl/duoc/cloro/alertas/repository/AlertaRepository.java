package cl.duoc.cloro.alertas.repository;

import cl.duoc.cloro.alertas.model.Alerta;
import cl.duoc.cloro.alertas.model.Enums.EstadoAlerta;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data JPA genera el SQL a partir del nombre de cada método. */
public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    List<Alerta> findAllByOrderByFechaCreacionDesc();

    List<Alerta> findByGranjaIdInOrderByFechaCreacionDesc(Collection<String> granjaIds);

    /** Alerta abierta de un punto: si existe, no se crea otra (se evita duplicar). */
    Optional<Alerta> findFirstByPuntoCodigoAndEstado(String puntoCodigo, EstadoAlerta estado);
}

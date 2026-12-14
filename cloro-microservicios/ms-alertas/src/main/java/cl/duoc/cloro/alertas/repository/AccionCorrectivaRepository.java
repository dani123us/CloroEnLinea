package cl.duoc.cloro.alertas.repository;

import cl.duoc.cloro.alertas.model.AccionCorrectiva;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccionCorrectivaRepository extends JpaRepository<AccionCorrectiva, Long> {

    List<AccionCorrectiva> findByAlertaIdOrderByFechaHoraDesc(Long alertaId);

    long countByAlertaId(Long alertaId);
}

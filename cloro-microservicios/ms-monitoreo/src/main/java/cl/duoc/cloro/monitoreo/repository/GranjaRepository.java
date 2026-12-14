package cl.duoc.cloro.monitoreo.repository;

import cl.duoc.cloro.monitoreo.model.Granja;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data JPA genera el SQL (findAll, save, deleteById...) automáticamente. */
public interface GranjaRepository extends JpaRepository<Granja, String> {
}

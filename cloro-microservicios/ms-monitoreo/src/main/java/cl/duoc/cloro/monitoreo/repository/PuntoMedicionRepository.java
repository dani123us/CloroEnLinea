package cl.duoc.cloro.monitoreo.repository;

import cl.duoc.cloro.monitoreo.model.PuntoMedicion;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PuntoMedicionRepository extends JpaRepository<PuntoMedicion, String> {

    /** SELECT * FROM puntos_medicion ORDER BY codigo */
    List<PuntoMedicion> findAllByOrderByCodigoAsc();

    /** SELECT * FROM puntos_medicion WHERE granja_id IN (...) ORDER BY codigo */
    List<PuntoMedicion> findByGranjaIdInOrderByCodigoAsc(Collection<String> granjaIds);
}

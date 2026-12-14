package cl.duoc.cloro.monitoreo.repository;

import cl.duoc.cloro.monitoreo.model.Medicion;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface MedicionRepository extends JpaRepository<Medicion, Long> {

    /** Mediciones de varios puntos desde una fecha (para que la app descargue el historial). */
    List<Medicion> findByPuntoCodigoInAndFechaHoraGreaterThanEqualOrderByFechaHoraAsc(Collection<String> puntos, long desde);

    /** Todas las mediciones desde una fecha (cuando no se filtra por granja). */
    List<Medicion> findByFechaHoraGreaterThanEqualOrderByFechaHoraAsc(long desde);

    /** Última medición de un punto (la usa ms-alertas para validar el cierre de una alerta). */
    Optional<Medicion> findFirstByPuntoCodigoOrderByFechaHoraDesc(String puntoCodigo);

    /** Al eliminar un punto se eliminan sus mediciones. */
    @Transactional
    void deleteByPuntoCodigo(String puntoCodigo);
}

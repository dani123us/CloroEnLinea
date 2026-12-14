package cl.duoc.cloro.alertas.service;

import cl.duoc.cloro.alertas.model.AccionCorrectiva;
import cl.duoc.cloro.alertas.model.Alerta;
import cl.duoc.cloro.alertas.model.Enums.EstadoAlerta;
import cl.duoc.cloro.alertas.repository.AccionCorrectivaRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** CRUD de acciones correctivas. Solo se pueden crear, editar o eliminar en alertas ABIERTAS. */
@Service
public class AccionService {

    private final AccionCorrectivaRepository accionRepository;
    private final AlertaService alertaService;

    public AccionService(AccionCorrectivaRepository accionRepository, AlertaService alertaService) {
        this.accionRepository = accionRepository;
        this.alertaService = alertaService;
    }

    public List<AccionCorrectiva> listar(Long alertaId) {
        alertaService.obtener(alertaId); // 404 si la alerta no existe
        return accionRepository.findByAlertaIdOrderByFechaHoraDesc(alertaId);
    }

    public AccionCorrectiva crear(Long alertaId, AccionCorrectiva accion) {
        verificarAbierta(alertaService.obtener(alertaId));
        accion.setId(null);
        accion.setAlertaId(alertaId);
        accion.setDescripcion(accion.getDescripcion().trim());
        if (accion.getFechaHora() <= 0) accion.setFechaHora(System.currentTimeMillis());
        return accionRepository.save(accion);
    }

    /** Se actualizan tipo, descripción y foto. El autor y la fecha original se mantienen. */
    public AccionCorrectiva actualizar(Long id, AccionCorrectiva datos) {
        AccionCorrectiva actual = obtener(id);
        verificarAbierta(alertaService.obtener(actual.getAlertaId()));
        actual.setTipoAccion(datos.getTipoAccion());
        actual.setDescripcion(datos.getDescripcion().trim());
        actual.setFotoPath(datos.getFotoPath());
        return accionRepository.save(actual);
    }

    public void eliminar(Long id) {
        AccionCorrectiva actual = obtener(id);
        verificarAbierta(alertaService.obtener(actual.getAlertaId()));
        accionRepository.delete(actual);
    }

    private AccionCorrectiva obtener(Long id) {
        return accionRepository.findById(id)
                .orElseThrow(() -> NegocioException.noEncontrado("No existe la acción " + id));
    }

    private void verificarAbierta(Alerta alerta) {
        if (alerta.getEstado() == EstadoAlerta.CERRADA) {
            throw NegocioException.conflicto("La alerta está cerrada: sus acciones ya no se pueden modificar");
        }
    }
}

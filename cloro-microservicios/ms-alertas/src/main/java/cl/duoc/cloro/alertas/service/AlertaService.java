package cl.duoc.cloro.alertas.service;

import cl.duoc.cloro.alertas.dto.Dtos.CierreRequest;
import cl.duoc.cloro.alertas.dto.Dtos.EvaluacionRequest;
import cl.duoc.cloro.alertas.dto.Dtos.UltimaMedicion;
import cl.duoc.cloro.alertas.model.Alerta;
import cl.duoc.cloro.alertas.model.Enums.EstadoAlerta;
import cl.duoc.cloro.alertas.model.Enums.EstadoCloro;
import cl.duoc.cloro.alertas.model.Enums.TipoDesviacion;
import cl.duoc.cloro.alertas.repository.AccionCorrectivaRepository;
import cl.duoc.cloro.alertas.repository.AlertaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Reglas de negocio de las alertas (sección 4 del caso). */
@Service
public class AlertaService {

    private final AlertaRepository alertaRepository;
    private final AccionCorrectivaRepository accionRepository;
    private final MonitoreoClient monitoreoClient;

    public AlertaService(AlertaRepository alertaRepository, AccionCorrectivaRepository accionRepository,
                         MonitoreoClient monitoreoClient) {
        this.alertaRepository = alertaRepository;
        this.accionRepository = accionRepository;
        this.monitoreoClient = monitoreoClient;
    }

    public List<Alerta> listar(List<String> granjas) {
        if (granjas == null || granjas.isEmpty()) return alertaRepository.findAllByOrderByFechaCreacionDesc();
        return alertaRepository.findByGranjaIdInOrderByFechaCreacionDesc(granjas);
    }

    public Alerta obtener(Long id) {
        return alertaRepository.findById(id)
                .orElseThrow(() -> NegocioException.noEncontrado("No existe la alerta " + id));
    }

    /**
     * Detección automática (respuesta 19). Se llama por cada medición nueva:
     *  - Valor normal → no hace nada (devuelve vacío).
     *  - Fuera de rango y el punto NO tiene alerta abierta → crea una alerta.
     *  - Ya tenía alerta abierta pero ahora empeoró a CRÍTICO → la escala (no duplica).
     */
    public Optional<Alerta> evaluar(EvaluacionRequest req) {
        TipoDesviacion tipo = ReglasCloro.tipoDesviacion(req.valorPpm());
        if (tipo == null) return Optional.empty();
        EstadoCloro gravedad = ReglasCloro.evaluar(req.valorPpm());

        Optional<Alerta> abierta = alertaRepository.findFirstByPuntoCodigoAndEstado(req.puntoCodigo(), EstadoAlerta.ABIERTA);
        if (abierta.isEmpty()) {
            Alerta nueva = new Alerta();
            nueva.setPuntoCodigo(req.puntoCodigo());
            nueva.setGranjaId(req.granjaId());
            nueva.setMedicionId(req.medicionId());
            nueva.setTipo(tipo);
            nueva.setGravedad(gravedad);
            nueva.setValorPpm(req.valorPpm());
            nueva.setFechaCreacion(req.fechaHora() > 0 ? req.fechaHora() : System.currentTimeMillis());
            return Optional.of(alertaRepository.save(nueva));
        }
        Alerta alerta = abierta.get();
        if (gravedad == EstadoCloro.CRITICO && alerta.getGravedad() != EstadoCloro.CRITICO) {
            alerta.setGravedad(EstadoCloro.CRITICO);
            alerta.setTipo(tipo);
            alerta.setValorPpm(req.valorPpm());
            alerta.setMedicionId(req.medicionId());
            return Optional.of(alertaRepository.save(alerta));
        }
        return Optional.empty();
    }

    /**
     * Regla de cierre (respuesta 22): solo un SUPERVISOR puede cerrar, y solo si
     *  1) hay al menos una acción correctiva registrada, y
     *  2) la última medición del punto (consultada a ms-monitoreo) volvió al rango normal
     *     y es posterior a la alerta.
     */
    public Alerta cerrar(Long id, CierreRequest req) {
        if (!"SUPERVISOR".equals(req.rol())) {
            throw NegocioException.sinPermiso("Solo un supervisor puede cerrar alertas");
        }
        if (req.comentario() == null || req.comentario().trim().length() < 5) {
            throw NegocioException.conflicto("El comentario de cierre debe tener al menos 5 caracteres");
        }
        Alerta alerta = obtener(id);
        if (alerta.getEstado() == EstadoAlerta.CERRADA) {
            throw NegocioException.conflicto("La alerta ya está cerrada");
        }
        if (accionRepository.countByAlertaId(id) == 0) {
            throw NegocioException.conflicto("Primero registra al menos una acción correctiva");
        }
        UltimaMedicion ultima = monitoreoClient.ultimaMedicion(alerta.getPuntoCodigo())
                .orElseThrow(() -> NegocioException.conflicto("El punto no tiene mediciones"));
        if (ReglasCloro.evaluar(ultima.valorPpm()) != EstadoCloro.NORMAL || ultima.fechaHora() < alerta.getFechaCreacion()) {
            throw NegocioException.conflicto(
                    "La última medición del punto no está en rango normal. Registra una medición de verificación.");
        }
        alerta.setEstado(EstadoAlerta.CERRADA);
        alerta.setFechaCierre(System.currentTimeMillis());
        alerta.setCerradaPorId(req.usuarioId());
        alerta.setCerradaPorNombre(req.usuarioNombre());
        alerta.setComentarioCierre(req.comentario().trim());
        return alertaRepository.save(alerta);
    }
}

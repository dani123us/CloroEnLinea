package cl.duoc.cloro.monitoreo.service;

import cl.duoc.cloro.monitoreo.dto.EvaluacionRequest;
import cl.duoc.cloro.monitoreo.model.Enums.OrigenMedicion;
import cl.duoc.cloro.monitoreo.model.Medicion;
import cl.duoc.cloro.monitoreo.model.PuntoMedicion;
import cl.duoc.cloro.monitoreo.repository.MedicionRepository;
import java.util.List;
import org.springframework.stereotype.Service;

/** Lógica de negocio de las mediciones de cloro. */
@Service
public class MedicionService {

    private final MedicionRepository medicionRepository;
    private final PuntoService puntoService;
    private final AlertasClient alertasClient;
    private final SimuladorLecturas simulador;

    public MedicionService(MedicionRepository medicionRepository, PuntoService puntoService,
                           AlertasClient alertasClient, SimuladorLecturas simulador) {
        this.medicionRepository = medicionRepository;
        this.puntoService = puntoService;
        this.alertasClient = alertasClient;
        this.simulador = simulador;
    }

    /** Historial desde una fecha, opcionalmente solo de ciertas granjas. */
    public List<Medicion> listar(List<String> granjas, long desde) {
        if (granjas == null || granjas.isEmpty()) {
            return medicionRepository.findByFechaHoraGreaterThanEqualOrderByFechaHoraAsc(desde);
        }
        List<String> puntos = puntoService.listar(granjas).stream().map(PuntoMedicion::getCodigo).toList();
        if (puntos.isEmpty()) return List.of();
        return medicionRepository.findByPuntoCodigoInAndFechaHoraGreaterThanEqualOrderByFechaHoraAsc(puntos, desde);
    }

    public Medicion ultimaDe(String puntoCodigo) {
        puntoService.obtener(puntoCodigo); // 404 si el punto no existe
        return medicionRepository.findFirstByPuntoCodigoOrderByFechaHoraDesc(puntoCodigo)
                .orElseThrow(() -> new NoEncontradoException("El punto " + puntoCodigo + " no tiene mediciones"));
    }

    /**
     * Registra una medición (normalmente manual, desde la app):
     * 1) verifica que el punto exista, 2) calcula el estado con ReglasCloro,
     * 3) la guarda y 4) le avisa a ms-alertas para que evalúe si corresponde una alerta.
     */
    public Medicion registrar(Medicion medicion) {
        PuntoMedicion punto = puntoService.obtener(medicion.getPuntoCodigo());
        medicion.setId(null); // el id siempre lo genera la base de datos
        if (medicion.getFechaHora() <= 0) medicion.setFechaHora(System.currentTimeMillis());
        if (medicion.getOrigen() == null) medicion.setOrigen(OrigenMedicion.MANUAL);
        medicion.setEstado(ReglasCloro.evaluar(medicion.getValorPpm()));
        Medicion guardada = medicionRepository.save(medicion);
        alertasClient.evaluar(new EvaluacionRequest(
                punto.getCodigo(), punto.getGranjaId(), guardada.getId(), guardada.getValorPpm(), guardada.getFechaHora()));
        return guardada;
    }

    /** Simula una lectura nueva del sistema de monitoreo para cada punto de las granjas indicadas. */
    public List<Medicion> generarLecturas(List<String> granjas) {
        long ahora = System.currentTimeMillis();
        return puntoService.listar(granjas).stream().map(punto -> {
            Medicion m = new Medicion();
            m.setPuntoCodigo(punto.getCodigo());
            m.setValorPpm(simulador.generarValor());
            m.setFechaHora(ahora);
            m.setOrigen(OrigenMedicion.API);
            return registrar(m);
        }).toList();
    }
}

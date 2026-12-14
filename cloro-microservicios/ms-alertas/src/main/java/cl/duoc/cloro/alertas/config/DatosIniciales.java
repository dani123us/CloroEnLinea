package cl.duoc.cloro.alertas.config;

import cl.duoc.cloro.alertas.model.AccionCorrectiva;
import cl.duoc.cloro.alertas.model.Alerta;
import cl.duoc.cloro.alertas.model.Enums.EstadoAlerta;
import cl.duoc.cloro.alertas.repository.AccionCorrectivaRepository;
import cl.duoc.cloro.alertas.repository.AlertaRepository;
import cl.duoc.cloro.alertas.service.ReglasCloro;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Datos de demostración (coinciden con las lecturas iniciales de ms-monitoreo):
 * 3 alertas ABIERTAS y 1 CERRADA con su acción correctiva.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);
    private static final long MINUTO = 60_000L;
    private static final long DIA = 24 * 60 * MINUTO;

    private final AlertaRepository alertaRepository;
    private final AccionCorrectivaRepository accionRepository;

    public DatosIniciales(AlertaRepository alertaRepository, AccionCorrectivaRepository accionRepository) {
        this.alertaRepository = alertaRepository;
        this.accionRepository = accionRepository;
    }

    @Override
    public void run(String... args) {
        if (alertaRepository.count() > 0) return;
        long ahora = System.currentTimeMillis();

        alertaRepository.save(alerta("G1-BB-02", "G1", 1.65, ahora - 47 * MINUTO));
        alertaRepository.save(alerta("G2-LD-01", "G2", 5.45, ahora - 130 * MINUTO));
        alertaRepository.save(alerta("G3-BB-03", "G3", 6.80, ahora - 25 * MINUTO));

        // Alerta ya resuelta hace 2 días
        Alerta cerrada = alerta("G1-TQ-01", "G1", 2.60, ahora - 2 * DIA);
        cerrada.setEstado(EstadoAlerta.CERRADA);
        cerrada.setFechaCierre(ahora - 2 * DIA + 95 * MINUTO);
        cerrada.setCerradaPorId(10L);
        cerrada.setCerradaPorNombre("Rodrigo Silva");
        cerrada.setComentarioCierre("Medición de verificación en rango normal (3,85 ppm).");
        cerrada = alertaRepository.save(cerrada);

        AccionCorrectiva accion = new AccionCorrectiva();
        accion.setAlertaId(cerrada.getId());
        accion.setTipoAccion("Reposición de cloro en estanque");
        accion.setDescripcion("Se repuso hipoclorito en el estanque y se recalibró la bomba dosificadora.");
        accion.setUsuarioId(1L);
        accion.setUsuarioNombre("Camila Rojas");
        accion.setFechaHora(ahora - 2 * DIA + 35 * MINUTO);
        accionRepository.save(accion);

        log.info("Datos iniciales cargados: 4 alertas (3 abiertas) y 1 acción correctiva");
    }

    private static Alerta alerta(String punto, String granja, double valor, long fecha) {
        Alerta a = new Alerta();
        a.setPuntoCodigo(punto);
        a.setGranjaId(granja);
        a.setTipo(ReglasCloro.tipoDesviacion(valor));
        a.setGravedad(ReglasCloro.evaluar(valor));
        a.setValorPpm(valor);
        a.setFechaCreacion(fecha);
        return a;
    }
}

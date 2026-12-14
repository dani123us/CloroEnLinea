package cl.duoc.cloro.monitoreo.config;

import cl.duoc.cloro.monitoreo.model.Cliente; // NUEVO
import cl.duoc.cloro.monitoreo.model.Enums.OrigenMedicion;
import cl.duoc.cloro.monitoreo.model.Enums.TipoPunto;
import cl.duoc.cloro.monitoreo.model.Granja;
import cl.duoc.cloro.monitoreo.model.Medicion;
import cl.duoc.cloro.monitoreo.model.PuntoMedicion;
import cl.duoc.cloro.monitoreo.repository.GranjaRepository;
import cl.duoc.cloro.monitoreo.repository.MedicionRepository;
import cl.duoc.cloro.monitoreo.repository.PuntoMedicionRepository;
import cl.duoc.cloro.monitoreo.service.ReglasCloro;
import jakarta.persistence.EntityManager;      // NUEVO
import jakarta.persistence.PersistenceContext; // NUEVO
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional; // NUEVO


@Component
public class DatosIniciales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);
    private static final long MINUTO = 60_000L;
    private static final long HORA = 60 * MINUTO;
    private static final long DIA = 24 * HORA;

    /** Punto → valor fuera de rango y hace cuántos minutos se midió (mismos que las alertas demo). */
    private static final Map<String, double[]> LECTURAS_DEMO = Map.of(
            "G1-BB-02", new double[]{1.65, 47},
            "G2-LD-01", new double[]{5.45, 130},
            "G3-BB-03", new double[]{6.80, 25}
    );

    private final GranjaRepository granjaRepository;
    private final PuntoMedicionRepository puntoRepository;
    private final MedicionRepository medicionRepository;

    // NUEVO: herramienta de JPA para guardar y consultar sin crear un repositorio
    @PersistenceContext
    private EntityManager em;

    public DatosIniciales(GranjaRepository granjaRepository, PuntoMedicionRepository puntoRepository,
                          MedicionRepository medicionRepository) {
        this.granjaRepository = granjaRepository;
        this.puntoRepository = puntoRepository;
        this.medicionRepository = medicionRepository;
    }

    @Override
    @Transactional // NUEVO: em.persist() necesita una transacción
    public void run(String... args) {
        // NUEVO: tabla cliente, 2 registros de ejemplo si está vacía
        if (em.createQuery("SELECT COUNT(c) FROM Cliente c", Long.class).getSingleResult() == 0) {
            em.persist(new Cliente("11.111.111-1", "Juan Pérez", "Av. Matta 123, Santiago"));
            em.persist(new Cliente("22.222.222-2", "María Soto", "Los Aromos 45, Melipilla"));
        }

        if (granjaRepository.count() > 0) return;

        List<Granja> granjas = List.of(
                new Granja("G1", "Granja El Peumo", "Melipilla"),
                new Granja("G2", "Granja Los Aromos", "San Pedro"),
                new Granja("G3", "Granja Santa Elena", "Curacaví"));
        granjaRepository.saveAll(granjas);

        Map<String, double[]> coordenadas = Map.of(
                "G1", new double[]{-33.6891, -71.2153},
                "G2", new double[]{-33.8946, -71.4602},
                "G3", new double[]{-33.4031, -71.1336});
        List<PuntoMedicion> puntos = new ArrayList<>();
        for (Granja g : granjas) {
            double lat = coordenadas.get(g.getId())[0];
            double lng = coordenadas.get(g.getId())[1];
            puntos.add(new PuntoMedicion(g.getId() + "-TQ-01", g.getId(), "Sala de cloración", TipoPunto.TANQUE, "Estanque de acumulación principal", lat, lng));
            puntos.add(new PuntoMedicion(g.getId() + "-LD-01", g.getId(), "Galpón 1", TipoPunto.LINEA, "Línea matriz de distribución", lat + 0.0006, lng + 0.0004));
            puntos.add(new PuntoMedicion(g.getId() + "-BB-02", g.getId(), "Galpón 2", TipoPunto.BEBEDERO, "Extremo de la línea de bebederos", lat + 0.0012, lng - 0.0005));
            puntos.add(new PuntoMedicion(g.getId() + "-BB-03", g.getId(), "Galpón 3", TipoPunto.BEBEDERO, "Extremo de la línea de bebederos", lat - 0.0009, lng + 0.0011));
        }
        puntoRepository.saveAll(puntos);

        Random aleatorio = new Random(2026); // semilla fija: siempre los mismos datos
        long ahora = System.currentTimeMillis();
        List<Medicion> mediciones = new ArrayList<>();
        for (PuntoMedicion p : puntos) {
            for (long t = ahora - 30 * DIA; t < ahora - 3 * HORA; t += 3 * HORA) {
                mediciones.add(medicion(p.getCodigo(), valorNormal(aleatorio), t));
            }
            double[] demo = LECTURAS_DEMO.get(p.getCodigo());
            if (demo != null) {
                mediciones.add(medicion(p.getCodigo(), demo[0], ahora - (long) demo[1] * MINUTO));
            } else {
                mediciones.add(medicion(p.getCodigo(), valorNormal(aleatorio), ahora - (5 + aleatorio.nextInt(15)) * MINUTO));
            }
        }
        // Historia de la alerta ya cerrada (G1-TQ-01, hace 2 días): baja a 2,60 y se recupera a 3,85
        mediciones.add(medicion("G1-TQ-01", 2.60, ahora - 2 * DIA));
        mediciones.add(medicion("G1-TQ-01", 3.85, ahora - 2 * DIA + 80 * MINUTO));
        medicionRepository.saveAll(mediciones);

        log.info("Datos iniciales cargados: {} granjas, {} puntos, {} mediciones",
                granjas.size(), puntos.size(), mediciones.size());
    }

    private static double valorNormal(Random r) {
        double v = 4.0 + r.nextGaussian() * 0.45;
        v = Math.max(3.05, Math.min(4.95, v));
        return Math.round(v * 100) / 100.0;
    }

    private static Medicion medicion(String punto, double valor, long fecha) {
        Medicion m = new Medicion();
        m.setPuntoCodigo(punto);
        m.setValorPpm(valor);
        m.setFechaHora(fecha);
        m.setEstado(ReglasCloro.evaluar(valor));
        m.setOrigen(OrigenMedicion.API);
        return m;
    }
}

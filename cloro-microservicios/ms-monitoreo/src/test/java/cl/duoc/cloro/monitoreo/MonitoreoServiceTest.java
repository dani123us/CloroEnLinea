package cl.duoc.cloro.monitoreo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.cloro.monitoreo.dto.EvaluacionRequest;
import cl.duoc.cloro.monitoreo.model.Enums.EstadoCloro;
import cl.duoc.cloro.monitoreo.model.Enums.OrigenMedicion;
import cl.duoc.cloro.monitoreo.model.Enums.TipoPunto;
import cl.duoc.cloro.monitoreo.model.Medicion;
import cl.duoc.cloro.monitoreo.model.PuntoMedicion;
import cl.duoc.cloro.monitoreo.repository.GranjaRepository;
import cl.duoc.cloro.monitoreo.repository.MedicionRepository;
import cl.duoc.cloro.monitoreo.repository.PuntoMedicionRepository;
import cl.duoc.cloro.monitoreo.service.AlertasClient;
import cl.duoc.cloro.monitoreo.service.ConflictoException;
import cl.duoc.cloro.monitoreo.service.MedicionService;
import cl.duoc.cloro.monitoreo.service.NoEncontradoException;
import cl.duoc.cloro.monitoreo.service.PuntoService;
import cl.duoc.cloro.monitoreo.service.ReglasCloro;
import cl.duoc.cloro.monitoreo.service.SimuladorLecturas;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Pruebas de la lógica de puntos y mediciones. La base de datos y ms-alertas se simulan con Mockito. */
@ExtendWith(MockitoExtension.class)
class MonitoreoServiceTest {

    @Mock GranjaRepository granjaRepository;
    @Mock PuntoMedicionRepository puntoRepository;
    @Mock MedicionRepository medicionRepository;
    @Mock AlertasClient alertasClient;
    @Mock SimuladorLecturas simulador;
    PuntoService puntoService;
    MedicionService medicionService;

    private final PuntoMedicion punto = new PuntoMedicion("G1-BB-02", "G1", "Galpón 2", TipoPunto.BEBEDERO, "Extremo", -33.6, -71.2);

    @BeforeEach
    void preparar() {
        puntoService = new PuntoService(granjaRepository, puntoRepository, medicionRepository);
        medicionService = new MedicionService(medicionRepository, puntoService, alertasClient, simulador);
    }

    @Test
    void rangosDeCloro() {
        assertEquals(EstadoCloro.NORMAL, ReglasCloro.evaluar(3.0));
        assertEquals(EstadoCloro.NORMAL, ReglasCloro.evaluar(5.0));
        assertEquals(EstadoCloro.ADVERTENCIA, ReglasCloro.evaluar(2.0));
        assertEquals(EstadoCloro.ADVERTENCIA, ReglasCloro.evaluar(6.0));
        assertEquals(EstadoCloro.CRITICO, ReglasCloro.evaluar(1.99));
        assertEquals(EstadoCloro.CRITICO, ReglasCloro.evaluar(6.01));
    }

    @Test
    void registrarCalculaEstadoYAvisaAMsAlertas() {
        when(puntoRepository.findById("G1-BB-02")).thenReturn(Optional.of(punto));
        when(medicionRepository.save(any())).thenAnswer(i -> {
            Medicion m = i.getArgument(0);
            m.setId(99L);
            return m;
        });
        Medicion m = new Medicion();
        m.setPuntoCodigo("G1-BB-02");
        m.setValorPpm(1.5);

        Medicion guardada = medicionService.registrar(m);

        assertEquals(EstadoCloro.CRITICO, guardada.getEstado());
        assertEquals(OrigenMedicion.MANUAL, guardada.getOrigen());
        verify(alertasClient).evaluar(new EvaluacionRequest("G1-BB-02", "G1", 99L, 1.5, guardada.getFechaHora()));
    }

    @Test
    void registrarEnPuntoInexistenteDa404() {
        when(puntoRepository.findById("G9-XX-01")).thenReturn(Optional.empty());
        Medicion m = new Medicion();
        m.setPuntoCodigo("G9-XX-01");
        assertThrows(NoEncontradoException.class, () -> medicionService.registrar(m));
    }

    @Test
    void noSePuedeCrearPuntoConCodigoRepetido() {
        when(puntoRepository.existsById("G1-BB-02")).thenReturn(true);
        assertThrows(ConflictoException.class, () -> puntoService.crear(punto));
    }

    @Test
    void eliminarPuntoBorraSusMediciones() {
        when(puntoRepository.findById("G1-BB-02")).thenReturn(Optional.of(punto));
        puntoService.eliminar("G1-BB-02");
        verify(medicionRepository).deleteByPuntoCodigo("G1-BB-02");
        verify(puntoRepository).delete(punto);
    }
}

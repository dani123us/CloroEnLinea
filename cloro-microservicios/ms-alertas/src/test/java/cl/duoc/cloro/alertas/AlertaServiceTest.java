package cl.duoc.cloro.alertas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.cloro.alertas.dto.Dtos.CierreRequest;
import cl.duoc.cloro.alertas.dto.Dtos.EvaluacionRequest;
import cl.duoc.cloro.alertas.dto.Dtos.UltimaMedicion;
import cl.duoc.cloro.alertas.model.Alerta;
import cl.duoc.cloro.alertas.model.Enums.EstadoAlerta;
import cl.duoc.cloro.alertas.model.Enums.EstadoCloro;
import cl.duoc.cloro.alertas.model.Enums.TipoDesviacion;
import cl.duoc.cloro.alertas.repository.AccionCorrectivaRepository;
import cl.duoc.cloro.alertas.repository.AlertaRepository;
import cl.duoc.cloro.alertas.service.AlertaService;
import cl.duoc.cloro.alertas.service.MonitoreoClient;
import cl.duoc.cloro.alertas.service.NegocioException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

/** Pruebas de las reglas de alertas. Los repositorios y el cliente HTTP se simulan con Mockito. */
@ExtendWith(MockitoExtension.class)
class AlertaServiceTest {

    @Mock AlertaRepository alertaRepository;
    @Mock AccionCorrectivaRepository accionRepository;
    @Mock MonitoreoClient monitoreoClient;
    AlertaService service;

    private final CierreRequest supervisor = new CierreRequest(10L, "Rodrigo Silva", "SUPERVISOR", "Verificado en terreno");

    @BeforeEach
    void preparar() {
        service = new AlertaService(alertaRepository, accionRepository, monitoreoClient);
    }

    @Test
    void medicionNormalNoGeneraAlerta() {
        assertTrue(service.evaluar(new EvaluacionRequest("G1-BB-02", "G1", 1L, 4.0, 1000)).isEmpty());
        verify(alertaRepository, never()).save(any());
    }

    @Test
    void medicionCriticaCreaAlerta() {
        when(alertaRepository.findFirstByPuntoCodigoAndEstado("G1-BB-02", EstadoAlerta.ABIERTA)).thenReturn(Optional.empty());
        when(alertaRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Alerta alerta = service.evaluar(new EvaluacionRequest("G1-BB-02", "G1", 1L, 1.5, 1000)).orElseThrow();

        assertEquals(EstadoCloro.CRITICO, alerta.getGravedad());
        assertEquals(TipoDesviacion.BAJO, alerta.getTipo());
        assertEquals("G1", alerta.getGranjaId());
    }

    @Test
    void alertaAbiertaSeEscalaACriticaSinDuplicar() {
        Alerta abierta = alertaAbierta(EstadoCloro.ADVERTENCIA, 5.5);
        when(alertaRepository.findFirstByPuntoCodigoAndEstado("G1-BB-02", EstadoAlerta.ABIERTA)).thenReturn(Optional.of(abierta));
        when(alertaRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Alerta escalada = service.evaluar(new EvaluacionRequest("G1-BB-02", "G1", 2L, 6.5, 2000)).orElseThrow();

        assertEquals(EstadoCloro.CRITICO, escalada.getGravedad());
        assertEquals(6.5, escalada.getValorPpm());
    }

    @Test
    void soloSupervisorPuedeCerrar() {
        NegocioException e = assertThrows(NegocioException.class,
                () -> service.cerrar(1L, new CierreRequest(1L, "Camila", "OPERARIO", "comentario")));
        assertEquals(HttpStatus.FORBIDDEN, e.getEstado());
    }

    @Test
    void noSeCierraSinAccionCorrectiva() {
        when(alertaRepository.findById(1L)).thenReturn(Optional.of(alertaAbierta(EstadoCloro.CRITICO, 1.5)));
        when(accionRepository.countByAlertaId(1L)).thenReturn(0L);

        NegocioException e = assertThrows(NegocioException.class, () -> service.cerrar(1L, supervisor));
        assertEquals(HttpStatus.CONFLICT, e.getEstado());
    }

    @Test
    void noSeCierraSiLaUltimaMedicionNoEsNormal() {
        when(alertaRepository.findById(1L)).thenReturn(Optional.of(alertaAbierta(EstadoCloro.CRITICO, 1.5)));
        when(accionRepository.countByAlertaId(1L)).thenReturn(1L);
        when(monitoreoClient.ultimaMedicion("G1-BB-02")).thenReturn(Optional.of(new UltimaMedicion(5L, 2.5, 5000, "ADVERTENCIA")));

        assertThrows(NegocioException.class, () -> service.cerrar(1L, supervisor));
    }

    @Test
    void seCierraConAccionYMedicionNormal() {
        when(alertaRepository.findById(1L)).thenReturn(Optional.of(alertaAbierta(EstadoCloro.CRITICO, 1.5)));
        when(accionRepository.countByAlertaId(1L)).thenReturn(1L);
        when(monitoreoClient.ultimaMedicion("G1-BB-02")).thenReturn(Optional.of(new UltimaMedicion(5L, 3.8, 5000, "NORMAL")));
        when(alertaRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Alerta cerrada = service.cerrar(1L, supervisor);

        assertEquals(EstadoAlerta.CERRADA, cerrada.getEstado());
        assertEquals("Rodrigo Silva", cerrada.getCerradaPorNombre());
    }

    private Alerta alertaAbierta(EstadoCloro gravedad, double valor) {
        Alerta a = new Alerta();
        a.setId(1L);
        a.setPuntoCodigo("G1-BB-02");
        a.setGranjaId("G1");
        a.setGravedad(gravedad);
        a.setValorPpm(valor);
        a.setFechaCreacion(1000);
        return a;
    }
}

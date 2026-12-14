package cl.duoc.cloro.monitoreo.service;

import cl.duoc.cloro.monitoreo.model.Granja;
import cl.duoc.cloro.monitoreo.model.PuntoMedicion;
import cl.duoc.cloro.monitoreo.repository.GranjaRepository;
import cl.duoc.cloro.monitoreo.repository.MedicionRepository;
import cl.duoc.cloro.monitoreo.repository.PuntoMedicionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lógica de negocio de granjas y puntos de medición (CRUD). */
@Service
public class PuntoService {

    private final GranjaRepository granjaRepository;
    private final PuntoMedicionRepository puntoRepository;
    private final MedicionRepository medicionRepository;

    public PuntoService(GranjaRepository granjaRepository,
                        PuntoMedicionRepository puntoRepository,
                        MedicionRepository medicionRepository) {
        this.granjaRepository = granjaRepository;
        this.puntoRepository = puntoRepository;
        this.medicionRepository = medicionRepository;
    }

    public List<Granja> listarGranjas() {
        return granjaRepository.findAll();
    }

    /** Si granjas viene vacío se devuelven todos los puntos. */
    public List<PuntoMedicion> listar(List<String> granjas) {
        if (granjas == null || granjas.isEmpty()) return puntoRepository.findAllByOrderByCodigoAsc();
        return puntoRepository.findByGranjaIdInOrderByCodigoAsc(granjas);
    }

    public PuntoMedicion obtener(String codigo) {
        return puntoRepository.findById(codigo)
                .orElseThrow(() -> new NoEncontradoException("No existe el punto " + codigo));
    }

    public PuntoMedicion crear(PuntoMedicion punto) {
        if (puntoRepository.existsById(punto.getCodigo())) {
            throw new ConflictoException("Ya existe un punto con el código " + punto.getCodigo());
        }
        validarGranja(punto.getGranjaId());
        return puntoRepository.save(punto);
    }

    /** El código viene en la URL y no se puede cambiar; se actualizan los demás campos. */
    public PuntoMedicion actualizar(String codigo, PuntoMedicion datos) {
        PuntoMedicion actual = obtener(codigo);
        validarGranja(datos.getGranjaId());
        actual.setGranjaId(datos.getGranjaId());
        actual.setGalpon(datos.getGalpon());
        actual.setTipo(datos.getTipo());
        actual.setUbicacion(datos.getUbicacion());
        actual.setLatitud(datos.getLatitud());
        actual.setLongitud(datos.getLongitud());
        return puntoRepository.save(actual);
    }

    /** Elimina el punto y sus mediciones dentro de una transacción. */
    @Transactional
    public void eliminar(String codigo) {
        PuntoMedicion punto = obtener(codigo);
        medicionRepository.deleteByPuntoCodigo(codigo);
        puntoRepository.delete(punto);
    }

    private void validarGranja(String granjaId) {
        if (!granjaRepository.existsById(granjaId)) {
            throw new NoEncontradoException("No existe la granja " + granjaId);
        }
    }
}

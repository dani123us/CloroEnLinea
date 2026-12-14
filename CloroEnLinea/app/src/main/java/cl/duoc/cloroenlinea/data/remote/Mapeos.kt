package cl.duoc.cloroenlinea.data.remote

import cl.duoc.cloroenlinea.data.local.entity.AccionCorrectivaEntity
import cl.duoc.cloroenlinea.data.local.entity.AlertaEntity
import cl.duoc.cloroenlinea.data.local.entity.MedicionEntity
import cl.duoc.cloroenlinea.data.local.entity.PuntoMedicionEntity
import cl.duoc.cloroenlinea.data.remote.dto.AccionDto
import cl.duoc.cloroenlinea.data.remote.dto.AlertaDto
import cl.duoc.cloroenlinea.data.remote.dto.MedicionDto
import cl.duoc.cloroenlinea.data.remote.dto.PuntoDto
import cl.duoc.cloroenlinea.domain.ReglasCloro
import cl.duoc.cloroenlinea.domain.model.OrigenMedicion

/* Conversión entre DTO (red) y entidades (Room). */

fun PuntoDto.aEntidad() = PuntoMedicionEntity(codigo, granjaId, galpon, tipo, ubicacion, latitud, longitud)

fun PuntoMedicionEntity.aDto() = PuntoDto(codigo, granjaId, galpon, tipo, ubicacion, latitud, longitud)

fun MedicionDto.aEntidad() = MedicionEntity(
    remoteId = id,
    puntoCodigo = puntoCodigo,
    valorPpm = valorPpm,
    fechaHora = fechaHora,
    estado = estado ?: ReglasCloro.evaluar(valorPpm),
    origen = origen ?: OrigenMedicion.API,
    usuarioId = usuarioId,
    observacion = observacion,
    latitud = latitud,
    longitud = longitud,
    sincronizada = true
)

fun MedicionEntity.aDto() = MedicionDto(
    puntoCodigo = puntoCodigo,
    valorPpm = valorPpm,
    fechaHora = fechaHora,
    origen = origen,
    usuarioId = usuarioId,
    observacion = observacion,
    latitud = latitud,
    longitud = longitud
)

fun AlertaDto.aEntidad() = AlertaEntity(
    id = id,
    puntoCodigo = puntoCodigo,
    granjaId = granjaId,
    medicionId = medicionId,
    tipo = tipo,
    gravedad = gravedad,
    valorPpm = valorPpm,
    estado = estado,
    fechaCreacion = fechaCreacion,
    fechaCierre = fechaCierre,
    cerradaPorId = cerradaPorId,
    cerradaPorNombre = cerradaPorNombre,
    comentarioCierre = comentarioCierre
)

fun AccionDto.aEntidad(alertaIdPorDefecto: Long) = AccionCorrectivaEntity(
    id = requireNotNull(id) { "La acción del servidor debe tener id" },
    alertaId = alertaId ?: alertaIdPorDefecto,
    tipoAccion = tipoAccion,
    descripcion = descripcion,
    usuarioId = usuarioId,
    usuarioNombre = usuarioNombre,
    fechaHora = fechaHora,
    fotoPath = fotoPath
)

/** Código de clima WMO (Open-Meteo) → descripción en español. */
fun descripcionClima(codigo: Int?): String = when (codigo) {
    0 -> "Despejado"
    1, 2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Niebla"
    51, 53, 55, 56, 57 -> "Llovizna"
    61, 63, 65, 66, 67, 80, 81, 82 -> "Lluvia"
    71, 73, 75, 77, 85, 86 -> "Nieve"
    95, 96, 99 -> "Tormenta"
    else -> "Sin información"
}

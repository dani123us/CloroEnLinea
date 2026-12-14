package cl.duoc.cloroenlinea.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.duoc.cloroenlinea.domain.model.EstadoAlerta
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.domain.model.OrigenMedicion
import cl.duoc.cloroenlinea.domain.model.Rol
import cl.duoc.cloroenlinea.domain.model.TipoDesviacion
import cl.duoc.cloroenlinea.domain.model.TipoPunto

/*
 * Tablas de Room. Desde la EP4 Room funciona como CACHÉ LOCAL:
 * la fuente de verdad son los microservicios, pero la app guarda una copia
 * para mostrar datos sin conexión (respuesta 12 del caso).
 */

/** Tabla "granjas". */
@Entity(tableName = "granjas")
data class GranjaEntity(
    @PrimaryKey val id: String,   // ej: "G1"
    val nombre: String,
    val comuna: String
)

/** Tabla "puntos_medicion" (respuesta 7). Se sincroniza con ms-monitoreo (CRUD). */
@Entity(
    tableName = "puntos_medicion",
    foreignKeys = [
        ForeignKey(entity = GranjaEntity::class, parentColumns = ["id"], childColumns = ["granjaId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("granjaId")]
)
data class PuntoMedicionEntity(
    @PrimaryKey val codigo: String,  // ej: "G1-BB-02"
    val granjaId: String,
    val galpon: String,
    val tipo: TipoPunto,
    val ubicacion: String,
    val latitud: Double,
    val longitud: Double
)

/**
 * Tabla "mediciones". No se editan ni se borran (respuesta 17: trazabilidad).
 * - id: id local (autoincremental).
 * - remoteId: id que le asignó ms-monitoreo. Es null mientras la medición no se ha enviado.
 * - sincronizada: false si se registró sin conexión y falta enviarla.
 */
@Entity(
    tableName = "mediciones",
    foreignKeys = [
        ForeignKey(entity = PuntoMedicionEntity::class, parentColumns = ["codigo"], childColumns = ["puntoCodigo"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("puntoCodigo"), Index("fechaHora"), Index(value = ["remoteId"], unique = true)]
)
data class MedicionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: Long? = null,
    val puntoCodigo: String,
    val valorPpm: Double,
    val fechaHora: Long,
    val estado: EstadoCloro,
    val origen: OrigenMedicion,
    val usuarioId: Long? = null,
    val observacion: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val sincronizada: Boolean = true
)

/**
 * Tabla "alertas": copia local de las alertas de ms-alertas (el id es el del servidor).
 * No tiene llave foránea al punto porque el servidor puede conservar alertas de puntos eliminados.
 */
@Entity(tableName = "alertas", indices = [Index("puntoCodigo"), Index("estado")])
data class AlertaEntity(
    @PrimaryKey val id: Long,
    val puntoCodigo: String,
    val granjaId: String,
    val medicionId: Long? = null,
    val tipo: TipoDesviacion,
    val gravedad: EstadoCloro,
    val valorPpm: Double,
    val estado: EstadoAlerta = EstadoAlerta.ABIERTA,
    val fechaCreacion: Long,
    val fechaCierre: Long? = null,
    val cerradaPorId: Long? = null,
    val cerradaPorNombre: String? = null,
    val comentarioCierre: String? = null
)

/** Tabla "acciones_correctivas": copia local de ms-alertas (respuesta 23). */
@Entity(
    tableName = "acciones_correctivas",
    foreignKeys = [
        ForeignKey(entity = AlertaEntity::class, parentColumns = ["id"], childColumns = ["alertaId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("alertaId")]
)
data class AccionCorrectivaEntity(
    @PrimaryKey val id: Long,
    val alertaId: Long,
    val tipoAccion: String,
    val descripcion: String,
    val usuarioId: Long,
    val usuarioNombre: String,
    val fechaHora: Long,
    val fotoPath: String? = null
)

/** Tabla "usuarios". Se guarda el hash de la contraseña, nunca el texto plano. */
@Entity(tableName = "usuarios", indices = [Index(value = ["email"], unique = true)])
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val email: String,
    val passwordHash: String,
    val rol: Rol
)

/** Tabla intermedia "usuario_granja": un usuario puede tener varias granjas (respuesta 15). */
@Entity(
    tableName = "usuario_granja",
    primaryKeys = ["usuarioId", "granjaId"],
    foreignKeys = [
        ForeignKey(entity = UsuarioEntity::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = GranjaEntity::class, parentColumns = ["id"], childColumns = ["granjaId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("granjaId")]
)
data class UsuarioGranjaEntity(
    val usuarioId: Long,
    val granjaId: String
)

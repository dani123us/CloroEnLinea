package cl.duoc.cloroenlinea.data.local

import androidx.room.withTransaction
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.local.entity.PuntoMedicionEntity
import cl.duoc.cloroenlinea.data.local.entity.UsuarioEntity
import cl.duoc.cloroenlinea.data.local.entity.UsuarioGranjaEntity
import cl.duoc.cloroenlinea.domain.Config
import cl.duoc.cloroenlinea.domain.Seguridad
import cl.duoc.cloroenlinea.domain.model.Rol
import cl.duoc.cloroenlinea.domain.model.TipoPunto

/**
 * Carga la PRIMERA vez que se abre la app lo mínimo para poder iniciar sesión sin conexión:
 * 3 granjas, sus 12 puntos y los 16 usuarios ficticios (copia local de ms-usuarios) (respuestas 10 y 34).
 * Las mediciones y alertas se descargan desde los microservicios al sincronizar.
 */
class DatosIniciales(private val db: AppDatabase) {

    suspend fun cargarSiEsNecesario() {
        if (db.granjaDao().contarGranjas() > 0) return
        db.withTransaction { // o se guarda todo, o no se guarda nada
            db.granjaDao().insertarGranjas(GRANJAS)
            db.granjaDao().upsertPuntos(crearPuntos())
            crearUsuarios()
        }
    }

    private fun crearPuntos(): List<PuntoMedicionEntity> {
        val coordenadas = mapOf(
            "G1" to (-33.6891 to -71.2153),
            "G2" to (-33.8946 to -71.4602),
            "G3" to (-33.4031 to -71.1336)
        )
        return GRANJAS.flatMap { granja ->
            val (lat, lng) = coordenadas.getValue(granja.id)
            listOf(
                PuntoMedicionEntity("${granja.id}-TQ-01", granja.id, "Sala de cloración", TipoPunto.TANQUE, "Estanque de acumulación principal", lat, lng),
                PuntoMedicionEntity("${granja.id}-LD-01", granja.id, "Galpón 1", TipoPunto.LINEA, "Línea matriz de distribución", lat + 0.0006, lng + 0.0004),
                PuntoMedicionEntity("${granja.id}-BB-02", granja.id, "Galpón 2", TipoPunto.BEBEDERO, "Extremo de la línea de bebederos", lat + 0.0012, lng - 0.0005),
                PuntoMedicionEntity("${granja.id}-BB-03", granja.id, "Galpón 3", TipoPunto.BEBEDERO, "Extremo de la línea de bebederos", lat - 0.0009, lng + 0.0011)
            )
        }
    }

    private suspend fun crearUsuarios() {
        val todas = listOf("G1", "G2", "G3")
        // id, nombre, email, rol, granjas asignadas
        val datos = listOf(
            Triple(1L, "Camila Rojas", "operario@cloro.cl") to (Rol.OPERARIO to listOf("G1")),
            Triple(2L, "Diego Fuentes", "operario2@cloro.cl") to (Rol.OPERARIO to listOf("G1")),
            Triple(3L, "Valentina Soto", "operario3@cloro.cl") to (Rol.OPERARIO to listOf("G2")),
            Triple(4L, "Matías Herrera", "operario4@cloro.cl") to (Rol.OPERARIO to listOf("G2")),
            Triple(5L, "Fernanda Muñoz", "operario5@cloro.cl") to (Rol.OPERARIO to listOf("G3")),
            Triple(6L, "Benjamín Castro", "operario6@cloro.cl") to (Rol.OPERARIO to listOf("G3")),
            Triple(7L, "Javiera Pizarro", "operario7@cloro.cl") to (Rol.OPERARIO to listOf("G1", "G2")),
            Triple(8L, "Tomás Navarro", "operario8@cloro.cl") to (Rol.OPERARIO to listOf("G2", "G3")),
            Triple(9L, "Isidora Vega", "operario9@cloro.cl") to (Rol.OPERARIO to listOf("G3")),
            Triple(10L, "Rodrigo Silva", "supervisor@cloro.cl") to (Rol.SUPERVISOR to listOf("G1", "G2")),
            Triple(11L, "Paula Contreras", "supervisor2@cloro.cl") to (Rol.SUPERVISOR to listOf("G3")),
            Triple(12L, "Andrés Morales", "supervisor3@cloro.cl") to (Rol.SUPERVISOR to listOf("G1")),
            Triple(13L, "Carolina Díaz", "supervisor4@cloro.cl") to (Rol.SUPERVISOR to listOf("G2", "G3")),
            Triple(14L, "Patricio Reyes", "jefatura@cloro.cl") to (Rol.JEFATURA to todas),
            Triple(15L, "Mónica Álvarez", "jefatura2@cloro.cl") to (Rol.JEFATURA to todas),
            Triple(16L, "Sofía Ramírez", "admin@cloro.cl") to (Rol.ADMINISTRADOR to todas)
        )
        db.usuarioDao().insertarUsuarios(datos.map { (u, rolGranjas) ->
            UsuarioEntity(u.first, u.second, u.third, Seguridad.hashPassword(u.third, Config.PASSWORD_DEMO), rolGranjas.first)
        })
        db.usuarioDao().insertarAsignaciones(datos.flatMap { (u, rolGranjas) ->
            rolGranjas.second.map { UsuarioGranjaEntity(u.first, it) }
        })
    }

    private companion object {
        val GRANJAS = listOf(
            GranjaEntity("G1", "Granja El Peumo", "Melipilla"),
            GranjaEntity("G2", "Granja Los Aromos", "San Pedro"),
            GranjaEntity("G3", "Granja Santa Elena", "Curacaví")
        )
    }
}

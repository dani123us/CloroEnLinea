package cl.duoc.cloroenlinea.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import cl.duoc.cloroenlinea.data.local.entity.UsuarioEntity
import cl.duoc.cloroenlinea.data.local.entity.UsuarioGranjaEntity

@Dao
interface UsuarioDao {

    @Upsert
    suspend fun upsertUsuario(usuario: UsuarioEntity)

    @Query("DELETE FROM usuario_granja WHERE usuarioId = :usuarioId")
    suspend fun eliminarAsignaciones(usuarioId: Long)

    /** Copia local de un usuario que llegó del microservicio (para poder entrar sin conexión). */
    @Transaction
    suspend fun guardarUsuario(usuario: UsuarioEntity, granjaIds: List<String>) {
        upsertUsuario(usuario)
        eliminarAsignaciones(usuario.id)
        insertarAsignaciones(granjaIds.map { UsuarioGranjaEntity(usuario.id, it) })
    }

    @Query("UPDATE usuarios SET passwordHash = :hash WHERE email = :email")
    suspend fun actualizarPassword(email: String, hash: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarUsuarios(usuarios: List<UsuarioEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarAsignaciones(asignaciones: List<UsuarioGranjaEntity>)

    @Query("SELECT * FROM usuarios WHERE email = :email LIMIT 1")
    suspend fun buscarPorEmail(email: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id")
    suspend fun obtenerPorId(id: Long): UsuarioEntity?

    @Query("SELECT granjaId FROM usuario_granja WHERE usuarioId = :usuarioId ORDER BY granjaId")
    suspend fun obtenerGranjasDeUsuario(usuarioId: Long): List<String>
}

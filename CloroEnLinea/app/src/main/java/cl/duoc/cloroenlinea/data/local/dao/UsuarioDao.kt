package cl.duoc.cloroenlinea.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.duoc.cloroenlinea.data.local.entity.UsuarioEntity
import cl.duoc.cloroenlinea.data.local.entity.UsuarioGranjaEntity

@Dao
interface UsuarioDao {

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

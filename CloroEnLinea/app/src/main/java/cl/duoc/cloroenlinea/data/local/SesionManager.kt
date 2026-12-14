package cl.duoc.cloroenlinea.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sesion")

/**
 * Segunda forma de persistencia local: DataStore (pares clave-valor).
 * Solo guarda el id del usuario logueado para mantener la sesión abierta.
 */
class SesionManager(private val context: Context) {

    private val claveUsuarioId = longPreferencesKey("usuario_id")

    suspend fun obtenerUsuarioId(): Long? =
        context.dataStore.data.map { it[claveUsuarioId] }.first()

    suspend fun guardarUsuarioId(id: Long) {
        context.dataStore.edit { it[claveUsuarioId] = id }
    }

    suspend fun cerrarSesion() {
        context.dataStore.edit { it.remove(claveUsuarioId) }
    }
}

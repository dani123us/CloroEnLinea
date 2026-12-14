package cl.duoc.cloroenlinea.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import cl.duoc.cloroenlinea.data.local.dao.AlertaDao
import cl.duoc.cloroenlinea.data.local.dao.GranjaDao
import cl.duoc.cloroenlinea.data.local.dao.MedicionDao
import cl.duoc.cloroenlinea.data.local.dao.UsuarioDao
import cl.duoc.cloroenlinea.data.local.entity.AccionCorrectivaEntity
import cl.duoc.cloroenlinea.data.local.entity.AlertaEntity
import cl.duoc.cloroenlinea.data.local.entity.GranjaEntity
import cl.duoc.cloroenlinea.data.local.entity.MedicionEntity
import cl.duoc.cloroenlinea.data.local.entity.PuntoMedicionEntity
import cl.duoc.cloroenlinea.data.local.entity.UsuarioEntity
import cl.duoc.cloroenlinea.data.local.entity.UsuarioGranjaEntity

@Database(
    entities = [
        GranjaEntity::class,
        PuntoMedicionEntity::class,
        MedicionEntity::class,
        AlertaEntity::class,
        AccionCorrectivaEntity::class,
        UsuarioEntity::class,
        UsuarioGranjaEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun granjaDao(): GranjaDao
    abstract fun medicionDao(): MedicionDao
    abstract fun alertaDao(): AlertaDao
    abstract fun usuarioDao(): UsuarioDao

    companion object {
        // Patrón Singleton: una sola instancia de la base para toda la app.
        @Volatile
        private var instancia: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cloro_en_linea.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instancia = it }
            }
    }
}

package cl.duoc.cloroenlinea.di

import android.content.Context
import cl.duoc.cloroenlinea.data.local.AppDatabase
import cl.duoc.cloroenlinea.data.local.DatosIniciales
import cl.duoc.cloroenlinea.data.local.SesionManager
import cl.duoc.cloroenlinea.data.remote.RetrofitClient
import cl.duoc.cloroenlinea.data.repository.AlertaRepository
import cl.duoc.cloroenlinea.data.repository.AuthRepository
import cl.duoc.cloroenlinea.data.repository.ClimaRepository
import cl.duoc.cloroenlinea.data.repository.MedicionRepository
import cl.duoc.cloroenlinea.data.repository.UsuarioRepository
import cl.duoc.cloroenlinea.nativo.NotificadorAlertas
import cl.duoc.cloroenlinea.nativo.UbicacionHelper

/**
 * Inyección de dependencias MANUAL: aquí se crean una sola vez la base de datos,
 * los servicios Retrofit y los repositorios, y se comparten en toda la app.
 * Los ViewModels los reciben por constructor (ver AppViewModelProvider).
 */
class AppContainer(context: Context) {

    private val database = AppDatabase.getInstance(context)

    val sesionManager = SesionManager(context)
    val notificador = NotificadorAlertas(context)
    val ubicacionHelper = UbicacionHelper(context)

    val datosIniciales = DatosIniciales(database)

    val authRepository = AuthRepository(
        database.usuarioDao(), database.granjaDao(), sesionManager, RetrofitClient.usuarios
    )

    val usuarioRepository = UsuarioRepository(RetrofitClient.usuarios, authRepository)

    val alertaRepository = AlertaRepository(
        database.alertaDao(), database.granjaDao(), RetrofitClient.alertas, notificador
    )

    val medicionRepository = MedicionRepository(
        database.granjaDao(), database.medicionDao(), RetrofitClient.monitoreo, alertaRepository
    )

    val climaRepository = ClimaRepository(RetrofitClient.openMeteo)
}

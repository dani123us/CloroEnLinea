package cl.duoc.cloroenlinea

import android.app.Application
import cl.duoc.cloroenlinea.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Clase Application: se crea antes que cualquier pantalla y vive mientras la app esté abierta. */
class CloroApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Si Android cerró la app y la vuelve a abrir en una pantalla interna,
        // se recupera la sesión guardada en DataStore.
        appScope.launch { container.authRepository.restaurarSesion() }
    }
}

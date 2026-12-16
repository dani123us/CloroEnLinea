package cl.duoc.cloroenlinea.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.cloroenlinea.CloroApp
import cl.duoc.cloroenlinea.ui.navigation.NavegacionViewModel
import cl.duoc.cloroenlinea.ui.screens.admin.AdminPuntosViewModel
import cl.duoc.cloroenlinea.ui.screens.admin.FormularioPuntoViewModel
import cl.duoc.cloroenlinea.ui.screens.alertas.AlertasViewModel
import cl.duoc.cloroenlinea.ui.screens.alertas.DetalleAlertaViewModel
import cl.duoc.cloroenlinea.ui.screens.detalle.DetallePuntoViewModel
import cl.duoc.cloroenlinea.ui.screens.inicio.InicioViewModel
import cl.duoc.cloroenlinea.ui.screens.cuenta.RecuperarViewModel
import cl.duoc.cloroenlinea.ui.screens.cuenta.RegistroViewModel
import cl.duoc.cloroenlinea.ui.screens.login.LoginViewModel
import cl.duoc.cloroenlinea.ui.screens.usuarios.AdminUsuariosViewModel
import cl.duoc.cloroenlinea.ui.screens.medicion.RegistrarMedicionViewModel
import cl.duoc.cloroenlinea.ui.screens.perfil.PerfilViewModel
import cl.duoc.cloroenlinea.ui.screens.puntos.PuntosViewModel
import cl.duoc.cloroenlinea.ui.screens.resumen.ResumenViewModel

/**
 * Fábrica de ViewModels: le entrega a cada ViewModel los repositorios que necesita.
 * Si creas un ViewModel nuevo, agrégalo aquí con su initializer { ... }.
 */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer { NavegacionViewModel(contenedor().authRepository, contenedor().alertaRepository) }
        initializer { InicioViewModel(contenedor().datosIniciales, contenedor().authRepository) }
        initializer { LoginViewModel(contenedor().authRepository) }
        initializer { RegistroViewModel(contenedor().authRepository) }
        initializer { RecuperarViewModel(contenedor().authRepository) }
        initializer { AdminUsuariosViewModel(contenedor().authRepository, contenedor().usuarioRepository) }
        initializer { PuntosViewModel(contenedor().authRepository, contenedor().medicionRepository) }
        initializer {
            DetallePuntoViewModel(
                createSavedStateHandle(), contenedor().medicionRepository,
                contenedor().authRepository, contenedor().climaRepository
            )
        }
        initializer {
            RegistrarMedicionViewModel(
                createSavedStateHandle(), contenedor().medicionRepository,
                contenedor().authRepository, contenedor().ubicacionHelper
            )
        }
        initializer { AlertasViewModel(contenedor().authRepository, contenedor().alertaRepository) }
        initializer {
            DetalleAlertaViewModel(
                createSavedStateHandle(), contenedor().alertaRepository,
                contenedor().medicionRepository, contenedor().authRepository
            )
        }
        initializer {
            ResumenViewModel(contenedor().authRepository, contenedor().medicionRepository, contenedor().alertaRepository)
        }
        initializer { PerfilViewModel(contenedor().authRepository, contenedor().medicionRepository) }
        initializer { AdminPuntosViewModel(contenedor().authRepository, contenedor().medicionRepository) }
        initializer {
            FormularioPuntoViewModel(createSavedStateHandle(), contenedor().authRepository, contenedor().medicionRepository)
        }
    }
}

/** Obtiene el contenedor de dependencias desde la clase Application. */
private fun CreationExtras.contenedor() =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as CloroApp).container

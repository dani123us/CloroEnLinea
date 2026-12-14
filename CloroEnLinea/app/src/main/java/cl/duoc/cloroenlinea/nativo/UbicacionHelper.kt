package cl.duoc.cloroenlinea.nativo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed interface ResultadoUbicacion {
    data class Exito(val latitud: Double, val longitud: Double, val precisionMetros: Float) : ResultadoUbicacion
    data object SinPermiso : ResultadoUbicacion
    data object GpsDesactivado : ResultadoUbicacion
    data object NoDisponible : ResultadoUbicacion
}

/**
 * RECURSO NATIVO: GPS.
 * Usa LocationManager del sistema (no requiere Google Play Services).
 * Se pide una ubicación "actual"; si tarda más de 15 s se usa la última conocida.
 */
class UbicacionHelper(private val context: Context) {

    private val locationManager = context.getSystemService(LocationManager::class.java)

    fun tienePermiso(): Boolean =
        tienePermiso(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            tienePermiso(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    @SuppressLint("MissingPermission") // el permiso se revisa en la primera línea
    suspend fun obtenerUbicacionActual(): ResultadoUbicacion {
        if (!tienePermiso()) return ResultadoUbicacion.SinPermiso

        val proveedor = when {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> return ResultadoUbicacion.GpsDesactivado
        }

        val ubicacion: Location? = withTimeoutOrNull(15_000) { pedirUbicacion(proveedor) }
            ?: locationManager.getLastKnownLocation(proveedor)

        return ubicacion?.let { ResultadoUbicacion.Exito(it.latitude, it.longitude, it.accuracy) }
            ?: ResultadoUbicacion.NoDisponible
    }

    @SuppressLint("MissingPermission")
    private suspend fun pedirUbicacion(proveedor: String): Location? =
        suspendCancellableCoroutine { continuacion ->
            val cancelacion = CancellationSignal()
            continuacion.invokeOnCancellation { cancelacion.cancel() }
            LocationManagerCompat.getCurrentLocation(
                locationManager, proveedor, cancelacion, ContextCompat.getMainExecutor(context)
            ) { location -> if (continuacion.isActive) continuacion.resume(location) }
        }

    /** Distancia en metros entre la posición del operario y el punto registrado. */
    fun distanciaMetros(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val resultado = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, resultado)
        return resultado[0]
    }
}

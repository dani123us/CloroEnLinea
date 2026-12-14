package cl.duoc.cloroenlinea.ui.screens.detalle

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.ui.theme.color
import java.util.Locale

/**
 * Tarjeta de la API EXTERNA (Open-Meteo): clima actual en la granja.
 * Es independiente de los microservicios: si falla, el resto de la pantalla funciona igual.
 */
@Composable
fun TarjetaClima(estado: EstadoClima, onReintentar: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(8.dp))
                Text("Clima actual en la granja", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text("API externa · Open-Meteo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            // ANIMACIÓN: fundido entre "cargando", "datos" y "error"
            AnimatedContent(targetState = estado, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "clima") { e ->
                when (e) {
                    EstadoClima.Cargando -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Consultando Open-Meteo…", style = MaterialTheme.typography.bodyMedium)
                    }
                    is EstadoClima.NoDisponible -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(10.dp))
                        Text("Clima no disponible: ${e.mensaje}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = onReintentar) { Text("Reintentar") }
                    }
                    is EstadoClima.Disponible -> Column {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            DatoClima(Icons.Filled.Thermostat, String.format(Locale.US, "%.1f °C", e.clima.temperatura), e.clima.descripcion)
                            DatoClima(Icons.Filled.WaterDrop, e.clima.humedad?.let { "$it %" } ?: "—", "Humedad")
                            DatoClima(Icons.Filled.Air, e.clima.viento?.let { String.format(Locale.US, "%.0f km/h", it) } ?: "—", "Viento")
                        }
                        if (e.clima.calorAlto) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Temperatura alta: las aves consumen más agua y el cloro se agota más rápido. Conviene medir con mayor frecuencia.",
                                style = MaterialTheme.typography.bodySmall,
                                color = EstadoCloro.ADVERTENCIA.color()
                            )
                        }
                        e.clima.hora?.let {
                            Spacer(Modifier.height(4.dp))
                            Text("Actualizado a las $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DatoClima(icono: ImageVector, valor: String, etiqueta: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(valor, style = MaterialTheme.typography.titleMedium)
        Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

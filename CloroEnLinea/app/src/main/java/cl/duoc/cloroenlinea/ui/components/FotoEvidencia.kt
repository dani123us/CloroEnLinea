package cl.duoc.cloroenlinea.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import cl.duoc.cloroenlinea.nativo.CamaraHelper
import cl.duoc.cloroenlinea.nativo.abrirAjustesDeLaApp
import cl.duoc.cloroenlinea.nativo.tienePermiso
import coil.compose.AsyncImage
import java.io.File

/**
 * RECURSO NATIVO (cámara) con manejo de permisos.
 * Flujo:
 *  1) Botón "Tomar foto" → ¿hay permiso CAMERA? Si no, se pide.
 *  2) Se crea un archivo vacío en la carpeta privada y su URI del FileProvider.
 *  3) Se abre la app de cámara (contrato TakePicture) que escribe la foto en esa URI.
 *  4) Si se tomó la foto → se avisa al ViewModel con la ruta; si se canceló → se borra el archivo.
 *  5) La foto se muestra con borde redondeado y tamaño fijo (Coil + clip).
 */
@Composable
fun FotoEvidencia(
    fotoPath: String?,
    onFotoTomada: (String) -> Unit,
    onQuitarFoto: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // rememberSaveable: si se gira la pantalla mientras la cámara está abierta, no se pierde la ruta
    var archivoPendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var permisoNegado by rememberSaveable { mutableStateOf(false) }

    val lanzadorCamara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
        val ruta = archivoPendiente
        if (exito && ruta != null) onFotoTomada(ruta) else ruta?.let { File(it).delete() }
        archivoPendiente = null
    }

    fun abrirCamara() {
        val archivo = CamaraHelper.crearArchivoFoto(context)
        archivoPendiente = archivo.absolutePath
        try {
            lanzadorCamara.launch(CamaraHelper.uriParaCamara(context, archivo))
        } catch (e: ActivityNotFoundException) {
            archivo.delete()
            archivoPendiente = null
            onError("No se encontró una app de cámara en el dispositivo")
        }
    }

    val lanzadorPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        permisoNegado = !concedido
        if (concedido) abrirCamara() else onError("Sin permiso de cámara no se puede adjuntar evidencia")
    }

    Column(modifier) {
        if (fotoPath == null || !File(fotoPath).exists()) {
            OutlinedButton(onClick = {
                if (tienePermiso(context, Manifest.permission.CAMERA)) abrirCamara()
                else lanzadorPermiso.launch(Manifest.permission.CAMERA)
            }) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tomar foto de evidencia (opcional)")
            }
            if (permisoNegado) {
                TextButton(onClick = { abrirAjustesDeLaApp(context) }) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Abrir ajustes de permisos")
                }
            }
        } else {
            Row(verticalAlignment = Alignment.Top) {
                Box {
                    MiniaturaFoto(fotoPath, tamanoDp = 120)
                    FilledTonalIconButton(
                        onClick = onQuitarFoto,
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp)
                    ) { Icon(Icons.Filled.Close, contentDescription = "Quitar foto", modifier = Modifier.size(18.dp)) }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "Foto adjunta. Queda guardada en el teléfono y el servidor guarda su referencia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Miniatura con borde redondeado; al tocarla se ve la foto en grande. */
@Composable
fun MiniaturaFoto(fotoPath: String, tamanoDp: Int = 96) {
    var ampliada by rememberSaveable { mutableStateOf(false) }
    val forma = RoundedCornerShape(12.dp)
    AsyncImage(
        model = File(fotoPath),
        contentDescription = "Foto de evidencia",
        contentScale = ContentScale.Crop, // recorta para llenar el cuadrado sin deformar
        modifier = Modifier
            .size(tamanoDp.dp)
            .clip(forma)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, forma)
            .clickable { ampliada = true }
    )
    if (ampliada) {
        Dialog(onDismissRequest = { ampliada = false }) {
            Box {
                AsyncImage(
                    model = File(fotoPath),
                    contentDescription = "Foto de evidencia ampliada",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                )
                FilledTonalIconButton(
                    onClick = { ampliada = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    shape = CircleShape
                ) { Icon(Icons.Filled.Close, contentDescription = "Cerrar") }
            }
        }
    }
}

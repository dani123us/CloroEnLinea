package cl.duoc.cloroenlinea.nativo

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * RECURSO NATIVO: cámara.
 * La foto se guarda en la carpeta PRIVADA de la app (files/evidencias), que otras apps no ven.
 * A la app de cámara se le entrega una URI temporal del FileProvider, no la ruta real.
 */
object CamaraHelper {

    fun crearArchivoFoto(context: Context): File {
        val carpeta = File(context.filesDir, "evidencias").apply { mkdirs() }
        val nombre = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(carpeta, "evidencia_$nombre.jpg")
    }

    fun uriParaCamara(context: Context, archivo: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
}

package cl.duoc.cloroenlinea.nativo

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.duoc.cloroenlinea.MainActivity
import cl.duoc.cloroenlinea.R
import cl.duoc.cloroenlinea.data.local.entity.AlertaEntity
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.ui.util.Formatos

/**
 * RECURSO NATIVO: notificaciones locales (respuesta 26: notificaciones locales en el MVP).
 *
 * - Dos canales: críticas (prioridad alta, suena y aparece arriba) y advertencias.
 * - En Android 13+ se necesita el permiso POST_NOTIFICATIONS: si no está concedido,
 *   simplemente no se notifica (la alerta igual queda registrada en la app).
 */
class NotificadorAlertas(private val context: Context) {

    init {
        crearCanales()
    }

    fun notificar(alerta: AlertaEntity, granjaNombre: String) {
        if (!tienePermiso(context, Manifest.permission.POST_NOTIFICATIONS) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) return

        val critica = alerta.gravedad == EstadoCloro.CRITICO
        val titulo = if (critica) "Cloro CRÍTICO en ${alerta.puntoCodigo}" else "Advertencia de cloro en ${alerta.puntoCodigo}"
        val texto = "${alerta.tipo.etiqueta}: ${Formatos.ppm(alerta.valorPpm)} · $granjaNombre"

        // Al tocar la notificación se abre la app
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, alerta.id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificacion = NotificationCompat.Builder(context, if (critica) CANAL_CRITICAS else CANAL_ADVERTENCIAS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setColor(ContextCompat.getColor(context, R.color.notificacion_critica))
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$texto\nRevisa la alerta y registra la acción correctiva."))
            .setPriority(if (critica) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(alerta.id.toInt(), notificacion)
        } catch (e: SecurityException) {
            // El usuario revocó el permiso justo ahora: no se notifica.
        }
    }

    private fun crearCanales() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CANAL_CRITICAS, context.getString(R.string.canal_criticas), NotificationManager.IMPORTANCE_HIGH)
                .apply { description = context.getString(R.string.canal_criticas_desc) }
        )
        manager.createNotificationChannel(
            NotificationChannel(CANAL_ADVERTENCIAS, context.getString(R.string.canal_advertencias), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = context.getString(R.string.canal_advertencias_desc) }
        )
    }

    companion object {
        const val CANAL_CRITICAS = "alertas_criticas"
        const val CANAL_ADVERTENCIAS = "alertas_advertencias"
    }
}

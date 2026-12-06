package cl.duocuc.Induztek.notificaciones

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import cl.duocuc.Induztek.MainActivity
import cl.duocuc.Induztek.R
import cl.duocuc.Induztek.permisos.Permisos

object NotificacionesLocales {

    private const val ID_CANAL = "estado_protocolos"

    fun notificarEstadoProtocolo(
        context: Context,
        numeroProtocolo: String,
        estado: String
    ) {
        val textoEstado = when (estado) {
            "REGISTRADO_TERRENO" -> "registrado y pendiente de formalización"
            "OBSERVADO" -> "observado; requiere revisión"
            "FORMALIZADO" -> "formalizado"
            "ANULADO" -> "anulado"
            else -> estado.lowercase().replace('_', ' ')
        }
        mostrar(
            context = context,
            id = numeroProtocolo.hashCode(),
            titulo = "Actualización de protocolo",
            mensaje = "El protocolo $numeroProtocolo fue $textoEstado."
        )
    }

    fun notificarVisitaRegistrada(
        context: Context,
        numeroOt: String,
        cantidadProtocolos: Int,
        id: Long
    ) {
        val detalle = if (cantidadProtocolos == 1) {
            "Se registró la visita OT-$numeroOt con 1 protocolo."
        } else {
            "Se registró la visita OT-$numeroOt con $cantidadProtocolos protocolos."
        }
        mostrar(
            context = context,
            id = id.hashCode(),
            titulo = "Visita registrada",
            mensaje = detalle
        )
    }

    fun notificarInstrumentoCreado(
        context: Context,
        nombre: String,
        numeroSerie: String
    ) {
        mostrar(
            context = context,
            id = numeroSerie.hashCode(),
            titulo = "Instrumento registrado",
            mensaje = "$nombre (S/N $numeroSerie) se agregó al inventario."
        )
    }

    private fun mostrar(
        context: Context,
        id: Int,
        titulo: String,
        mensaje: String
    ) {
        if (!Permisos.notificacionesHabilitadas(context)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !Permisos.tiene(context, Manifest.permission.POST_NOTIFICATIONS)
        ) return

        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    ID_CANAL,
                    "Actividad de Induztek",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notificacion = NotificationCompat.Builder(context, ID_CANAL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(mensaje)
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        manager.notify(id, notificacion)
    }
}

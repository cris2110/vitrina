package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Notificaciones locales de recordatorio para pedidos sin responder.
 * Respeta el permiso POST_NOTIFICATIONS (Android 13+) y el horario de silencio de la tienda.
 */
object OrderNotificationHelper {
    private const val CHANNEL_ID = "vitrina_order_reminders"
    private const val PREFS_NAME = "vitrina_reminder_state"
    private const val NOTIFICATION_ID_BASE = 7400

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Recordatorios de pedidos",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisa cuando tienes pedidos nuevos pendientes de responder."
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Evalúa los pedidos sin responder y dispara una notificación local una sola vez por umbral configurado
     * (ej. 15, 30, 60 min), respetando el horario de silencio.
     */
    fun checkAndNotifyPendingOrders(
        context: Context,
        store: StoreProfile,
        orders: List<OrderRecord>,
        allowPush: Boolean
    ) {
        if (!allowPush || !store.reminderEnabled || !hasNotificationPermission(context)) return
        if (PricingCalculator.isInQuietHours(store.quietStartHour, store.quietEndHour)) return

        ensureChannel(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val intervals = store.reminderIntervals.filter { it > 0L }.sorted()
        if (intervals.isEmpty()) return

        val nowMs = System.currentTimeMillis()
        orders.filter { it.isUnanswered }.forEach { order ->
            val createdMs = order.createdAt?.toDate()?.time ?: return@forEach
            val elapsed = PricingCalculator.elapsedMinutes(createdMs, nowMs)
            val reachedThreshold = intervals.lastOrNull { elapsed >= it } ?: return@forEach
            val key = "order_${order.id}_$reachedThreshold"
            if (prefs.getBoolean(key, false)) return@forEach

            sendNotification(context, order, elapsed)
            prefs.edit().putBoolean(key, true).apply()
        }
    }

    private fun sendNotification(context: Context, order: OrderRecord, elapsedMinutes: Long) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            order.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Pedido #${order.orderNumber} sin responder")
            .setContentText("${order.buyerName} espera respuesta hace ${elapsedMinutes} min.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify(NOTIFICATION_ID_BASE + (order.id.hashCode() and 0x0FFF), notification)
        } catch (_: SecurityException) {
            // El usuario revocó permisos de notificación.
        }
    }
}

package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

private const val TAG = "VyaparNotifications"

object VyaparNotificationManager {
    private const val CHANNEL_ORDERS = "vyapar_orders"
    private const val CHANNEL_PAYMENTS = "vyapar_payments"
    private const val CHANNEL_ALERTS = "vyapar_alerts"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val ordersChannel = NotificationChannel(
            CHANNEL_ORDERS,
            "ONDC & WhatsApp Orders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Instant heads-up alerts for incoming ONDC and WhatsApp customer orders"
            enableVibration(true)
        }

        val paymentsChannel = NotificationChannel(
            CHANNEL_PAYMENTS,
            "UPI Payments & Udhaar",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Soundbox confirmations for UPI payments and settled Udhaar dues"
            enableVibration(true)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Low Stock & GST Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Restock warnings for fast-selling SKUs and monthly GSTR-1 deadlines"
        }

        manager.createNotificationChannels(listOf(ordersChannel, paymentsChannel, alertsChannel))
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

    fun notifyNewOrder(context: Context, title: String, message: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_ORDERS,
            title = title,
            message = message,
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun notifyUpiPayment(context: Context, title: String, message: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_PAYMENTS,
            title = title,
            message = message,
            priority = NotificationCompat.PRIORITY_HIGH
        )
    }

    fun notifyLowStock(context: Context, title: String, message: String) {
        postNotification(
            context = context,
            channelId = CHANNEL_ALERTS,
            title = title,
            message = message,
            priority = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        title: String,
        message: String,
        priority: Int
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) {
            Log.d(TAG, "Notification permission not granted; relying on in-app glass banner")
            return
        }
        try {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                channelId.hashCode(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(priority)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "Skipped system notification due to permission", e)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to post notification", e)
        }
    }
}

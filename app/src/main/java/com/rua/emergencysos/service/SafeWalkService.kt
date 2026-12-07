package com.rua.emergencysos.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.rua.emergencysos.R
import com.rua.emergencysos.ui.SafeWalkActivity
import com.rua.emergencysos.util.LocationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * "Safe Walk" dead-man's switch. The user sets a timer for a risky journey. If they do not
 * confirm "I'm safe" before it ends (plus a 30 second grace period), the SOS alert is sent
 * automatically. Runs as a foreground service so the OS keeps the timer alive.
 */
class SafeWalkService : Service() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_SAFE) {
            endWalk(removeNotification = true, text = "")
            return START_NOT_STICKY
        }

        val minutes = intent?.getIntExtra(EXTRA_MINUTES, 10) ?: 10
        createChannel()
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0

        val durationMs = minutes * 60_000L
        endTimeMillis = System.currentTimeMillis() + durationMs
        running = true

        val endText = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(endTimeMillis))
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID,
            buildNotification("Safe Walk active. Confirm you are safe before $endText", true), type
        )

        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ startGracePeriod() }, durationMs)
        return START_NOT_STICKY
    }

    private fun startGracePeriod() {
        postNotification(buildNotification("Are you safe? SOS will be sent in 30 seconds.", true))
        handler.postDelayed({ triggerSos() }, GRACE_MS)
    }

    private fun triggerSos() {
        LocationHelper.getLocation(this) { location ->
            val sent = SosSender.sendFullAlert(this, location)
            val text = if (sent > 0) "Safe Walk timer ended: SOS sent to $sent contact(s)"
            else "Safe Walk timer ended: SOS could not be sent"
            endWalk(removeNotification = false, text = text)
        }
    }

    private fun endWalk(removeNotification: Boolean, text: String) {
        running = false
        handler.removeCallbacksAndMessages(null)
        if (removeNotification) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        } else {
            stopForeground(STOP_FOREGROUND_DETACH)
            postNotification(buildNotification(text, false))
        }
        stopSelf()
    }

    private fun postNotification(notification: Notification) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification)
    }

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Safe Walk", NotificationManager.IMPORTANCE_HIGH)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(text: String, ongoing: Boolean): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, SafeWalkActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Safe Walk")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        if (ongoing) {
            val safe = PendingIntent.getService(
                this, 2, Intent(this, SafeWalkService::class.java).setAction(ACTION_SAFE),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(0, "I'm safe", safe)
        }
        return builder.build()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        running = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_SAFE = "com.rua.emergencysos.IM_SAFE"
        const val EXTRA_MINUTES = "minutes"
        private const val CHANNEL_ID = "safe_walk"
        private const val NOTIFICATION_ID = 2001
        private const val GRACE_MS = 30_000L

        @Volatile
        var running = false

        @Volatile
        var endTimeMillis = 0L
    }
}

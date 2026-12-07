package com.rua.emergencysos.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.rua.emergencysos.R
import com.rua.emergencysos.ui.MainActivity
import com.rua.emergencysos.util.LocationHelper
import com.rua.emergencysos.util.Prefs

/**
 * Foreground service that performs the SOS work: fetch location, send an SMS to every saved
 * contact and store the result. If "live tracking" is on it keeps sending location updates
 * every 2 minutes (5 times) until finished or stopped from the notification.
 * Running as a foreground service tells the OS this is important work.
 */
class SosService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var updatesLeft = 0

    private val liveRunnable = object : Runnable {
        override fun run() {
            LocationHelper.getLocation(this@SosService, 15_000L) { location ->
                SosSender.sendLiveUpdate(this@SosService, location)
                updatesLeft--
                if (updatesLeft > 0) {
                    updateNotification("Live tracking: $updatesLeft update(s) left", ongoing = true, showStop = true)
                    handler.postDelayed(this, LIVE_INTERVAL_MS)
                } else {
                    finishWork("Live tracking finished")
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            handler.removeCallbacksAndMessages(null)
            stopForeground(STOP_FOREGROUND_REMOVE)
            getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
            stopSelf()
            return START_NOT_STICKY
        }

        createChannel()
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID,
            buildNotification("Sending SOS alert...", ongoing = true, showStop = false), type
        )

        LocationHelper.getLocation(this) { location -> onFirstLocation(location) }
        return START_NOT_STICKY
    }

    private fun onFirstLocation(location: Location?) {
        val sent = SosSender.sendFullAlert(this, location)
        val resultText = if (sent > 0) "SOS alert sent to $sent contact(s)" else "SOS alert could not be sent"
        Toast.makeText(this, resultText, Toast.LENGTH_LONG).show()

        if (sent > 0 && Prefs(this).liveTracking) {
            updatesLeft = LIVE_UPDATES
            updateNotification("$resultText. Live tracking on.", ongoing = true, showStop = true)
            handler.postDelayed(liveRunnable, LIVE_INTERVAL_MS)
        } else {
            finishWork(resultText)
        }
    }

    private fun finishWork(text: String) {
        handler.removeCallbacksAndMessages(null)
        stopForeground(STOP_FOREGROUND_DETACH)
        updateNotification(text, ongoing = false, showStop = false)
        stopSelf()
    }

    private fun updateNotification(text: String, ongoing: Boolean, showStop: Boolean) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(text, ongoing, showStop))
    }

    private fun createChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "SOS alerts", NotificationManager.IMPORTANCE_HIGH)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(text: String, ongoing: Boolean, showStop: Boolean): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setContentIntent(openApp)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        if (showStop) {
            val stopIntent = PendingIntent.getService(
                this, 1, Intent(this, SosService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(0, "Stop tracking", stopIntent)
        }
        return builder.build()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.rua.emergencysos.STOP_TRACKING"
        private const val CHANNEL_ID = "sos_alerts"
        private const val NOTIFICATION_ID = 1001
        private const val LIVE_UPDATES = 5
        private const val LIVE_INTERVAL_MS = 2 * 60 * 1000L
    }
}

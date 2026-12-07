package com.rua.emergencysos.util

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Handler
import android.os.Looper

/**
 * Loud siren (alarm audio stream at maximum volume) plus a strobing camera flash, using the
 * AudioManager, MediaPlayer and CameraManager system services. Useful to attract attention.
 */
object SirenController {

    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var cameraManager: CameraManager? = null
    private var cameraId: String? = null
    private var torchOn = false
    private var previousVolume = -1
    private var audioManager: AudioManager? = null

    var isRunning = false
        private set

    private val strobe = object : Runnable {
        override fun run() {
            val id = cameraId ?: return
            torchOn = !torchOn
            try {
                cameraManager?.setTorchMode(id, torchOn)
            } catch (e: Exception) {
                // flash busy or not available, ignore
            }
            handler.postDelayed(this, 250L)
        }
    }

    fun start(context: Context) {
        if (isRunning) return
        val app = context.applicationContext
        isRunning = true

        // 1) Sound
        try {
            val am = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audioManager = am
            previousVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
        } catch (e: Exception) {
            previousVolume = -1
        }
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            mp.setDataSource(app, uri)
            mp.isLooping = true
            mp.prepare()
            mp.start()
            player = mp
        } catch (e: Exception) {
            player?.release()
            player = null
        }

        // 2) Flash strobe (setTorchMode needs no camera permission)
        try {
            val cm = app.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cameraManager = cm
            cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId != null) handler.post(strobe)
        } catch (e: Exception) {
            cameraId = null
        }
    }

    fun stop() {
        if (!isRunning) return
        isRunning = false
        handler.removeCallbacksAndMessages(null)

        try {
            player?.stop()
        } catch (e: Exception) {
            // already stopped
        }
        player?.release()
        player = null

        try {
            val id = cameraId
            if (id != null) cameraManager?.setTorchMode(id, false)
        } catch (e: Exception) {
            // ignore
        }
        torchOn = false
        cameraId = null

        try {
            if (previousVolume >= 0) {
                audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, previousVolume, 0)
            }
        } catch (e: Exception) {
            // ignore
        }
    }
}

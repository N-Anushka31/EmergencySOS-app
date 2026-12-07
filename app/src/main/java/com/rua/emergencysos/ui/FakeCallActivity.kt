package com.rua.emergencysos.ui

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.rua.emergencysos.databinding.ActivityFakeCallBinding

/** A clearly simulated, local-only call screen to help the user exit an uncomfortable situation. */
class FakeCallActivity : AppCompatActivity() {
    private lateinit var binding: ActivityFakeCallBinding
    private val handler = Handler(Looper.getMainLooper())
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var started = false
    private val stopRunnable = Runnable { finishCall("The simulated call ended") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFakeCallBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()
        val caller = intent.getStringExtra(EXTRA_CALLER)?.takeIf { it.isNotBlank() } ?: "Home"
        val delay = intent.getLongExtra(EXTRA_DELAY, 0L)
        binding.tvCaller.text = caller
        binding.tvCallState.text = "SIMULATED INCOMING CALL"
        binding.btnAccept.setOnClickListener { finishCall("Simulated call accepted") }
        binding.btnDecline.setOnClickListener { finishCall("Simulated call declined") }
        if (delay <= 0L) startRinging() else {
            binding.tvCallState.text = "FAKE CALL SCHEDULED"
            handler.postDelayed({ if (!isFinishing) startRinging() }, delay)
        }
        handler.postDelayed(stopRunnable, delay + MAX_RING_TIME)
    }

    @Suppress("DEPRECATION")
    private fun startRinging() {
        if (isFinishing || started) return
        started = true
        binding.tvCallState.text = "Incoming call · Simulation"
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ringtone = RingtoneManager.getRingtone(this, uri)?.also { it.play() }
        } catch (_: Exception) { }
        try {
            vibrator = if (android.os.Build.VERSION.SDK_INT >= 31) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator)
            if (vibrator?.hasVibrator() == true) {
                val pattern = longArrayOf(0, 700, 500, 700)
                if (android.os.Build.VERSION.SDK_INT >= 26) vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                else vibrator?.vibrate(pattern, 0)
            }
        } catch (_: Exception) { }
    }

    private fun finishCall(message: String) {
        ringtone?.stop()
        vibrator?.cancel()
        handler.removeCallbacksAndMessages(null)
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onDestroy() {
        ringtone?.stop()
        vibrator?.cancel()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_CALLER = "caller"
        const val EXTRA_DELAY = "delay"
        private const val MAX_RING_TIME = 45_000L
    }
}

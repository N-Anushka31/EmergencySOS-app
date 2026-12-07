package com.rua.emergencysos.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.rua.emergencysos.data.DatabaseHelper
import com.rua.emergencysos.data.SosRecord
import com.rua.emergencysos.databinding.ActivityCountdownBinding
import com.rua.emergencysos.service.SosService
import com.rua.emergencysos.util.PermissionHelper
import com.rua.emergencysos.util.Prefs

/** 5-second safety countdown so that an accidental tap can be cancelled. */
class CountdownActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCountdownBinding
    private var timer: CountDownTimer? = null
    private var finished = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCountdownBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()

        binding.btnCancel.setOnClickListener { cancel() }
        binding.btnSendNow.setOnClickListener { sendNow() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = cancel()
        })

        timer = object : CountDownTimer(COUNTDOWN_MS, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                binding.tvCount.text = ((millisUntilFinished + 999) / 1000).toString()
            }

            override fun onFinish() = sendNow()
        }.start()
    }

    private fun cancel() {
        if (finished) return
        finished = true
        timer?.cancel()
        DatabaseHelper.getInstance(this).insertHistory(
            SosRecord(0, System.currentTimeMillis(), null, null, "Cancelled", 0)
        )
        Toast.makeText(this, "SOS cancelled", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun sendNow() {
        if (finished) return
        finished = true
        timer?.cancel()

        ContextCompat.startForegroundService(this, Intent(this, SosService::class.java))

        if (Prefs(this).callEmergency && PermissionHelper.has(this, Manifest.permission.CALL_PHONE)) {
            try {
                startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:112")))
            } catch (e: SecurityException) {
                Toast.makeText(this, "Could not place the call", Toast.LENGTH_SHORT).show()
            }
        }
        finish()
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }

    companion object {
        private const val COUNTDOWN_MS = 5000L
    }
}

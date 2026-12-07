package com.rua.emergencysos.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.rua.emergencysos.R
import com.rua.emergencysos.data.DatabaseHelper
import com.rua.emergencysos.databinding.ActivitySafeWalkBinding
import com.rua.emergencysos.service.SafeWalkService
import com.rua.emergencysos.util.PermissionHelper

class SafeWalkActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySafeWalkBinding
    private val handler = Handler(Looper.getMainLooper())
    private var pendingMinutes = 0

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            if (PermissionHelper.hasCore(this)) {
                startWalk(pendingMinutes)
            } else {
                Toast.makeText(this, "SMS and Location permissions are needed", Toast.LENGTH_LONG).show()
            }
        }

    private val ticker = object : Runnable {
        override fun run() {
            refreshStatus()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySafeWalkBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = getString(R.string.title_safe_walk)

        binding.btn1.setOnClickListener { binding.etMinutes.setText("1") }
        binding.btn15.setOnClickListener { binding.etMinutes.setText("15") }
        binding.btn30.setOnClickListener { binding.etMinutes.setText("30") }

        binding.btnWalk.setOnClickListener {
            if (SafeWalkService.running) stopWalk() else onStartPressed()
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun refreshStatus() {
        if (SafeWalkService.running) {
            val left = ((SafeWalkService.endTimeMillis - System.currentTimeMillis()) / 1000).coerceAtLeast(0)
            binding.tvWalkStatus.text = if (left > 0) {
                "Timer: %02d:%02d".format(left / 60, left % 60)
            } else {
                "Are you safe? SOS is about to be sent"
            }
            binding.btnWalk.text = getString(R.string.btn_stop_walk)
        } else {
            binding.tvWalkStatus.text = ""
            binding.btnWalk.text = getString(R.string.btn_start_walk)
        }
    }

    private fun onStartPressed() {
        val minutes = binding.etMinutes.text.toString().trim().toIntOrNull()
        if (minutes == null || minutes < 1 || minutes > 120) {
            binding.tilMinutes.error = "Enter a number from 1 to 120"
            return
        }
        binding.tilMinutes.error = null
        if (DatabaseHelper.getInstance(this).getContactCount() == 0) {
            Toast.makeText(this, "Add at least one emergency contact first", Toast.LENGTH_LONG).show()
            return
        }
        pendingMinutes = minutes
        val missing = PermissionHelper.missing(this, PermissionHelper.required(false))
        if (missing.isEmpty()) startWalk(minutes) else permissionLauncher.launch(missing)
    }

    private fun startWalk(minutes: Int) {
        val intent = Intent(this, SafeWalkService::class.java).putExtra(SafeWalkService.EXTRA_MINUTES, minutes)
        ContextCompat.startForegroundService(this, intent)
        // Mark as running right away so the screen updates without waiting for the service.
        SafeWalkService.endTimeMillis = System.currentTimeMillis() + minutes * 60_000L
        SafeWalkService.running = true
        Toast.makeText(this, "Safe Walk started for $minutes minute(s)", Toast.LENGTH_SHORT).show()
        refreshStatus()
    }

    private fun stopWalk() {
        startService(Intent(this, SafeWalkService::class.java).setAction(SafeWalkService.ACTION_SAFE))
        SafeWalkService.running = false
        Toast.makeText(this, "Glad you are safe. Timer stopped.", Toast.LENGTH_SHORT).show()
        refreshStatus()
    }
}

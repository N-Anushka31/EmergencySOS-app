package com.rua.emergencysos.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.rua.emergencysos.databinding.ActivitySettingsBinding
import com.rua.emergencysos.util.Prefs

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        prefs = Prefs(this)
        binding.etMessage.setText(prefs.message)
        binding.swCall.isChecked = prefs.callEmergency
        binding.swShake.isChecked = prefs.shakeEnabled
        binding.swLive.isChecked = prefs.liveTracking
        binding.etBlood.setText(prefs.bloodGroup)
        binding.etMedical.setText(prefs.medicalNote)

        binding.btnSave.setOnClickListener {
            val message = binding.etMessage.text.toString().trim()
            if (message.isEmpty()) {
                binding.tilMessage.error = "Message cannot be empty"
                return@setOnClickListener
            }
            binding.tilMessage.error = null
            prefs.message = message
            prefs.callEmergency = binding.swCall.isChecked
            prefs.shakeEnabled = binding.swShake.isChecked
            prefs.liveTracking = binding.swLive.isChecked
            prefs.bloodGroup = binding.etBlood.text.toString().trim()
            prefs.medicalNote = binding.etMedical.text.toString().trim()
            Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

package com.rua.emergencysos.ui

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import com.rua.emergencysos.data.DatabaseHelper
import com.rua.emergencysos.databinding.ActivityEmergencyCardBinding
import com.rua.emergencysos.util.Prefs

/** Builds an offline QR card. The user chooses what to encode and nothing is uploaded. */
class EmergencyCardActivity : AppCompatActivity() {
    private lateinit var binding: ActivityEmergencyCardBinding
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmergencyCardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = "Emergency QR Card"
        prefs = Prefs(this)
        binding.etBlood.setText(prefs.bloodGroup)
        binding.etMedical.setText(prefs.medicalNote)
        binding.btnGenerate.setOnClickListener { generateCard() }
        generateCard()
    }

    private fun generateCard() {
        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val blood = binding.etBlood.text?.toString()?.trim().orEmpty()
        val medical = binding.etMedical.text?.toString()?.trim().orEmpty()
        val contacts = DatabaseHelper.getInstance(this).getAllContacts()
        val payload = buildString {
            appendLine("EMERGENCY MEDICAL CARD")
            appendLine("Name: ${name.ifBlank { "Not provided" }}")
            appendLine("Blood group: ${blood.ifBlank { "Not provided" }}")
            appendLine("Medical notes: ${medical.ifBlank { "Not provided" }}")
            appendLine("Emergency contacts:")
            if (contacts.isEmpty()) appendLine("No contacts saved")
            contacts.forEach { appendLine("${it.name}: ${it.phone}") }
            append("Generated offline by EmergencySOS")
        }
        try {
            val matrix: BitMatrix = MultiFormatWriter().encode(payload, BarcodeFormat.QR_CODE, 900, 900)
            val bitmap = Bitmap.createBitmap(900, 900, Bitmap.Config.RGB_565)
            for (x in 0 until 900) for (y in 0 until 900) {
                bitmap.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
            }
            binding.ivQr.setImageBitmap(bitmap)
            binding.tvQrStatus.text = "QR generated on this device · ${contacts.size} emergency contact(s) included"
        } catch (_: Exception) {
            Toast.makeText(this, "Could not generate QR card", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }
}

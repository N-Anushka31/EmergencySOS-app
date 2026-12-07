package com.rua.emergencysos.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.rua.emergencysos.R
import com.rua.emergencysos.data.DatabaseHelper
import com.rua.emergencysos.databinding.ActivityMainBinding
import com.rua.emergencysos.util.LocationHelper
import com.rua.emergencysos.util.PermissionHelper
import com.rua.emergencysos.util.Prefs
import com.rua.emergencysos.util.ShakeDetector
import com.rua.emergencysos.util.SirenController

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var db: DatabaseHelper
    private lateinit var prefs: Prefs

    private var sensorManager: SensorManager? = null
    private var shakeDetector: ShakeDetector? = null

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            if (PermissionHelper.hasCore(this)) {
                checkLocationAndStart()
            } else {
                showPermissionDeniedDialog()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.hide()

        db = DatabaseHelper.getInstance(this)
        prefs = Prefs(this)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        shakeDetector = ShakeDetector { runOnUiThread { onSosPressed() } }

        binding.btnSos.setOnClickListener { onSosPressed() }
        binding.btnContacts.setOnClickListener { startActivity(Intent(this, ContactsActivity::class.java)) }
        binding.btnHistory.setOnClickListener { startActivity(Intent(this, HistoryActivity::class.java)) }
        binding.btnSettings.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }
        binding.btnWalk.setOnClickListener { startActivity(Intent(this, SafeWalkActivity::class.java)) }
        binding.btnHelp.setOnClickListener { showNearbyHelpDialog() }
        binding.btnSiren.setOnClickListener { toggleSiren() }
        binding.btnFakeCall.setOnClickListener { showFakeCallSetup() }
        binding.btnEmergencyCard.setOnClickListener {
            startActivity(Intent(this, EmergencyCardActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        binding.tvStatus.text = getString(
            R.string.status_contacts, db.getContactCount(), ContactsActivity.MAX_CONTACTS
        )
        updateSirenButton()
        if (prefs.shakeEnabled) {
            val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (accelerometer != null) {
                sensorManager?.registerListener(
                    shakeDetector, accelerometer, SensorManager.SENSOR_DELAY_UI
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(shakeDetector)
    }

    override fun onDestroy() {
        if (isFinishing) SirenController.stop()
        super.onDestroy()
    }

    private fun showFakeCallSetup() {
        val nameInput = android.widget.EditText(this).apply {
            hint = "Caller name (e.g. Mom, Friend, Office)"
            setSingleLine(true)
            setText("Home")
            setPadding(48, 24, 48, 24)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle("Set up a discreet exit")
            .setMessage("Choose a caller name. This creates a simulated call on this phone; it does not place a real call.")
            .setView(nameInput)
            .setPositiveButton("Choose timing") { _, _ ->
                val caller = nameInput.text.toString().trim().ifBlank { "Home" }
                val delays = arrayOf("Ring now", "In 30 seconds", "In 1 minute", "In 5 minutes")
                val delayValues = longArrayOf(0L, 30_000L, 60_000L, 300_000L)
                MaterialAlertDialogBuilder(this)
                    .setTitle("When should it ring?")
                    .setItems(delays) { _, which ->
                        startActivity(Intent(this, FakeCallActivity::class.java).apply {
                            putExtra(FakeCallActivity.EXTRA_CALLER, caller)
                            putExtra(FakeCallActivity.EXTRA_DELAY, delayValues[which])
                        })
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toggleSiren() {
        if (SirenController.isRunning) SirenController.stop() else SirenController.start(this)
        updateSirenButton()
    }

    private fun updateSirenButton() {
        binding.btnSiren.text =
            getString(if (SirenController.isRunning) R.string.btn_siren_stop else R.string.btn_siren)
    }

    /** Quick shortcuts to nearby help (maps search) and national helpline numbers (dialer). */
    private fun showNearbyHelpDialog() {
        val items = arrayOf(
            "Nearest police station",
            "Nearest hospital",
            "Nearest pharmacy",
            "Call Police (100)",
            "Call Ambulance (108)",
            "Call Women Helpline (1091)"
        )
        MaterialAlertDialogBuilder(this)
            .setTitle("Nearby help")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> openMapSearch("police station near me")
                    1 -> openMapSearch("hospital near me")
                    2 -> openMapSearch("pharmacy near me")
                    3 -> openDialer("100")
                    4 -> openDialer("108")
                    5 -> openDialer("1091")
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun openMapSearch(query: String) {
        val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(query))
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No app found to open maps", Toast.LENGTH_SHORT).show()
        }
    }

    /** ACTION_DIAL only opens the dialer, so it needs no call permission. */
    private fun openDialer(number: String) {
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No dialer found", Toast.LENGTH_SHORT).show()
        }
    }

    private fun onSosPressed() {
        if (db.getContactCount() == 0) {
            Snackbar.make(binding.root, "Add at least one emergency contact first", Snackbar.LENGTH_LONG)
                .setAction("Add") { startActivity(Intent(this, ContactsActivity::class.java)) }
                .show()
            return
        }
        val missing = PermissionHelper.missing(this, PermissionHelper.required(prefs.callEmergency))
        if (missing.isEmpty()) {
            checkLocationAndStart()
        } else {
            permissionLauncher.launch(missing)
        }
    }

    private fun checkLocationAndStart() {
        if (LocationHelper.isLocationEnabled(this)) {
            startCountdown()
        } else {
            MaterialAlertDialogBuilder(this)
                .setTitle("Location is turned off")
                .setMessage("Turn on location so your contacts can see where you are.")
                .setPositiveButton("Turn on") { _, _ ->
                    startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }
                .setNegativeButton("Send without location") { _, _ -> startCountdown() }
                .show()
        }
    }

    private fun startCountdown() {
        startActivity(Intent(this, CountdownActivity::class.java))
    }

    private fun showPermissionDeniedDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Permissions needed")
            .setMessage(
                "The app needs SMS permission to send the alert and Location permission " +
                    "to share where you are. Please allow them in app settings."
            )
            .setPositiveButton("Open settings") { _, _ ->
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                )
            }
            .setNegativeButton("Not now", null)
            .show()
    }
}

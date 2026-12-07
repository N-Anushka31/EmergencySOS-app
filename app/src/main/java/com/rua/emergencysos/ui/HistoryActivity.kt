package com.rua.emergencysos.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.rua.emergencysos.data.DatabaseHelper
import com.rua.emergencysos.data.SosRecord
import com.rua.emergencysos.databinding.ActivityHistoryBinding

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var db: DatabaseHelper
    private lateinit var adapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        db = DatabaseHelper.getInstance(this)
        adapter = HistoryAdapter { openMap(it) }
        binding.rvHistory.layoutManager = LinearLayoutManager(this)
        binding.rvHistory.adapter = adapter

        binding.btnClear.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Clear history?")
                .setMessage("All past alert records will be deleted.")
                .setPositiveButton("Clear") { _, _ ->
                    db.clearHistory()
                    refresh()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun refresh() {
        val list = db.getAllHistory()
        adapter.submit(list)
        binding.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        binding.btnClear.isEnabled = list.isNotEmpty()
    }

    private fun openMap(record: SosRecord) {
        val lat = record.latitude
        val lng = record.longitude
        if (lat == null || lng == null) return
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=$lat,$lng"))
            )
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "No app found to open the map", Toast.LENGTH_SHORT).show()
        }
    }
}

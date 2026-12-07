package com.rua.emergencysos.ui

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.rua.emergencysos.data.SosRecord
import com.rua.emergencysos.databinding.ItemHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter(
    private val onClick: (SosRecord) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.VH>() {

    private var items: List<SosRecord> = emptyList()
    private val format = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<SosRecord>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = items[position]
        val b = holder.binding
        b.tvStatus.text = r.status
        b.tvStatus.setTextColor(
            when (r.status) {
                "Sent" -> Color.parseColor("#2E7D32")
                "Cancelled" -> Color.parseColor("#616161")
                else -> Color.parseColor("#D32F2F")
            }
        )
        b.tvTime.text = format.format(Date(r.timestamp))
        val locationText = if (r.latitude != null && r.longitude != null) {
            "Location: %.5f, %.5f (tap to open map)".format(Locale.US, r.latitude, r.longitude)
        } else {
            "Location not available"
        }
        b.tvDetails.text = "Recipients: ${r.recipients}  |  $locationText"
        b.root.setOnClickListener { onClick(r) }
    }

    override fun getItemCount(): Int = items.size
}

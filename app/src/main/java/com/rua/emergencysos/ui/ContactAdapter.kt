package com.rua.emergencysos.ui

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.rua.emergencysos.data.Contact
import com.rua.emergencysos.databinding.ItemContactBinding

class ContactAdapter(
    private val onEdit: (Contact) -> Unit,
    private val onDelete: (Contact) -> Unit
) : RecyclerView.Adapter<ContactAdapter.VH>() {

    private var items: List<Contact> = emptyList()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(list: List<Contact>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(val binding: ItemContactBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemContactBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val contact = items[position]
        holder.binding.tvName.text = contact.name
        holder.binding.tvPhone.text = contact.phone
        holder.binding.btnEdit.setOnClickListener { onEdit(contact) }
        holder.binding.btnDelete.setOnClickListener { onDelete(contact) }
    }

    override fun getItemCount(): Int = items.size
}

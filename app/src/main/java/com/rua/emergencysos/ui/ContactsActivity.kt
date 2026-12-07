package com.rua.emergencysos.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.rua.emergencysos.data.Contact
import com.rua.emergencysos.data.DatabaseHelper
import com.rua.emergencysos.databinding.ActivityContactsBinding
import com.rua.emergencysos.databinding.DialogContactBinding

class ContactsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityContactsBinding
    private lateinit var db: DatabaseHelper
    private lateinit var adapter: ContactAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityContactsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        db = DatabaseHelper.getInstance(this)
        adapter = ContactAdapter(
            onEdit = { showContactDialog(it) },
            onDelete = { confirmDelete(it) }
        )
        binding.rvContacts.layoutManager = LinearLayoutManager(this)
        binding.rvContacts.adapter = adapter

        binding.btnAdd.setOnClickListener {
            if (db.getContactCount() >= MAX_CONTACTS) {
                Toast.makeText(this, "You can save up to $MAX_CONTACTS contacts", Toast.LENGTH_SHORT).show()
            } else {
                showContactDialog(null)
            }
        }
        refresh()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun refresh() {
        val list = db.getAllContacts()
        adapter.submit(list)
        binding.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        binding.tvCountInfo.text = "${list.size} of $MAX_CONTACTS contacts saved"
    }

    private fun showContactDialog(existing: Contact?) {
        val dialogBinding = DialogContactBinding.inflate(layoutInflater)
        existing?.let {
            dialogBinding.etName.setText(it.name)
            dialogBinding.etPhone.setText(it.phone)
        }

        val dialog: AlertDialog = MaterialAlertDialogBuilder(this)
            .setTitle(if (existing == null) "Add contact" else "Edit contact")
            .setView(dialogBinding.root)
            .setPositiveButton("Save", null)
            .setNegativeButton("Cancel", null)
            .create()

        // Override the click so the dialog stays open when validation fails.
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = dialogBinding.etName.text.toString().trim()
                val phone = dialogBinding.etPhone.text.toString().replace(Regex("[\\s-]"), "")

                dialogBinding.tilName.error = null
                dialogBinding.tilPhone.error = null

                if (name.length < 2) {
                    dialogBinding.tilName.error = "Enter a name (at least 2 letters)"
                    return@setOnClickListener
                }
                if (!PHONE_REGEX.matches(phone)) {
                    dialogBinding.tilPhone.error = "Enter a valid number, 10 to 13 digits"
                    return@setOnClickListener
                }

                val ok = if (existing == null) {
                    db.insertContact(name, phone) != -1L
                } else {
                    db.updateContact(Contact(existing.id, name, phone)) > 0
                }
                if (!ok) {
                    dialogBinding.tilPhone.error = "This number is already saved"
                    return@setOnClickListener
                }
                dialog.dismiss()
                refresh()
            }
        }
        dialog.show()
    }

    private fun confirmDelete(contact: Contact) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete contact?")
            .setMessage("${contact.name} will no longer receive your SOS alerts.")
            .setPositiveButton("Delete") { _, _ ->
                db.deleteContact(contact.id)
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    companion object {
        const val MAX_CONTACTS = 5
        private val PHONE_REGEX = Regex("^\\+?[0-9]{10,13}$")
    }
}

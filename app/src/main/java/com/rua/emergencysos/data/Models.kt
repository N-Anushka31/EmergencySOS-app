package com.rua.emergencysos.data

/** A trusted person who receives the SOS message. */
data class Contact(val id: Long, val name: String, val phone: String)

/** One row of the alert history (sent, failed or cancelled). */
data class SosRecord(
    val id: Long,
    val timestamp: Long,
    val latitude: Double?,
    val longitude: Double?,
    val status: String,
    val recipients: Int
)

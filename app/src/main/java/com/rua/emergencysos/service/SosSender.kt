package com.rua.emergencysos.service

import android.content.Context
import android.location.Location
import android.os.BatteryManager
import android.os.Build
import android.telephony.SmsManager
import com.rua.emergencysos.data.DatabaseHelper
import com.rua.emergencysos.data.SosRecord
import com.rua.emergencysos.util.Prefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Builds the SOS text and sends it to every saved contact through the SMS system service. */
object SosSender {

    private fun now(): String =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

    private fun mapLink(location: Location): String =
        "https://maps.google.com/?q=${location.latitude},${location.longitude}"

    /** Battery percentage from the BatteryManager system service, or -1 if unknown. */
    fun batteryPercent(context: Context): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return if (level in 0..100) level else -1
    }

    fun buildFullMessage(context: Context, location: Location?): String {
        val prefs = Prefs(context)
        val sb = StringBuilder(prefs.message)
        if (location != null) {
            sb.append("\nMy location: ").append(mapLink(location))
        } else {
            sb.append("\n(Location unavailable)")
        }
        sb.append("\nTime: ").append(now())
        val battery = batteryPercent(context)
        if (battery >= 0) sb.append("\nPhone battery: ").append(battery).append("%")
        if (prefs.bloodGroup.isNotBlank()) sb.append("\nBlood group: ").append(prefs.bloodGroup)
        if (prefs.medicalNote.isNotBlank()) sb.append("\nMedical note: ").append(prefs.medicalNote)
        return sb.toString()
    }

    fun buildLiveMessage(context: Context, location: Location?): String {
        val sb = StringBuilder("LIVE UPDATE: ")
        if (location != null) sb.append(mapLink(location)) else sb.append("location unavailable")
        sb.append("\nTime: ").append(now())
        val battery = batteryPercent(context)
        if (battery >= 0) sb.append("\nBattery: ").append(battery).append("%")
        return sb.toString()
    }

    /** Sends [body] to all contacts. Returns how many contacts the SMS was handed over for. */
    fun sendToAll(context: Context, body: String): Int {
        val contacts = DatabaseHelper.getInstance(context).getAllContacts()
        if (contacts.isEmpty()) return 0
        val sms = if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
        var sent = 0
        for (contact in contacts) {
            try {
                val parts = sms.divideMessage(body)
                sms.sendMultipartTextMessage(contact.phone, null, parts, null, null)
                sent++
            } catch (e: Exception) {
                // SecurityException (no permission) or IllegalArgumentException (bad number)
            }
        }
        return sent
    }

    /** First alert: send the full message and store the result in the history table. */
    fun sendFullAlert(context: Context, location: Location?): Int {
        val db = DatabaseHelper.getInstance(context)
        val total = db.getContactCount()
        val sent = sendToAll(context, buildFullMessage(context, location))
        val status = when {
            total == 0 || sent == 0 -> "Failed"
            sent < total -> "Partially sent"
            else -> "Sent"
        }
        db.insertHistory(
            SosRecord(0, System.currentTimeMillis(), location?.latitude, location?.longitude, status, sent)
        )
        return sent
    }

    fun sendLiveUpdate(context: Context, location: Location?): Int =
        sendToAll(context, buildLiveMessage(context, location))
}

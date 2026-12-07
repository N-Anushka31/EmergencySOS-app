package com.rua.emergencysos.util

import android.content.Context

/** Small settings store (SharedPreferences = a private XML file inside the app's storage). */
class Prefs(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("sos_prefs", Context.MODE_PRIVATE)

    var message: String
        get() = sp.getString(KEY_MESSAGE, DEFAULT_MESSAGE) ?: DEFAULT_MESSAGE
        set(value) = sp.edit().putString(KEY_MESSAGE, value).apply()

    var callEmergency: Boolean
        get() = sp.getBoolean(KEY_CALL, false)
        set(value) = sp.edit().putBoolean(KEY_CALL, value).apply()

    var shakeEnabled: Boolean
        get() = sp.getBoolean(KEY_SHAKE, false)
        set(value) = sp.edit().putBoolean(KEY_SHAKE, value).apply()

    /** After the first alert, keep sending location updates for 10 minutes. */
    var liveTracking: Boolean
        get() = sp.getBoolean(KEY_LIVE, true)
        set(value) = sp.edit().putBoolean(KEY_LIVE, value).apply()

    /** Medical ID: shared with contacts inside the SOS message. */
    var bloodGroup: String
        get() = sp.getString(KEY_BLOOD, "") ?: ""
        set(value) = sp.edit().putString(KEY_BLOOD, value).apply()

    var medicalNote: String
        get() = sp.getString(KEY_MEDICAL, "") ?: ""
        set(value) = sp.edit().putString(KEY_MEDICAL, value).apply()

    companion object {
        const val DEFAULT_MESSAGE = "EMERGENCY! I need help. Please contact me immediately."
        private const val KEY_MESSAGE = "message"
        private const val KEY_CALL = "call_emergency"
        private const val KEY_SHAKE = "shake_enabled"
        private const val KEY_LIVE = "live_tracking"
        private const val KEY_BLOOD = "blood_group"
        private const val KEY_MEDICAL = "medical_note"
    }
}

package com.rua.emergencysos.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.location.LocationManagerCompat

/** Gets the phone's position from Android's LocationManager system service. */
object LocationHelper {

    private const val FRESH_MS = 2 * 60 * 1000L

    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return LocationManagerCompat.isLocationEnabled(lm)
    }

    /**
     * Calls [callback] once, on the main thread, with the best location found
     * (or null if none could be found within [timeoutMs]).
     */
    @SuppressLint("MissingPermission")
    fun getLocation(context: Context, timeoutMs: Long = 10_000L, callback: (Location?) -> Unit) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val handler = Handler(Looper.getMainLooper())
        var finished = false

        fun finish(loc: Location?) {
            if (finished) return
            finished = true
            handler.removeCallbacksAndMessages(null)
            callback(loc)
        }

        val last: Location? = try {
            lm.getProviders(true)
                .mapNotNull { lm.getLastKnownLocation(it) }
                .maxByOrNull { it.time }
        } catch (e: SecurityException) {
            null
        }

        // A recent position is good enough, no need to wait for a new fix.
        if (last != null && System.currentTimeMillis() - last.time < FRESH_MS) {
            finish(last)
            return
        }

        val provider = when {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }
        if (provider == null) {
            finish(last)
            return
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                lm.removeUpdates(this)
                finish(location)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }

        try {
            lm.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
            // Give up waiting after the timeout and fall back to the last known position.
            handler.postDelayed({
                lm.removeUpdates(listener)
                finish(last)
            }, timeoutMs)
        } catch (e: SecurityException) {
            finish(last)
        }
    }
}

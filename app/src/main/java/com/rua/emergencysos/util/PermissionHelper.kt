package com.rua.emergencysos.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/** Helper around Android's runtime permission system. */
object PermissionHelper {

    fun has(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun hasLocation(context: Context): Boolean =
        has(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            has(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    /** SMS and location are essential for an SOS alert. */
    fun hasCore(context: Context): Boolean =
        has(context, Manifest.permission.SEND_SMS) && hasLocation(context)

    fun required(needCall: Boolean): Array<String> {
        val list = mutableListOf(
            Manifest.permission.SEND_SMS,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (needCall) list.add(Manifest.permission.CALL_PHONE)
        if (Build.VERSION.SDK_INT >= 33) list.add(Manifest.permission.POST_NOTIFICATIONS)
        return list.toTypedArray()
    }

    fun missing(context: Context, permissions: Array<String>): Array<String> =
        permissions.filter { !has(context, it) }.toTypedArray()
}

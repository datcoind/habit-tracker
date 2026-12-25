package com.example.base.ui.base.extension

import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment

fun Fragment.requestPermission(
    permissions: List<String>,
    onGranted: () -> Unit,
    onDenied: (Array<String>) -> Unit = {}
) {
    val launcher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val denied = results.filterValues { !it }.keys.toTypedArray()
        if (denied.isEmpty()) {
            onGranted()
        } else {
            onDenied(denied)
        }
    }

    launcher.launch(permissions.toTypedArray())
}

fun ComponentActivity.requestPermission(
    permissions: List<String>,
    onGranted: () -> Unit = {},
    onDenied: (Array<String>) -> Unit = {}
) {
    val launcher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val denied = results.filterValues { !it }.keys.toTypedArray()
        if (denied.isEmpty()) {
            onGranted()
        } else {
            onDenied(denied)
        }
    }

    launcher.launch(permissions.toTypedArray())
}

fun Context.hasPermissions(vararg permissions: String): Boolean {
    return permissions.all { permission ->
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }
}

fun Context.hasPermissions(permissions: List<String>): Boolean {
    return permissions.all { permission ->
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }
}
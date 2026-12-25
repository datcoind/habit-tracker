package com.example.base.utils

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.DisplayMetrics
import android.util.TypedValue
import android.view.View
import androidx.core.net.toUri
import com.example.base.ui.base.storage.PRIVACY_POLICY_URL
import com.example.base.ui.base.storage.TERM_OF_SERVICE_URL

fun Context.dp2Px(dp: Float): Int {
    return (dp * resources.displayMetrics.density + 0.5f).toInt()
}

fun View.dp2Px(dp: Float): Int {
    return (dp * resources.displayMetrics.density + 0.5f).toInt()
}

fun Context.px2Dp(px: Int): Float {
    return px / (resources.displayMetrics.densityDpi.toFloat() / DisplayMetrics.DENSITY_DEFAULT)
}

fun Context.sp2Px(sp: Float): Int {
    return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)
        .toInt()
}

fun Context.goToPolicy() {
    openUrl(PRIVACY_POLICY_URL)
}

fun Context.goToTermOfService() {
    openUrl(TERM_OF_SERVICE_URL)
}

fun dpToPx(dp: Int, context: Context): Int {
    return (dp * context.resources.displayMetrics.density).toInt()
}

private fun Context.openUrl(url: String) {
    try {
        startActivity(
            Intent(
                Intent.ACTION_VIEW, url.toUri()
            )
        )
    } catch (_: Exception) {

    }
}

fun Context.isNetworkAvailable(): Boolean {
    val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    // Lấy mạng đang hoạt động (Active Network)
    val network = connectivityManager.activeNetwork ?: return false

    // Lấy các khả năng của mạng đó (Capabilities)
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false

    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && // Có khả năng truy cập internet
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) && // Kết nối đã được hệ thống xác thực là có internet thật
            (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||        // Qua Wifi
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||    // Qua Mobile Data
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||    // Qua cáp LAN
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN))           // Qua VPN
}
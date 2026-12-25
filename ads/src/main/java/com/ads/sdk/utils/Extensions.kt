package com.ads.sdk.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities


fun Context.isNetworkAvailable(): Boolean {
    val connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false

    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && // Có khả năng truy cập internet
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) && // Kết nối đã được hệ thống xác thực là có internet thật
            (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||        // Qua Wifi
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||    // Qua Mobile Data
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||    // Qua cáp LAN
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN))           // Qua VPN
}
package com.abdelhak.haktv

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class NetQualityInfo(val label: String, val recommendedQuality: String, val pingMs: Int, val level: Int) // 2=good,1=mid,0=weak

object NetworkQualityHelper {
    suspend fun measure(ctx: Context): NetQualityInfo = withContext(Dispatchers.IO) {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val net = cm?.activeNetwork
        val caps = cm?.getNetworkCapabilities(net)
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (!hasInternet) {
            return@withContext NetQualityInfo("غير متصل", "بدون شبكة", -1, 0)
        }
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val start = System.currentTimeMillis()
        val ping = try {
            val conn = (URL("https://www.google.com/generate_204").openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 3500
                readTimeout = 3500
            }
            conn.responseCode
            conn.disconnect()
            (System.currentTimeMillis() - start).toInt().coerceAtLeast(1)
        } catch (_: Exception) { -1 }

        val typeTxt = if (isWifi) "Wi-Fi" else "بيانات"
        when {
            ping in 1..250 -> NetQualityInfo("$typeTxt ممتاز", "1080p / 720p", ping, 2)
            ping in 251..650 -> NetQualityInfo("$typeTxt متوسط", "720p / 480p", ping, 1)
            ping > 650 -> NetQualityInfo("$typeTxt ضعيف", "360p / 240p", ping, 0)
            else -> NetQualityInfo("$typeTxt محدود", "360p", -1, 0)
        }
    }
}

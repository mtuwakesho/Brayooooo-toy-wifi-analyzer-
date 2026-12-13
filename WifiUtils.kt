package com.example.wifihelper.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat

data class SignalSnapshot(
    val connected: Boolean,
    val ssid: String,
    val rssi: Int,
    val percent: Int,
    val linkSpeedMbps: Int,
    val frequencyMhz: Int,
    val band: String,
    val channel: Int,
)

data class AccessPoint(
    val ssid: String,
    val frequencyMhz: Int,
    val level: Int,
    val channel: Int,
)

object WifiUtils {

    val DISCONNECTED = SignalSnapshot(
        connected = false,
        ssid = "",
        rssi = -127,
        percent = 0,
        linkSpeedMbps = 0,
        frequencyMhz = 0,
        band = "-",
        channel = -1,
    )

    fun manager(context: Context): WifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** -100 dBm or worse = 0%, -50 dBm or better = 100%. */
    fun rssiToPercent(rssi: Int): Int = ((rssi + 100) * 2).coerceIn(0, 100)

    fun channelFor(freqMhz: Int): Int = when {
        freqMhz == 2484 -> 14
        freqMhz in 2412..2472 -> (freqMhz - 2407) / 5
        freqMhz in 5160..5885 -> (freqMhz - 5000) / 5
        freqMhz in 5955..7115 -> (freqMhz - 5950) / 5
        else -> -1
    }

    fun bandFor(freqMhz: Int): String = when {
        freqMhz <= 0 -> "-"
        freqMhz < 3000 -> "2.4 GHz"
        freqMhz < 5925 -> "5 GHz"
        else -> "6 GHz"
    }

    @Suppress("DEPRECATION")
    fun snapshot(context: Context): SignalSnapshot {
        val wm = manager(context)
        val info = try {
            wm.connectionInfo
        } catch (e: SecurityException) {
            null
        }
        if (!wm.isWifiEnabled || info == null || info.rssi <= -127 || info.frequency <= 0) {
            return DISCONNECTED
        }
        val rawSsid = info.ssid.orEmpty().trim('"')
        val ssid = if (rawSsid.isBlank() || rawSsid == "<unknown ssid>") {
            "Hidden (needs location permission)"
        } else {
            rawSsid
        }
        return SignalSnapshot(
            connected = true,
            ssid = ssid,
            rssi = info.rssi,
            percent = rssiToPercent(info.rssi),
            linkSpeedMbps = info.linkSpeed,
            frequencyMhz = info.frequency,
            band = bandFor(info.frequency),
            channel = channelFor(info.frequency),
        )
    }

    /** Router (gateway) IPv4 address from DhcpInfo, or null when not on Wi-Fi. */
    @Suppress("DEPRECATION")
    fun gatewayIp(context: Context): String? {
        val g = try {
            manager(context).dhcpInfo?.gateway ?: 0
        } catch (e: SecurityException) {
            0
        }
        if (g == 0) return null
        return "${g and 0xff}.${(g shr 8) and 0xff}.${(g shr 16) and 0xff}.${(g shr 24) and 0xff}"
    }

    /** Latest cached scan results, or null when the location permission is missing. */
    @Suppress("DEPRECATION")
    fun readScan(context: Context): List<AccessPoint>? {
        if (!hasLocationPermission(context)) return null
        return try {
            manager(context).scanResults
                .map {
                    AccessPoint(
                        ssid = it.SSID.orEmpty(),
                        frequencyMhz = it.frequency,
                        level = it.level,
                        channel = channelFor(it.frequency),
                    )
                }
                .filter { it.channel > 0 }
        } catch (e: SecurityException) {
            null
        }
    }
}

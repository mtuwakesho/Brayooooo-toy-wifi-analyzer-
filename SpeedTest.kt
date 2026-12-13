package com.example.wifihelper.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object SpeedTest {

    private const val DOWNLOAD_URL = "https://speed.cloudflare.com/__down?bytes=25000000"

    private fun mbps(bytes: Long, nanos: Long): Double =
        if (nanos <= 0L) 0.0 else bytes * 8.0 / (nanos / 1e9) / 1e6

    /**
     * Streams the test file and returns the average download speed in Mbit/s.
     * Stops after [maxMillis] so slow connections do not download for ages.
     * [onProgress] receives (current Mbit/s, megabytes downloaded so far).
     */
    suspend fun download(
        maxMillis: Long = 12_000L,
        onProgress: (Double, Double) -> Unit,
    ): Double = withContext(Dispatchers.IO) {
        val conn = URL(DOWNLOAD_URL).openConnection() as HttpURLConnection
        conn.connectTimeout = 8_000
        conn.readTimeout = 8_000
        conn.useCaches = false
        try {
            conn.inputStream.use { input ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                val start = System.nanoTime()
                var lastReport = start
                while (true) {
                    ensureActive()
                    val n = input.read(buffer)
                    if (n < 0) break
                    total += n
                    val now = System.nanoTime()
                    if (now - lastReport >= 200_000_000L) {
                        onProgress(mbps(total, now - start), total / 1_000_000.0)
                        lastReport = now
                    }
                    if ((now - start) / 1_000_000L >= maxMillis) break
                }
                mbps(total, System.nanoTime() - start)
            }
        } finally {
            conn.disconnect()
        }
    }
}

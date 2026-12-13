package com.example.wifihelper.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs

data class PingResult(
    val label: String,
    val host: String,
    val planned: Int,
    /** One entry per probe so far: round-trip time in ms, or null if it timed out. */
    val series: List<Double?>,
) {
    private val ok: List<Double> get() = series.filterNotNull()

    val sent: Int get() = series.size
    val received: Int get() = ok.size
    val finished: Boolean get() = series.size >= planned

    val avg: Double? get() = ok.takeIf { it.isNotEmpty() }?.average()
    val min: Double? get() = ok.minOrNull()
    val max: Double? get() = ok.maxOrNull()

    /** Mean absolute difference between consecutive successful probes. */
    val jitter: Double?
        get() = if (ok.size < 2) null else ok.zipWithNext { a, b -> abs(b - a) }.average()

    val lossPercent: Double
        get() = if (series.isEmpty()) 0.0 else (series.size - ok.size) * 100.0 / series.size
}

object PingEngine {

    const val PROBES = 10
    const val TIMEOUT_MS = 2000

    /**
     * Times a TCP handshake. This works on every Android phone without root.
     * A "connection refused" reply still proves the host answered, so it counts as a valid round trip.
     */
    suspend fun tcpProbe(host: String, port: Int, timeoutMs: Int): Double? =
        withContext(Dispatchers.IO) {
            val socket = Socket()
            val start = System.nanoTime()
            try {
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                (System.nanoTime() - start) / 1_000_000.0
            } catch (e: ConnectException) {
                if (e.message?.contains("refused", ignoreCase = true) == true) {
                    (System.nanoTime() - start) / 1_000_000.0
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            } finally {
                try {
                    socket.close()
                } catch (ignored: Exception) {
                    // nothing to do
                }
            }
        }

    suspend fun run(
        label: String,
        host: String,
        port: Int,
        probes: Int = PROBES,
        timeoutMs: Int = TIMEOUT_MS,
        onUpdate: (PingResult) -> Unit,
    ): PingResult {
        val series = ArrayList<Double?>()
        repeat(probes) {
            currentCoroutineContext().ensureActive()
            series.add(tcpProbe(host, port, timeoutMs))
            onUpdate(PingResult(label, host, probes, series.toList()))
            delay(150)
        }
        return PingResult(label, host, probes, series.toList())
    }

    private fun weak(r: PingResult?, maxAvg: Double, maxJitter: Double): Boolean {
        if (r == null) return false
        val avg = r.avg ?: return true
        return r.lossPercent >= 20.0 || avg > maxAvg || (r.jitter ?: 0.0) > maxJitter
    }

    fun diagnose(router: PingResult?, internet: PingResult?): String {
        if (router == null) {
            return "Couldn't find your router's address, so only the internet test ran. " +
                "Make sure you're connected to Wi-Fi (not mobile data)."
        }
        val routerWeak = weak(router, maxAvg = 60.0, maxJitter = 30.0)
        val internetWeak = weak(internet, maxAvg = 150.0, maxJitter = 50.0)
        return when {
            routerWeak ->
                "Wi-Fi problem. Even your router responds slowly or drops packets, so the weak link " +
                    "is between your phone and the router. Move closer, remove obstacles, or switch " +
                    "to a less crowded channel (see the Channels tab)."
            internetWeak ->
                "Internet (ISP) problem. Your Wi-Fi to the router is fast, but the internet beyond it " +
                    "is slow or dropping. Try restarting the router, or contact your provider."
            else ->
                "Connection looks healthy. Latency, jitter and packet loss are all in a good range."
        }
    }
}

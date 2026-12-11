package com.example.system

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import com.example.data.NetworkPingStats
import com.example.data.PingEndpoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.math.abs
import kotlin.math.roundToInt

class NetworkPingMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val wifiManager =
        appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    fun readTransportInfo(): Pair<String, String> {
        return runCatching {
            val cm = connectivityManager ?: return@runCatching "Unknown" to "Network service unavailable"
            val network = cm.activeNetwork
            val caps = cm.getNetworkCapabilities(network)
                ?: return@runCatching "Offline" to "No active network"

            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                    val wifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        caps.transportInfo as? WifiInfo
                    } else {
                        @Suppress("DEPRECATION")
                        wifiManager?.connectionInfo
                    }
                    val detail = if (wifiInfo != null && wifiInfo.rssi != -127) {
                        val band = if (wifiInfo.frequency >= 4900) "5 GHz" else "2.4 GHz"
                        "$band • ${wifiInfo.linkSpeed} Mbps • ${wifiInfo.rssi} dBm"
                    } else {
                        val downMbps = caps.linkDownstreamBandwidthKbps / 1000
                        if (downMbps > 0) "Est. ${downMbps} Mbps link" else "Wi-Fi Connected"
                    }
                    "Wi-Fi" to detail
                }
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                    val downMbps = caps.linkDownstreamBandwidthKbps / 1000
                    val label = if (downMbps >= 100) "5G / High-Speed Cellular" else "Cellular Data"
                    val detail = if (downMbps > 0) "Link cap ~${downMbps} Mbps" else "Mobile network active"
                    label to detail
                }
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> {
                    "Ethernet" to "Wired low-latency link"
                }
                else -> "Connected" to "Active transport"
            }
        }.getOrDefault("Offline" to "Network status unavailable")
    }

    suspend fun measurePing(
        endpoint: PingEndpoint,
        previousHistory: List<Float>,
    ): NetworkPingStats = withContext(Dispatchers.IO) {
        val (transport, detail) = readTransportInfo()
        if (transport == "Offline") {
            return@withContext NetworkPingStats(
                pingMs = null,
                jitterMs = null,
                packetLossPercent = 100,
                transportType = transport,
                signalDetail = detail,
                selectedEndpoint = endpoint,
                isTesting = false,
                history = previousHistory,
                lastError = "No active internet connection",
            )
        }

        val samples = mutableListOf<Long>()
        var failures = 0
        val attempts = 4

        repeat(attempts) {
            val latency = measureSingleTcpConnect(endpoint.host, endpoint.port, 1800)
            if (latency != null) {
                samples.add(latency)
            } else {
                failures++
            }
        }

        val lossPct = ((failures.toFloat() / attempts) * 100f).roundToInt()
        if (samples.isEmpty()) {
            return@withContext NetworkPingStats(
                pingMs = null,
                jitterMs = null,
                packetLossPercent = lossPct,
                transportType = transport,
                signalDetail = detail,
                selectedEndpoint = endpoint,
                isTesting = false,
                history = previousHistory,
                lastError = "Endpoint timed out (${endpoint.host})",
            )
        }

        val avgMs = samples.average().roundToInt()
        val jitterMs = if (samples.size >= 2) {
            samples.zipWithNext { a, b -> abs(a - b) }.average().roundToInt()
        } else {
            0
        }

        NetworkPingStats(
            pingMs = avgMs,
            jitterMs = jitterMs,
            packetLossPercent = lossPct,
            transportType = transport,
            signalDetail = detail,
            selectedEndpoint = endpoint,
            isTesting = false,
            history = (previousHistory + avgMs.toFloat()).takeLast(20),
            lastError = null,
        )
    }

    private fun measureSingleTcpConnect(host: String, port: Int, timeoutMs: Int): Long? {
        val socket = Socket()
        return try {
            val start = SystemClock.elapsedRealtimeNanos()
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            val end = SystemClock.elapsedRealtimeNanos()
            ((end - start) / 1_000_000L).coerceAtLeast(1L)
        } catch (_: Exception) {
            null
        } finally {
            runCatching { socket.close() }
        }
    }
}

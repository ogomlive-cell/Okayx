package com.example.mesh

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.Inet4Address
import java.net.NetworkInterface

data class ConnectivityState(
    val isOnline: Boolean = false,
    val isWifiOrLan: Boolean = false,
    val isMetered: Boolean = false,
    val localInterfaces: List<Pair<String, String>> = emptyList(),
    val primaryIp: String = "127.0.0.1",
)

object NetworkUtils {

    /**
     * Discovers real IPv4 addresses across Wi-Fi, Hotspot (ap0/swlan0/wlan1), and Ethernet interfaces.
     */
    fun getLocalIpv4Addresses(): List<Pair<String, String>> {
        val results = mutableListOf<Pair<String, String>>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress ?: continue
                        if (!host.startsWith("169.254.")) {
                            results.add(iface.name to host)
                        }
                    }
                }
            }
        }
        return results.sortedBy { (name, ip) ->
            when {
                name.startsWith("ap") || name.startsWith("swlan") || ip.startsWith("192.168.43.") -> 0
                name.startsWith("wlan") -> 1
                name.startsWith("eth") -> 2
                else -> 3
            }
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "%.1f KB".format(kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return "%.2f MB".format(mb)
        return "%.2f GB".format(mb / 1024.0)
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val totalSec = ms / 1000L
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        return "%d:%02d".format(mins, secs)
    }
}

class ConnectivityMonitor(context: Context) {

    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val _state = MutableStateFlow(snapshot())
    val state: StateFlow<ConnectivityState> = _state.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refresh()
        override fun onLost(network: Network) = refresh()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = refresh()
    }

    fun start() {
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
        }
        refresh()
    }

    fun stop() {
        runCatching { cm.unregisterNetworkCallback(callback) }
    }

    fun refresh() {
        _state.value = snapshot()
    }

    private fun snapshot(): ConnectivityState {
        val active = runCatching { cm.activeNetwork }.getOrNull()
        val caps = active?.let { runCatching { cm.getNetworkCapabilities(it) }.getOrNull() }
        val isOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val isMetered = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false
        val ifaces = NetworkUtils.getLocalIpv4Addresses()
        return ConnectivityState(
            isOnline = isOnline,
            isWifiOrLan = isWifi,
            isMetered = isMetered,
            localInterfaces = ifaces,
            primaryIp = ifaces.firstOrNull()?.second ?: "127.0.0.1",
        )
    }
}

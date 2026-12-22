package com.example.mesh

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Real Android NsdManager (mDNS / DNS-SD) service registration and discovery
 * for automatic peer-to-peer detection on shared Wi-Fi or mobile hotspots.
 */
class NsdDiscoveryManager(
    context: Context,
    private val localNodeIdProvider: () -> String,
    private val onPeerDiscovered: (name: String, host: String, port: Int) -> Unit,
    private val onLog: (category: String, message: String, detail: String) -> Unit,
) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val serviceType = "_oxyz._tcp."
    private var registered = false
    private var discovering = false

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val registrationListener = object : NsdManager.RegistrationListener {
        override fun onServiceRegistered(info: NsdServiceInfo) {
            registered = true
            onLog("NSD", "Broadcast active", "${info.serviceName} ($serviceType)")
        }

        override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
            registered = false
            onLog("NSD", "Broadcast error", "Code $errorCode")
        }

        override fun onServiceUnregistered(arg0: NsdServiceInfo) {
            registered = false
        }

        override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
    }

    private val discoveryListener = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(regType: String) {
            discovering = true
            _isScanning.value = true
            onLog("NSD", "Scanning hotspot/LAN", regType)
        }

        override fun onServiceFound(service: NsdServiceInfo) {
            val selfName = "oxyz-${localNodeIdProvider().takeLast(6)}"
            if (service.serviceName == selfName) return
            runCatching {
                @Suppress("DEPRECATION")
                nsdManager.resolveService(
                    service,
                    object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            @Suppress("DEPRECATION")
                            val host = serviceInfo.host?.hostAddress ?: return
                            onPeerDiscovered(serviceInfo.serviceName, host, serviceInfo.port)
                            onLog("NSD", "Peer discovered", "${serviceInfo.serviceName} @ $host:${serviceInfo.port}")
                        }
                    },
                )
            }
        }

        override fun onServiceLost(service: NsdServiceInfo) {}
        override fun onDiscoveryStopped(serviceType: String) {
            discovering = false
            _isScanning.value = false
        }

        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
            discovering = false
            _isScanning.value = false
        }

        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
            discovering = false
            _isScanning.value = false
        }
    }

    fun registerService(port: Int) {
        if (registered) return
        val info = NsdServiceInfo().apply {
            serviceName = "oxyz-${localNodeIdProvider().takeLast(6)}"
            serviceType = this@NsdDiscoveryManager.serviceType
            setPort(port)
        }
        runCatching {
            nsdManager.registerService(info, NsdManager.PROTOCOL_DNS_SD, registrationListener)
        }
    }

    fun startDiscovery() {
        if (discovering) {
            stopDiscovery()
        }
        runCatching {
            nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        }.onFailure {
            _isScanning.value = false
        }
    }

    fun stopDiscovery() {
        if (!discovering) return
        runCatching { nsdManager.stopServiceDiscovery(discoveryListener) }
        discovering = false
        _isScanning.value = false
    }

    fun unregister() {
        stopDiscovery()
        if (!registered) return
        runCatching { nsdManager.unregisterService(registrationListener) }
        registered = false
    }
}

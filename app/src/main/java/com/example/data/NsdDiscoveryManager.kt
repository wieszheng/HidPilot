package com.example.data

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class NsdDiscoveryManager(
    context: Context,
    private val apiClient: CuckooApiClient
) {
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    suspend fun discoverDevices(timeoutMs: Long = 5000L): List<DiscoveredDevice> = withContext(Dispatchers.IO) {
        val manager = nsdManager ?: return@withContext emptyList()
        val found = mutableMapOf<String, DiscoveredDevice>()
        val candidates = mutableListOf<NsdServiceInfo>()

        val serviceTypes = listOf("_neoclock._tcp.", "_http._tcp.")
        for (serviceType in serviceTypes) {
            val discoveryDone = CompletableDeferred<Unit>()
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                    val name = serviceInfo.serviceName.orEmpty()
                    if (serviceType == "_neoclock._tcp." || name.startsWith("NeoClock_", ignoreCase = true)) {
                        candidates += serviceInfo
                    }
                }
                override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {
                    discoveryDone.complete(Unit)
                }
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    discoveryDone.complete(Unit)
                }
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                    discoveryDone.complete(Unit)
                }
            }

            try {
                manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                withTimeoutOrNull(timeoutMs / serviceTypes.size) { discoveryDone.await() }
                runCatching { manager.stopServiceDiscovery(listener) }
            } catch (_: Exception) {
                // Ignore if NSD unavailable
            }
        }

        for (candidate in candidates) {
            val resolved = resolveServiceInfo(manager, candidate) ?: continue
            val hostIp = resolved.host?.hostAddress ?: continue
            val probeResult = runCatching {
                apiClient.getCapabilities(hostIp, null)
                val ver = runCatching { apiClient.getVersion(hostIp, null) }.getOrDefault("0.1.0")
                val dev = runCatching { apiClient.getDevice(hostIp, null) }.getOrNull()
                DiscoveredDevice(
                    hostname = dev?.hostname?.ifBlank { resolved.serviceName } ?: resolved.serviceName,
                    ip = hostIp,
                    firmwareVersion = ver,
                    port = resolved.port
                )
            }.getOrNull()
            if (probeResult != null) {
                found[probeResult.hostname] = probeResult
            }
        }

        found.values.toList()
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveServiceInfo(
        manager: NsdManager,
        info: NsdServiceInfo
    ): NsdServiceInfo? {
        val deferred = CompletableDeferred<NsdServiceInfo?>()
        try {
            manager.resolveService(info, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    if (!deferred.isCompleted) deferred.complete(null)
                }

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    if (!deferred.isCompleted) deferred.complete(serviceInfo)
                }
            })
        } catch (_: Exception) {
            return null
        }
        return withTimeoutOrNull(2000L) { deferred.await() }
    }
}

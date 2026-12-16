package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.net.wifi.WifiNetworkSpecifier
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

class WifiProvisioningManager(private val context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private var activeCallback: ConnectivityManager.NetworkCallback? = null
    private var boundNetwork: Network? = null

    fun hasWifiScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.NEARBY_WIFI_DEVICES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun scanNearbyNeoClockHotspots(): List<ProvisioningWifiNetwork> {
        if (!hasWifiScanPermission()) return emptyList()
        val mgr = wifiManager ?: return emptyList()
        runCatching { mgr.startScan() }
        return runCatching {
            mgr.scanResults
                .filter { it.SSID.startsWith("NeoClock_", ignoreCase = true) }
                .distinctBy { it.SSID }
                .map {
                    ProvisioningWifiNetwork(
                        ssid = it.SSID,
                        rssi = it.level,
                        secured = true
                    )
                }
                .sortedByDescending { it.rssi }
        }.getOrDefault(emptyList())
    }

    /**
     * Connects to the NeoClock SoftAP and binds the returned Network so HTTP requests to
     * 192.168.4.1 are not routed to mobile data (PRD §4.3).
     */
    suspend fun connectToSoftAp(ssid: String, passphrase: String = "12345678"): Network? {
        val cm = connectivityManager ?: return null
        releaseBoundNetwork()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val specifier = WifiNetworkSpecifier.Builder()
                .setSsid(ssid)
                .setWpa2Passphrase(passphrase)
                .build()
            val request = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .setNetworkSpecifier(specifier)
                .build()

            val deferred = CompletableDeferred<Network?>()
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    boundNetwork = network
                    cm.bindProcessToNetwork(network)
                    if (!deferred.isCompleted) deferred.complete(network)
                }

                override fun onUnavailable() {
                    if (!deferred.isCompleted) deferred.complete(null)
                }

                override fun onLost(network: Network) {
                    if (boundNetwork == network) {
                        cm.bindProcessToNetwork(null)
                        boundNetwork = null
                    }
                }
            }
            activeCallback = callback
            cm.requestNetwork(request, callback)
            return withTimeoutOrNull(20000L) { deferred.await() }
        }
        return null
    }

    fun currentBoundNetwork(): Network? = boundNetwork

    fun releaseBoundNetwork() {
        val cm = connectivityManager ?: return
        runCatching { cm.bindProcessToNetwork(null) }
        activeCallback?.let { cb ->
            runCatching { cm.unregisterNetworkCallback(cb) }
        }
        activeCallback = null
        boundNetwork = null
    }
}

package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.example.model.DiscoveredLanGame
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Zero-dangerous-permission Android NsdManager (mDNS) discovery & advertisement helper
 * for same-Wi-Fi Catan LAN lobbies. Supports API 24 through API 36.
 */
class LanNsdDiscovery(
    context: Context,
    private val onGamesChanged: (List<DiscoveredLanGame>) -> Unit
) {
    private val appContext = context.applicationContext
    private val nsdManager: NsdManager? =
        appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager: WifiManager? =
        appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private var resolveExecutor: ExecutorService? = null

    @Synchronized
    private fun getOrCreateResolveExecutor(): ExecutorService {
        val existing = resolveExecutor
        if (existing != null && !existing.isShutdown) return existing
        return Executors.newSingleThreadExecutor().also { resolveExecutor = it }
    }

    private var multicastLock: WifiManager.MulticastLock? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var registeredServiceName: String? = null
    private val discoveredMap = LinkedHashMap<String, DiscoveredLanGame>()
    private val activeInfoCallbacks = mutableListOf<Any>()

    @Synchronized
    fun registerHostService(
        hostName: String,
        port: Int,
        expansionLabel: String,
        humanCount: Int,
        maxPlayers: Int
    ) {
        unregisterHostService()
        val mgr = nsdManager ?: return
        acquireMulticastLock()

        val safeHost = hostName.filter { it.isLetterOrDigit() || it == ' ' }.trim().take(12).ifEmpty { "Hexbound" }
        val info = NsdServiceInfo().apply {
            serviceName = "Hexbound-$safeHost"
            serviceType = LanProtocol.SERVICE_TYPE
            setPort(port)
            setAttribute("host", safeHost)
            setAttribute("exp", expansionLabel.take(20))
            setAttribute("hc", humanCount.toString())
            setAttribute("max", maxPlayers.toString())
        }

        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                registeredServiceName = serviceInfo.serviceName
            }
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                registeredServiceName = null
            }
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
                registeredServiceName = null
            }
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        registrationListener = listener
        runCatching { mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    @Synchronized
    fun unregisterHostService() {
        val mgr = nsdManager
        val listener = registrationListener
        registrationListener = null
        registeredServiceName = null
        if (mgr != null && listener != null) {
            runCatching { mgr.unregisterService(listener) }
        }
        releaseMulticastLockIfIdle()
    }

    @Synchronized
    fun startDiscovery() {
        stopDiscovery()
        val mgr = nsdManager ?: return
        acquireMulticastLock()
        discoveredMap.clear()
        onGamesChanged(emptyList())

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                stopDiscovery()
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (serviceInfo.serviceType != LanProtocol.SERVICE_TYPE) return
                if (serviceInfo.serviceName == registeredServiceName) return
                resolveServiceCompat(mgr, serviceInfo)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                synchronized(this@LanNsdDiscovery) {
                    if (discoveredMap.remove(serviceInfo.serviceName) != null) {
                        onGamesChanged(discoveredMap.values.toList())
                    }
                }
            }
        }
        discoveryListener = listener
        runCatching { mgr.discoverServices(LanProtocol.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    @Synchronized
    fun stopDiscovery() {
        val mgr = nsdManager
        val listener = discoveryListener
        discoveryListener = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && mgr != null) {
            activeInfoCallbacks.forEach { cb ->
                runCatching {
                    @Suppress("UNCHECKED_CAST")
                    mgr.unregisterServiceInfoCallback(cb as NsdManager.ServiceInfoCallback)
                }
            }
        }
        activeInfoCallbacks.clear()
        if (mgr != null && listener != null) {
            runCatching { mgr.stopServiceDiscovery(listener) }
        }
        discoveredMap.clear()
        releaseMulticastLockIfIdle()
    }

    @Synchronized
    fun releaseAll() {
        unregisterHostService()
        stopDiscovery()
        runCatching { resolveExecutor?.shutdownNow() }
        resolveExecutor = null
    }

    private fun resolveServiceCompat(mgr: NsdManager, serviceInfo: NsdServiceInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val cb = object : NsdManager.ServiceInfoCallback {
                override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) = Unit
                override fun onServiceUpdated(updated: NsdServiceInfo) {
                    val hostAddr = updated.hostAddresses.firstOrNull { it is Inet4Address }?.hostAddress
                        ?: updated.hostAddresses.firstOrNull()?.hostAddress
                        ?: return
                    recordResolvedService(updated, hostAddr)
                }
                override fun onServiceLost() {
                    synchronized(this@LanNsdDiscovery) {
                        if (discoveredMap.remove(serviceInfo.serviceName) != null) {
                            onGamesChanged(discoveredMap.values.toList())
                        }
                    }
                }
                override fun onServiceInfoCallbackUnregistered() = Unit
            }
            synchronized(this) { activeInfoCallbacks.add(cb) }
            val exec = getOrCreateResolveExecutor()
            runCatching { mgr.registerServiceInfoCallback(serviceInfo, exec, cb) }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                mgr.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) = Unit
                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                        val hostAddr = resolved.host?.hostAddress ?: return
                        recordResolvedService(resolved, hostAddr)
                    }
                })
            }
        }
    }

    private fun recordResolvedService(info: NsdServiceInfo, hostAddr: String) {
        if (info.port <= 0) return
        val attrs = info.attributes
        val hostName = attrs["host"]?.toString(Charsets.UTF_8)
            ?: info.serviceName.removePrefix("Hexbound-").removePrefix("Catan-")
        val expLabel = attrs["exp"]?.toString(Charsets.UTF_8) ?: "Hexbound"
        val hc = attrs["hc"]?.toString(Charsets.UTF_8)?.toIntOrNull() ?: 1
        val maxP = attrs["max"]?.toString(Charsets.UTF_8)?.toIntOrNull() ?: 4

        val game = DiscoveredLanGame(
            serviceName = info.serviceName,
            hostName = LanProtocol.sanitizeName(hostName, "Host"),
            hostAddress = hostAddr,
            port = info.port,
            expansionLabel = expLabel,
            humanCount = hc,
            maxPlayers = maxP
        )
        synchronized(this) {
            discoveredMap[info.serviceName] = game
            onGamesChanged(discoveredMap.values.toList())
        }
    }

    private fun acquireMulticastLock() {
        if (multicastLock?.isHeld == true) return
        runCatching {
            val lock = wifiManager?.createMulticastLock("catan_lan_mdns")
            lock?.setReferenceCounted(false)
            lock?.acquire()
            multicastLock = lock
        }
    }

    private fun releaseMulticastLockIfIdle() {
        if (registrationListener == null && discoveryListener == null) {
            runCatching {
                if (multicastLock?.isHeld == true) multicastLock?.release()
            }
            multicastLock = null
        }
    }

    companion object {
        /**
         * Returns the device's non-loopback local Wi-Fi IPv4 address (e.g. 192.168.1.42)
         * for direct IP fallback display in the Host Lobby.
         */
        fun findLocalIpv4Address(): String {
            return runCatching {
                val ifaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                val candidates = mutableListOf<Pair<Int, String>>()
                for (ni in ifaces) {
                    if (!ni.isUp || ni.isLoopback) continue
                    val priority = when {
                        ni.name.startsWith("wlan") -> 0
                        ni.name.startsWith("eth") -> 1
                        ni.name.startsWith("ap") -> 2
                        else -> 3
                    }
                    for (addr in ni.inetAddresses.toList()) {
                        if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                            candidates.add(priority to (addr.hostAddress ?: continue))
                        }
                    }
                }
                candidates.minByOrNull { it.first }?.second ?: "127.0.0.1"
            }.getOrDefault("127.0.0.1")
        }
    }
}

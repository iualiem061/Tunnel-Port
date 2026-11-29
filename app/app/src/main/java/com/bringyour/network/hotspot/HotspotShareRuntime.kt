package com.bringyour.network.hotspot

import android.content.Context
import com.bringyour.network.DeviceManager
import com.bringyour.sdk.DeviceLocal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.net.NetworkInterface

/**
 * The hotspot sharing's runtime (custom build): the one proxy server behind
 * the screen's toggle, the persisted choice that survives restarts, and the
 * live state the screen reads — the bound port, the hotspot's own address,
 * and the devices the hotspot currently carries.
 *
 * Every upstream dial goes through the SDK's direct-socket API on the
 * device's packet path, so whatever the phone's connection is at the moment
 * — the UR tunnel when connected — is exactly what the shared devices ride.
 */
object HotspotShareRuntime {

    /** One device the hotspot carries, as the arp table knows it. */
    data class HotspotClient(
        val ip: String,
        val mac: String,
        val device: String,
    )

    private const val PREFS_NAME = "hotspot_share_prefs"
    private const val KEY_ENABLED = "enabled"

    /** The port the proxy prefers; a busy one steps to the next few. */
    const val PREFERRED_PORT = 8989

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val _port = MutableStateFlow<Int?>(null)
    val port: StateFlow<Int?> = _port.asStateFlow()

    private val _bindFailed = MutableStateFlow(false)
    val bindFailed: StateFlow<Boolean> = _bindFailed.asStateFlow()

    private val _clients = MutableStateFlow<List<HotspotClient>>(emptyList())
    val clients: StateFlow<List<HotspotClient>> = _clients.asStateFlow()

    private val _activeConnections = MutableStateFlow(0)
    val activeConnections: StateFlow<Int> = _activeConnections.asStateFlow()

    @Volatile
    private var deviceManager: DeviceManager? = null

    private var server: HotspotProxyServer? = null

    /** The dial every proxied connection rides: the SDK's packet path. */
    private val dial: (String, Int) -> HotspotProxyServer.TunnelConnection? = { host, port ->
        val device: DeviceLocal? = deviceManager?.device
        if (device == null) {
            null
        } else {
            runCatching {
                val socket = device.openSocket("tcp", "$host:$port", 25_000L, null)
                SdkTunnelConnection(socket)
            }.getOrNull()
        }
    }

    /** Primes the persisted choice; called from the application's start. */
    @Synchronized
    fun ensureLoaded(context: Context, deviceManager: DeviceManager) {
        if (this.deviceManager === deviceManager && (_enabled.value || server != null)) {
            return
        }
        this.deviceManager = deviceManager
        val stored = context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, false)
        _enabled.value = stored
        if (stored && server == null) {
            startServer()
        }
    }

    /** The toggle's write: pins the choice and starts or stops the server. */
    @Synchronized
    fun setEnabled(context: Context, enabled: Boolean) {
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
        _enabled.value = enabled
        if (enabled) {
            startServer()
        } else {
            stopServer()
        }
    }

    @Synchronized
    private fun startServer() {
        if (server?.running == true) return
        val fresh = HotspotProxyServer(dial = dial)
        val bound = fresh.start(PREFERRED_PORT)
        if (bound == null) {
            fresh.stop()
            _bindFailed.value = true
            _running.value = false
            _port.value = null
            return
        }
        server = fresh
        _bindFailed.value = false
        _running.value = true
        _port.value = bound
    }

    @Synchronized
    private fun stopServer() {
        server?.stop()
        server = null
        _running.value = false
        _port.value = null
        _activeConnections.value = 0
        _clients.value = emptyList()
    }

    /** Re-reads the live connection count for the screen. */
    fun refreshActiveConnections() {
        _activeConnections.value = server?.activeConnections?.get() ?: 0
    }

    /** Re-reads the arp table for the devices the hotspot carries. */
    fun refreshClients() {
        _clients.value = readHotspotClients()
    }

    /**
     * The hotspot's own address on this phone — the gateway the shared
     * devices type as their proxy host — from the interface Android gives
     * the soft AP when it is up, with the Wi-Fi interface as the fallback
     * guess. Null when no plausible address stands.
     */
    fun hotspotIpAddress(): String? {
        val candidates = mutableListOf<Pair<Int, String>>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                val name = iface.name.lowercase()
                if (name.contains("tun") || name.contains("rmnet") || name.contains("ccmni")) continue
                val addresses = iface.interfaceAddresses
                for (address in addresses) {
                    val inet = address.address
                    if (inet != null && !inet.isLoopbackAddress) {
                        val text = inet.hostAddress ?: continue
                        val siteLocal = text.startsWith("192.168.") ||
                                text.startsWith("172.16.") || text.startsWith("172.17.") ||
                                text.startsWith("172.18.") || text.startsWith("172.19.") ||
                                text.startsWith("172.2") || text.startsWith("172.30.") ||
                                text.startsWith("172.31.") || text.startsWith("10.")
                        if (!siteLocal) continue
                        val priority = when {
                            name.contains("ap") -> 0
                            name.contains("swlan") -> 1
                            name.endsWith("wlan1") -> 2
                            name.contains("wlan") -> 3
                            name.contains("eth") -> 4
                            else -> 5
                        }
                        candidates.add(priority to text)
                    }
                }
            }
        }
        return candidates.minByOrNull { it.first }?.second
    }

    /**
     * The arp table's live entries: the devices that talked to this phone
     * lately, which while the hotspot is on are the hotspot's clients.
     */
    private fun readHotspotClients(): List<HotspotClient> {
        val parsed = mutableListOf<HotspotClient>()
        runCatching {
            val lines = File("/proc/net/arp").readLines()
            for (line in lines.drop(1)) {
                val columns = line.trim().split(Regex("\\s+"))
                if (columns.size < 6) continue
                val ip = columns[0]
                val flags = columns[2]
                val mac = columns[3]
                val device = columns[5]
                // 0x2 = a complete entry: the device is really there
                if (!flags.contains("0x2")) continue
                if (mac.isBlank() || mac == "00:00:00:00:00:00") continue
                parsed.add(HotspotClient(ip = ip, mac = mac, device = device))
            }
        }
        return parsed.take(12)
    }
}

/**
 * The SDK socket as the proxy's upstream: a connection dialed through the
 * device's packet path, closed whole from either side.
 */
private class SdkTunnelConnection(
    private val socket: com.bringyour.sdk.Socket,
) : HotspotProxyServer.TunnelConnection {

    override fun write(data: ByteArray) {
        socket.write(data)
    }

    override fun read(maxBytes: Int): ByteArray? {
        return try {
            val read = socket.read(maxBytes.toLong())
            if (read.eof && (read.data == null || read.data.isEmpty())) {
                null
            } else {
                read.data ?: if (read.eof) null else ByteArray(0)
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun close() {
        runCatching { socket.close() }
    }
}

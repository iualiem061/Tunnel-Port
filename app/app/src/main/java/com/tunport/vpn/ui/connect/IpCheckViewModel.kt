package com.tunport.vpn.ui.connect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tunport.vpn.DeviceManager
import com.bringyour.sdk.DeviceLocal
import com.bringyour.sdk.SocketTLSOptions
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

/**
 * The public IP and where the internet reads it from, as the ip check tab
 * shows it.
 *
 * Two reads run at once. The TUNNEL read travels the UR network itself — the
 * SDK's direct-socket API, a TCP+TLS connection dialed through the device's
 * packet path, which no app-level exclusion can bypass — so while the VPN is
 * connected it answers with the exit node's IP and location: the real
 * address the internet sees right now. The DIRECT read travels the device's
 * own network the ordinary way, which while connected is the ISP's address,
 * and while disconnected is the same as the tunnel's answer would be.
 */
@Serializable
data class IpCheckInfo(
    val ip: String,
    val country: String? = null,
    val countryCode: String? = null,
    val city: String? = null,
    val isp: String? = null,
)

/** One read of the ip check: the tunnel answer, the direct answer, or neither. */
data class IpCheckReads(
    /** the read through the UR network; null when it could not run or answer */
    val tunnel: IpCheckInfo?,
    /** the read the ordinary way; null when it could not answer */
    val direct: IpCheckInfo?,
    /** true when the tunnel read was attempted (a device was there to ask) */
    val tunnelAttempted: Boolean,
)

/** The ip check screen's read, one of: loading, ready, or unavailable. */
sealed interface IpCheckState {
    data object Loading : IpCheckState
    data class Ready(val reads: IpCheckReads) : IpCheckState
    data object Unavailable : IpCheckState
}

/**
 * The tunnel speed test's state (custom build): quiet, a burst running with
 * its bytes landing, one finished read, or refused.
 */
sealed interface SpeedTestState {
    data object Idle : SpeedTestState
    data class Running(val bytesRead: Long) : SpeedTestState
    data class Done(val outcome: SpeedTestOutcome, val throughTunnel: Boolean) : SpeedTestState
    data object Failed : SpeedTestState
}

@HiltViewModel
class IpCheckViewModel @Inject constructor(
    private val deviceManager: DeviceManager,
) : ViewModel() {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val _state = MutableStateFlow<IpCheckState>(IpCheckState.Loading)
    val state: StateFlow<IpCheckState> = _state.asStateFlow()

    // the tunnel speed test (custom build): one bounded burst, its progress
    // and its answer
    private val _speedTestState = MutableStateFlow<SpeedTestState>(SpeedTestState.Idle)
    val speedTestState: StateFlow<SpeedTestState> = _speedTestState.asStateFlow()

    init {
        refresh()
    }

    /** Reads the public IP again, both ways at once. */
    fun refresh() {
        _state.value = IpCheckState.Loading
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = readIpCheckInfo() ?: IpCheckState.Unavailable
        }
    }

    /**
     * Runs the speed test: a bounded download burst through the device's
     * own packet path — the tunnel while it stands, the ordinary line while
     * it does not — with the bytes landing as progress. A burst already
     * running is not stacked on.
     */
    fun runSpeedTest() {
        if (_speedTestState.value is SpeedTestState.Running) return
        val device = deviceManager.device
        if (device == null) {
            _speedTestState.value = SpeedTestState.Failed
            return
        }
        // the route the burst travels: the tunnel carries it while the
        // connection stands
        val throughTunnel = device.connectEnabled
        _speedTestState.value = SpeedTestState.Running(0L)
        viewModelScope.launch(Dispatchers.IO) {
            val outcome = runTunnelSpeedTest(device) { bytes ->
                _speedTestState.value = SpeedTestState.Running(bytes)
            }
            _speedTestState.value = outcome?.let {
                SpeedTestState.Done(it, throughTunnel)
            } ?: SpeedTestState.Failed
        }
    }

    /**
     * Runs the tunnel read and the direct read together and waits for both:
     * one answer is enough for the screen, two answers show the comparison.
     */
    private suspend fun readIpCheckInfo(): IpCheckState? = coroutineScope {
        val device = deviceManager.device
        val tunnelDeferred = async { if (device != null) readThroughTunnel(device) else null }
        val directDeferred = async { readDirect() }
        val tunnel = tunnelDeferred.await()
        val direct = directDeferred.await()
        if (tunnel == null && direct == null) {
            null
        } else {
            IpCheckState.Ready(
                IpCheckReads(
                    tunnel = tunnel,
                    direct = direct,
                    tunnelAttempted = device != null,
                )
            )
        }
    }

    /**
     * The read through the UR network: ipwho.is first (IP + where it is +
     * the ISP), api.ipify.org as IP-only fallback — both over one TLS
     * connection dialed by the SDK through its own packet path, so the answer
     * is the address the network's exit presents.
     */
    private fun readThroughTunnel(device: DeviceLocal): IpCheckInfo? {
        readIpWho { host, path -> tunnelHttpGet(device, host, path) }?.let { return it }
        readIpify { host, path -> tunnelHttpGet(device, host, path) }?.let { return IpCheckInfo(ip = it) }
        return null
    }

    /** The read the ordinary way, outside the tunnel: the device's own address. */
    private fun readDirect(): IpCheckInfo? {
        readIpWho { host, path -> directHttpGet("https://$host$path") }?.let { return it }
        readIpify { host, path -> directHttpGet("https://$host$path") }?.let { return IpCheckInfo(ip = it) }
        return null
    }

    private fun readIpWho(get: (host: String, path: String) -> String?): IpCheckInfo? = runCatching {
        val body = get("ipwho.is", "/") ?: return null
        val parsed = json.decodeFromString(IpWhoResponse.serializer(), body)
        if (parsed.success != true || parsed.ip.isNullOrEmpty()) {
            return null
        }
        IpCheckInfo(
            ip = parsed.ip,
            country = parsed.country,
            countryCode = parsed.countryCode,
            city = parsed.city,
            isp = parsed.connection?.isp ?: parsed.connection?.org,
        )
    }.getOrNull()

    private fun readIpify(get: (host: String, path: String) -> String?): String? = runCatching {
        val body = get("api.ipify.org", "/?format=json") ?: return null
        val parsed = json.decodeFromString(IpifyResponse.serializer(), body)
        parsed.ip?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    /**
     * One HTTPS GET through the SDK's direct-socket API: a TCP connection
     * dialed through the device's packet path, TLS on top with the host's own
     * name verified against the system's roots, and a plain HTTP/1.0 request
     * so the answer arrives in one body with no chunking to undo.
     */
    private fun tunnelHttpGet(device: DeviceLocal, host: String, path: String): String? = runCatching {
        val tlsOptions = SocketTLSOptions()
        tlsOptions.serverName = host
        val socket = device.openSocket("tcp", "$host:443", 15_000L, tlsOptions)
        try {
            socket.setDeadlineMillis(System.currentTimeMillis() + 20_000L)
            val request =
                "GET $path HTTP/1.0\r\n" +
                        "Host: $host\r\n" +
                        "User-Agent: ur.network-android-ipcheck/1.0\r\n" +
                        "Accept: application/json\r\n" +
                        "\r\n"
            socket.write(request.toByteArray(Charsets.UTF_8))
            val out = ByteArrayOutputStream()
            while (true) {
                val read = socket.read(8192L) ?: break
                if (read.data.isNotEmpty()) {
                    out.write(read.data)
                }
                if (read.eof) {
                    break
                }
            }
            val response = out.toString("UTF-8")
            val headerEnd = response.indexOf("\r\n\r\n")
            if (headerEnd < 0) {
                null
            } else {
                response.substring(headerEnd + 4)
            }
        } finally {
            runCatching { socket.close() }
        }
    }.getOrNull()

    @Serializable
    private data class IpWhoResponse(
        val ip: String? = null,
        val success: Boolean? = null,
        val country: String? = null,
        @kotlinx.serialization.SerialName("country_code")
        val countryCode: String? = null,
        val city: String? = null,
        val connection: Connection? = null,
    ) {
        @Serializable
        data class Connection(
            val isp: String? = null,
            val org: String? = null,
        )
    }

    @Serializable
    private data class IpifyResponse(
        val ip: String? = null,
    )

    private fun directHttpGet(url: String): String? = runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 15_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", "ur.network-android-ipcheck/1.0")
        try {
            if (connection.responseCode !in 200..299) {
                return null
            }
            val out = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                }
            }
            out.toString("UTF-8")
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}

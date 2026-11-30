package com.tunport.vpn.ui.connect

import com.bringyour.sdk.DeviceLocal
import com.bringyour.sdk.SocketTLSOptions
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The tunnel's real download speed, measured the only honest way: a short
 * burst of bytes downloaded through the SDK's own direct-socket API — the
 * same packet path the tunnel's traffic rides — from a public speed
 * endpoint, timed on this device (custom build).
 *
 * The burst is bounded both ways: at most [MAX_BYTES] of data, so a metered
 * connection never pays more than the note under the button promises, and
 * at most [MAX_MILLIS] of time, so a slow tunnel reads its real pace
 * instead of grinding to the byte cap. Whichever bound hits first ends the
 * read; the speed is the bytes that made it over the wall clock they took.
 *
 * While the VPN is connected the socket dials through the tunnel, so the
 * answer is the tunnel's own speed; while it is off the same socket dials
 * the ordinary way, so the same button reads the direct line for the
 * comparison.
 */

/** One finished speed read: the numbers the result card shows. */
data class SpeedTestOutcome(
    /** the measured download speed, in megabits per second */
    val mbps: Double,
    /** how many bytes the burst carried */
    val bytes: Long,
    /** how long the burst ran, in milliseconds */
    val elapsedMillis: Long,
)

/** The pure arithmetic of a speed read; kept free of android types for tests. */
object SpeedTestMath {

    /** The burst's data budget: never more than this many bytes leave the endpoint. */
    const val MAX_BYTES: Long = 12L * 1024 * 1024

    /** The burst's time budget: a slow tunnel reads its pace by the clock. */
    const val MAX_MILLIS: Long = 8_000L

    /** The read chunk: big enough that the socket never idles between reads. */
    const val READ_CHUNK_BYTES: Long = 65_536L

    /** A burst that carried less than this never measured anything. */
    const val MIN_USEFUL_BYTES: Long = 128L * 1024

    /** The download speed the bytes and the wall clock give, in Mbps. */
    fun mbps(bytes: Long, elapsedMillis: Long): Double {
        if (bytes <= 0L || elapsedMillis <= 0L) return 0.0
        val megabits = bytes.toDouble() * 8.0 / 1_000_000.0
        val seconds = elapsedMillis.toDouble() / 1_000.0
        return megabits / seconds
    }

    /** The burst's size as the result line reads it, in megabytes. */
    fun megabytes(bytes: Long): Double = bytes.toDouble() / (1024.0 * 1024.0)

    /** The burst's length as the result line reads it, in seconds. */
    fun seconds(elapsedMillis: Long): Double = elapsedMillis.toDouble() / 1_000.0

    /** The seconds value as the detail line reads it. */
    fun secondsLabel(elapsedMillis: Long): String = "%.1f s".format(seconds(elapsedMillis))

    /**
     * The Mbps value as the card shows it: one decimal under a hundred,
     * a whole number above — the same rounding the location badges use.
     */
    fun mbpsLabel(mbps: Double): String =
        if (mbps >= 100.0) "${mbps.toInt()} Mbps" else "%.1f Mbps".format(mbps)

    /**
     * The megabytes the burst used as the detail line reads it: one decimal.
     */
    fun megabytesLabel(bytes: Long): String = "%.1f MB".format(megabytes(bytes))

    /**
     * Whether a burst that stopped early still measured something worth
     * reading: a budget that hit with almost no bytes on the wire is a
     * failure, not a speed.
     */
    fun isUseful(bytes: Long): Boolean = bytes >= MIN_USEFUL_BYTES
}

/**
 * Runs one bounded download burst through the device's own packet path and
 * reports what it measured; null when the burst could not run or carried
 * nothing worth reading. [onProgress] hears the bytes as they land, roughly
 * twice a megabyte, so the card can show the burst growing.
 */
suspend fun runTunnelSpeedTest(
    device: DeviceLocal,
    onProgress: (Long) -> Unit = {},
): SpeedTestOutcome? = withContext(Dispatchers.IO) {
    runCatching {
        val startedAt = System.currentTimeMillis()
        val deadlineAt = startedAt + SpeedTestMath.MAX_MILLIS
        val tlsOptions = SocketTLSOptions()
        tlsOptions.serverName = SPEED_TEST_HOST
        val socket = device.openSocket("tcp", "$SPEED_TEST_HOST:443", SpeedTestMath.MAX_MILLIS, tlsOptions)
        try {
            socket.setDeadlineMillis(deadlineAt)
            val request =
                "GET /__down?bytes=${SpeedTestMath.MAX_BYTES} HTTP/1.0\r\n" +
                        "Host: $SPEED_TEST_HOST\r\n" +
                        "User-Agent: tunport-speedtest/1.0\r\n" +
                        "Accept: */*\r\n" +
                        "\r\n"
            socket.write(request.toByteArray(Charsets.UTF_8))

            var headerEnd = -1
            var bodyBytes = 0L
            var lastReported = 0L
            val headerBuffer = ByteArrayOutputStream()
            // the wall clock the burst actually ran: the read that hits a
            // bound sets it, so a deadline stop does not overcount
            var stoppedAt = 0L

            read@ while (true) {
                val read = try {
                    socket.read(SpeedTestMath.READ_CHUNK_BYTES) ?: break@read
                } catch (_: Exception) {
                    // the deadline ended the read mid-burst: the bytes that
                    // made it are the measurement
                    stoppedAt = System.currentTimeMillis()
                    break@read
                }
                if (read.data.isNotEmpty()) {
                    if (headerEnd < 0) {
                        headerBuffer.write(read.data)
                        val text = headerBuffer.toString("UTF-8")
                        headerEnd = text.indexOf("\r\n\r\n")
                        if (headerEnd < 0) {
                            if (headerBuffer.size() > 64 * 1024) {
                                // no headers in a sane amount of data
                                return@runCatching null
                            }
                            continue@read
                        }
                        // the body share of this first chunk counts: the
                        // accumulated buffer holds headers, delimiter and
                        // the first body bytes together
                        bodyBytes += (headerBuffer.size() - (headerEnd + 4)).coerceAtLeast(0).toLong()
                    } else {
                        bodyBytes += read.data.size.toLong()
                    }
                    if (bodyBytes - lastReported >= 512L * 1024) {
                        lastReported = bodyBytes
                        onProgress(bodyBytes)
                    }
                    if (bodyBytes >= SpeedTestMath.MAX_BYTES) {
                        stoppedAt = System.currentTimeMillis()
                        break@read
                    }
                }
                if (read.eof) {
                    stoppedAt = System.currentTimeMillis()
                    break@read
                }
            }
            if (stoppedAt == 0L) {
                stoppedAt = System.currentTimeMillis()
            }
            if (!SpeedTestMath.isUseful(bodyBytes)) {
                return@runCatching null
            }
            SpeedTestOutcome(
                mbps = SpeedTestMath.mbps(bodyBytes, stoppedAt - startedAt),
                bytes = bodyBytes,
                elapsedMillis = stoppedAt - startedAt,
            )
        } finally {
            runCatching { socket.close() }
        }
    }.getOrNull()
}

/** The public endpoint the burst downloads from: Cloudflare's speed server. */
private const val SPEED_TEST_HOST = "speed.cloudflare.com"

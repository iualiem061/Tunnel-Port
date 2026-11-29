package com.bringyour.network.hotspot

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore
import java.util.concurrent.atomic.AtomicInteger

/**
 * The combined SOCKS5 + HTTP CONNECT proxy that shares the app's connection
 * with the devices on this phone's hotspot (custom build).
 *
 * One port speaks both protocols: the first byte of a new connection tells
 * them apart — 0x05 opens a SOCKS5 handshake, anything printable opens an
 * HTTP proxy request. Every upstream connection is dialed through the UR
 * network itself (the SDK's direct-socket API, the caller's [dial] function),
 * so the sharing rides the tunnel the phone is carrying — no root, no
 * iptables, nothing the hotspot does not already do.
 *
 * The server is deliberately small and self-contained: one accept thread, a
 * bounded pool of connection workers (each spawning its second pump when the
 * tunnel is up), generous timeouts, and a clean stop that closes the
 * listener and every live connection.
 */
class HotspotProxyServer(
    private val dial: (host: String, port: Int) -> TunnelConnection?,
) {

    /** The upstream side of one proxied connection: what a dialed socket does. */
    interface TunnelConnection {
        fun write(data: ByteArray)
        /** Reads up to [maxBytes]; null on end or failure. */
        fun read(maxBytes: Int): ByteArray?
        fun close()
    }

    companion object {
        // how many proxied connections stand at once; more wait for a slot
        const val MAX_CONCURRENT_CONNECTIONS = 64

        // the greeting phase gets a short leash; an established pipe may idle
        // long between requests, but not forever
        const val GREETING_TIMEOUT_MILLIS = 20_000
        const val PIPE_IDLE_TIMEOUT_MILLIS = 10 * 60_000

        // the request head the HTTP side reads before it knows the target
        const val MAX_REQUEST_HEAD_BYTES = 16 * 1024
    }

    @Volatile
    var running: Boolean = false
        private set

    /** The port the listener bound; null while stopped. */
    var boundPort: Int? = null
        private set

    /** The connections currently proxied — the number the screen shows. */
    val activeConnections = AtomicInteger(0)

    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private var connectionPool: ExecutorService? = null
    private val connectionSemaphore = Semaphore(MAX_CONCURRENT_CONNECTIONS, true)

    /**
     * Binds the listener on [preferredPort], or the next few after it when
     * that one is taken. Returns the port that answered, or null when none
     * could be bound.
     */
    @Synchronized
    fun start(preferredPort: Int): Int? {
        if (running) return boundPort
        var socket: ServerSocket? = null
        var bound: Int? = null
        for (candidate in preferredPort until preferredPort + 10) {
            try {
                socket = ServerSocket(candidate, 32, InetAddress.getByName("0.0.0.0"))
                bound = candidate
                break
            } catch (_: IOException) {
                // the port is taken; try the next
            }
        }
        if (socket == null || bound == null) {
            return null
        }
        serverSocket = socket
        boundPort = bound
        running = true
        connectionPool = Executors.newCachedThreadPool { runnable ->
            Thread(runnable, "hotspot-proxy-conn").apply { isDaemon = true }
        }
        acceptThread = Thread({ acceptLoop(socket) }, "hotspot-proxy-accept").apply {
            isDaemon = true
            start()
        }
        return bound
    }

    /** Closes the listener and every live connection; safe to call twice. */
    @Synchronized
    fun stop() {
        if (!running) return
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
        connectionPool?.shutdownNow()
        connectionPool = null
        acceptThread = null
        boundPort = null
        activeConnections.set(0)
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (running) {
            val client = try {
                socket.accept()
            } catch (_: IOException) {
                break
            }
            if (!connectionSemaphore.tryAcquire()) {
                // over the cap: refuse politely and keep serving the rest
                runCatching { client.close() }
                continue
            }
            val pool = connectionPool ?: run {
                runCatching { client.close() }
                connectionSemaphore.release()
                break
            }
            pool.execute {
                try {
                    activeConnections.incrementAndGet()
                    serveClient(client)
                } catch (_: Exception) {
                    // one connection's failure never takes the server down
                } finally {
                    activeConnections.decrementAndGet()
                    runCatching { client.close() }
                    connectionSemaphore.release()
                }
            }
        }
    }

    /**
     * One client connection: tell SOCKS5 from HTTP by the first byte, then
     * hand over to the protocol's own handshake and pipe.
     */
    private fun serveClient(client: Socket) {
        client.soTimeout = GREETING_TIMEOUT_MILLIS
        client.tcpNoDelay = true
        val input = client.getInputStream()
        val output = client.getOutputStream()

        val first = try {
            input.read()
        } catch (_: IOException) {
            return
        }
        if (first < 0) {
            return
        }

        if (first == 0x05) {
            serveSocks5(input, output, client)
        } else {
            serveHttp(first, input, output, client)
        }
    }

    // ---- SOCKS5 ----

    private fun serveSocks5(input: InputStream, output: OutputStream, client: Socket) {
        // the greeting: VER(05) NMETHODS METHODS...
        val methodCount = input.read()
        if (methodCount < 0) return
        var read = 0
        while (read < methodCount) {
            val skipped = input.read(ByteArray(methodCount - read), 0, methodCount - read)
            if (skipped < 0) return
            read += skipped
        }
        // no authentication offered
        output.write(byteArrayOf(0x05, 0x00))
        output.flush()

        // the request: VER CMD RSV ATYP DST.ADDR DST.PORT
        val version = input.read()
        val command = input.read()
        input.read() // reserved
        val addressType = input.read()
        if (version != 0x05 || command != 0x01) {
            // only CONNECT is proxied here
            output.write(byteArrayOf(0x05, 0x07, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
            output.flush()
            return
        }
        val host = when (addressType) {
            0x01 -> {
                val bytes = readExact(input, 4) ?: return
                numericToHost(bytes)
            }
            0x03 -> {
                val length = input.read()
                if (length <= 0) return
                val bytes = readExact(input, length) ?: return
                String(bytes, Charsets.UTF_8)
            }
            0x04 -> {
                val bytes = readExact(input, 16) ?: return
                numericToHost(bytes)
            }
            else -> return
        }
        val portBytes = readExact(input, 2) ?: return
        val port = ((portBytes[0].toInt() and 0xFF) shl 8) or (portBytes[1].toInt() and 0xFF)

        val upstream = dial(host, port)
        if (upstream == null) {
            // host unreachable, from the proxy's point of view
            output.write(byteArrayOf(0x05, 0x04, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
            output.flush()
            return
        }
        output.write(byteArrayOf(0x05, 0x00, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
        output.flush()

        pipe(client, upstream)
    }

    // ---- HTTP ----

    private fun serveHttp(first: Int, input: InputStream, output: OutputStream, client: Socket) {
        // the request head, gathered until the blank line: the request line
        // names the target (CONNECT host:port, or an absolute http:// URL)
        val head = StringBuilder()
        head.append(first.toChar())
        while (head.length < MAX_REQUEST_HEAD_BYTES) {
            val b = try {
                input.read()
            } catch (_: IOException) {
                return
            }
            if (b < 0) return
            head.append(b.toChar())
            if (head.endsWith("\r\n\r\n") || head.endsWith("\n\n")) {
                break
            }
        }
        val requestHead = head.toString()
        val firstLine = requestHead.substringBefore("\r\n").substringBefore("\n")

        if (firstLine.startsWith("CONNECT ", ignoreCase = true)) {
            val target = firstLine.substringAfter(' ', "").trim()
            val host = target.substringBeforeLast(':')
            val port = target.substringAfterLast(':', "").toIntOrNull() ?: 443
            val upstream = dial(host, port) ?: run {
                output.write("HTTP/1.1 502 Bad Gateway\r\nContent-Length: 0\r\n\r\n".toByteArray())
                output.flush()
                return
            }
            output.write("HTTP/1.1 200 Connection established\r\n\r\n".toByteArray())
            output.flush()
            pipe(client, upstream)
        } else {
            // a plain proxy request: GET http://host/path — the host sits in
            // the URL (or the Host header); the request is forwarded as-is
            val hostFromUrl = firstLine.split(" ").getOrNull(1)
                ?.let { runCatching { java.net.URI(it).host }.getOrNull() }
            val hostFromHeader = requestHead.lineSequence()
                .firstOrNull { it.startsWith("Host:", ignoreCase = true) }
                ?.substringAfter(':')?.trim()
            val authority = hostFromUrl ?: hostFromHeader ?: return
            val host = authority.substringBeforeLast(':')
            val port = authority.substringAfterLast(':', "")
                .takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 80
            val upstream = dial(host, port) ?: run {
                output.write("HTTP/1.1 502 Bad Gateway\r\nContent-Length: 0\r\n\r\n".toByteArray())
                output.flush()
                return
            }
            // the head we consumed rides first, then the pipe carries the
            // rest of the request and the whole answer
            upstream.write(requestHead.toByteArray(Charsets.UTF_8))
            pipe(client, upstream)
        }
    }

    // ---- the pipes ----

    /**
     * The two directions of one established connection: this thread carries
     * the client's bytes upstream, a second carries the answers back. Either
     * direction ending closes the connection whole.
     */
    private fun pipe(client: Socket, upstream: TunnelConnection) {
        client.soTimeout = PIPE_IDLE_TIMEOUT_MILLIS
        val clientInput = client.getInputStream()
        val clientOutput = client.getOutputStream()

        val answerPump = Thread({
            try {
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = upstream.read(buffer.size) ?: break
                    if (read.isEmpty()) break
                    clientOutput.write(read)
                    clientOutput.flush()
                }
            } catch (_: Exception) {
                // the direction ends; the close below ends the other one
            } finally {
                runCatching { client.close() }
                runCatching { upstream.close() }
            }
        }, "hotspot-proxy-answer").apply {
            isDaemon = true
            start()
        }

        try {
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = clientInput.read(buffer)
                if (read < 0) break
                if (read > 0) {
                    upstream.write(buffer.copyOf(read))
                }
            }
        } catch (_: Exception) {
            // the client went away
        } finally {
            runCatching { upstream.close() }
            runCatching { client.close() }
            runCatching { answerPump.join(500) }
        }
    }

    private fun readExact(input: InputStream, count: Int): ByteArray? {
        val bytes = ByteArray(count)
        var read = 0
        while (read < count) {
            val n = input.read(bytes, read, count - read)
            if (n < 0) return null
            read += n
        }
        return bytes
    }

    private fun numericToHost(bytes: ByteArray): String {
        return try {
            InetAddress.getByAddress(bytes).hostAddress ?: String(bytes, Charsets.ISO_8859_1)
        } catch (_: Exception) {
            String(bytes, Charsets.ISO_8859_1)
        }
    }
}

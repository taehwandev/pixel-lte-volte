/*
 * Based on Pixel-Tailor-CN/TensorIMS LoopbackConnection (Apache-2.0).
 * Modified for Android 16/17: connects to the mDNS-resolved local interface IP first,
 * falling back to 127.0.0.1 only when non-loopback self-connect is refused.
 */
package dev.taehwan.pixellte.adb

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.Closeable
import java.io.IOException
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.SSLSocket

internal class LocalAdbConnection(private val endpoint: AdbEndpoint) : Closeable {
    @Volatile
    private var raw: Socket = Socket()

    @Volatile
    private var tls: SSLSocket? = null

    @Volatile
    private var closed = false

    fun connect(): Socket {
        check(!closed) { "Connection already closed" }
        try {
            return openSocket(endpoint.address)
        } catch (primaryFailure: ConnectException) {
            if (closed || endpoint.address.isLoopbackAddress) throw primaryFailure
            runCatching { raw.close() }
            raw = Socket()
            return openSocket(InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1)))
        }
    }

    fun upgrade(identity: AdbIdentity): SSLSocket {
        check(!closed) { "Connection already closed" }
        val connected = raw
        val host = connected.inetAddress?.hostAddress ?: endpoint.address.hostAddress ?: "127.0.0.1"
        val socket = identity.tlsContext.socketFactory
            .createSocket(connected, host, endpoint.port, true) as SSLSocket
        tls = socket
        if (closed) {
            socket.close()
            throw IOException("Connection closed")
        }
        socket.soTimeout = SOCKET_TIMEOUT_MS
        socket.enabledProtocols = arrayOf("TLSv1.3")
        socket.startHandshake()
        return socket
    }

    override fun close() {
        closed = true
        runCatching { raw.close() }
        runCatching { tls?.close() }
    }

    private fun openSocket(target: InetAddress): Socket {
        val candidate = raw
        candidate.tcpNoDelay = true
        candidate.soTimeout = SOCKET_TIMEOUT_MS
        candidate.connect(InetSocketAddress(target, endpoint.port), SOCKET_TIMEOUT_MS)
        if (closed) {
            candidate.close()
            throw IOException("Connection closed")
        }
        return candidate
    }

    companion object {
        private const val SOCKET_TIMEOUT_MS = 8_000
    }
}

internal suspend fun <T> withAdbNetworkResource(
    resource: Closeable,
    timeoutMillis: Long = 30_000L,
    block: () -> T,
): T = coroutineScope {
    val work = async(Dispatchers.IO) { block() }
    try {
        withTimeout(timeoutMillis) { work.await() }
    } finally {
        resource.close()
        withContext(NonCancellable) { work.join() }
    }
}

/*
 * Based on Pixel-Tailor-CN/TensorIMS AdbServiceDiscovery & AdbResolveQueue (Apache-2.0).
 * Never writes Settings.Global adb_wifi_enabled (avoids Android 17 MANAGE_DEBUGGING crash).
 */
package dev.taehwan.pixellte.adb

import android.content.Context
import android.net.nsd.NsdManager
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.InetAddress
import java.net.NetworkInterface

internal open class AdbDiscoveryException(message: String, cause: Throwable? = null) :
    IOException(message, cause)

internal class AdbDiscoveryPermissionException :
    AdbDiscoveryException("Local network discovery permission denied")

internal class AdbServiceDiscovery(context: Context) {
    private val appContext = context.applicationContext

    suspend fun findEndpoint(kind: AdbServiceKind, timeoutMillis: Long = 15_000L): AdbEndpoint {
        require(timeoutMillis in 1..120_000L)
        return withContext(Dispatchers.Main.immediate) {
            withTimeout(timeoutMillis) {
                val multicast = acquireMulticastLock()
                try {
                    suspendCancellableCoroutine { continuation ->
                        val session = AdbDiscoverySession(
                            kind = kind,
                            driver = sharedDriver(appContext),
                            selectLocalAddress = ::selectLocalAddress,
                        ) { outcome ->
                            if (continuation.isActive) continuation.resumeWith(outcome)
                        }
                        continuation.invokeOnCancellation {
                            if (Looper.myLooper() == mainHandler.looper) session.cancel()
                            else mainHandler.post { session.cancel() }
                        }
                        if (continuation.isActive) session.start() else session.cancel()
                    }
                } finally {
                    multicast?.let { if (it.isHeld) it.release() }
                }
            }
        }
    }

    private fun acquireMulticastLock(): WifiManager.MulticastLock? {
        val wifi = appContext.getSystemService(WifiManager::class.java) ?: return null
        return wifi.createMulticastLock("PixelLTE:adb-discovery").apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    companion object {
        private val mainHandler = Handler(Looper.getMainLooper())
        private var cachedDriver: AndroidAdbDiscoveryDriver? = null

        private fun sharedDriver(context: Context): AndroidAdbDiscoveryDriver =
            cachedDriver ?: AndroidAdbDiscoveryDriver(
                context.getSystemService(NsdManager::class.java),
                mainHandler,
            ).also { cachedDriver = it }

        private fun selectLocalAddress(candidates: List<InetAddress>): InetAddress? = runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.asSequence()
                ?.flatMap { it.inetAddresses.asSequence() }
                ?.toList()
                .orEmpty()
            AdbEndpoint.selectPreferredAddress(candidates, interfaces)
        }.getOrNull()
    }
}

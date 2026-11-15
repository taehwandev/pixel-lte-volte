/*
 * Based on Pixel-Tailor-CN/TensorIMS AdbDiscoverySession (Apache-2.0).
 */
package dev.taehwan.pixellte.adb

import java.net.InetAddress
import java.util.Locale

internal enum class AdbServiceKind(val serviceType: String) {
    PAIRING("_adb-tls-pairing._tcp"),
    CONNECT("_adb-tls-connect._tcp"),
    ;

    fun matches(rawType: String): Boolean =
        rawType.removePrefix(".").trimEnd('.').lowercase(Locale.ROOT) == serviceType
}

internal data class AdbDiscoveredService(
    val name: String,
    val type: String,
    val network: Any? = null,
    val port: Int = 0,
    val addresses: List<InetAddress> = emptyList(),
    val platformInfo: Any? = null,
) {
    val key: Key
        get() = Key(
            name = name,
            type = type.removePrefix(".").trimEnd('.').lowercase(Locale.ROOT),
            network = network,
        )

    data class Key(val name: String, val type: String, val network: Any?)
}

internal interface AdbDiscoveryDriver {
    fun interface Cancellation {
        fun cancel()
    }

    interface Listener {
        fun found(service: AdbDiscoveredService)
        fun lost(service: AdbDiscoveredService)
        fun failed(failure: Exception)
    }

    fun discover(kind: AdbServiceKind, listener: Listener): Cancellation
    fun resolve(
        service: AdbDiscoveredService,
        result: (Result<AdbDiscoveredService>) -> Unit,
    ): Cancellation

    fun later(delayMillis: Long, action: () -> Unit): Cancellation
}

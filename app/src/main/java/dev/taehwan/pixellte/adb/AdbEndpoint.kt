/*
 * Based on Pixel-Tailor-CN/TensorIMS & RikkaApps/Shizuku (Apache-2.0).
 * Modified for Android 16/17 Wireless Debugging: selects mDNS-resolved device LAN IP
 * ahead of 127.0.0.1 loopback so Android 17 wireless adbd accepts local pairing/connect.
 */
package dev.taehwan.pixellte.adb

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

data class AdbEndpoint(
    val address: InetAddress,
    val port: Int,
) {
    init {
        require(validPort(port)) { "Invalid ADB port: $port" }
    }

    companion object {
        fun validPort(port: Int): Boolean = port in 1..65535

        fun validPairCode(code: String): Boolean =
            code.length == 6 && code.all { it in '0'..'9' }

        fun loopback(port: Int): AdbEndpoint =
            AdbEndpoint(InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1)), port)

        fun belongsToDevice(
            candidate: InetAddress,
            deviceAddresses: Iterable<InetAddress>,
        ): Boolean {
            if (candidate.isAnyLocalAddress || candidate.isMulticastAddress) return false
            if (candidate.isLoopbackAddress) return true
            return deviceAddresses.any { candidate.address.contentEquals(it.address) }
        }

        /**
         * Selects the best device-owned address advertised by Wireless Debugging mDNS.
         * Android 17 rejects 127.0.0.1 loopback for wireless pairing/connect, so a verified
         * local Wi-Fi/LAN IPv4 address is preferred over loopback.
         */
        fun selectPreferredAddress(
            serviceAddresses: List<InetAddress>,
            deviceAddresses: Iterable<InetAddress>,
        ): InetAddress? {
            val localList = deviceAddresses.toList()
            val owned = serviceAddresses
                .filter { belongsToDevice(it, localList) }
                .map { bindIpv6ScopeIfNeeded(it, localList) }
            if (owned.isEmpty()) return null
            return owned.minByOrNull(::addressRank)
        }

        private fun bindIpv6ScopeIfNeeded(
            candidate: InetAddress,
            localList: List<InetAddress>,
        ): InetAddress {
            if (candidate !is Inet6Address || !candidate.isLinkLocalAddress || candidate.scopeId != 0) {
                return candidate
            }
            val matched = localList.filterIsInstance<Inet6Address>().firstOrNull {
                it.scopeId != 0 && it.address.contentEquals(candidate.address)
            } ?: return candidate
            return runCatching {
                Inet6Address.getByAddress(null, candidate.address, matched.scopeId)
            }.getOrDefault(candidate)
        }

        private fun addressRank(address: InetAddress): Int = when {
            address is Inet4Address && !address.isLoopbackAddress && !address.isLinkLocalAddress -> 0
            address is Inet6Address && !address.isLoopbackAddress && !address.isLinkLocalAddress -> 1
            address is Inet4Address && !address.isLoopbackAddress -> 2
            address is Inet6Address && !address.isLoopbackAddress -> 3
            address is Inet4Address && address.isLoopbackAddress -> 4
            else -> 5
        }
    }
}

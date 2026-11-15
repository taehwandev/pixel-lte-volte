package dev.taehwan.pixellte.adb

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress

class AdbEndpointSelectionTest {
    @Test
    fun prefersDeviceLanIpv4OverLoopbackForAndroid17Compatibility() {
        val lanIpv4 = InetAddress.getByAddress(byteArrayOf(192.toByte(), 168.toByte(), 0, 24))
        val loopback = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        val foreignLan = InetAddress.getByAddress(byteArrayOf(192.toByte(), 168.toByte(), 0, 99))

        val selected = AdbEndpoint.selectPreferredAddress(
            serviceAddresses = listOf(loopback, foreignLan, lanIpv4),
            deviceAddresses = listOf(loopback, lanIpv4),
        )

        assertEquals(lanIpv4, selected)
    }

    @Test
    fun rejectsForeignDeviceAddressesToPreventCrossDevicePairing() {
        val ownLan = InetAddress.getByAddress(byteArrayOf(192.toByte(), 168.toByte(), 0, 24))
        val neighborLan = InetAddress.getByAddress(byteArrayOf(192.toByte(), 168.toByte(), 0, 77))

        val selected = AdbEndpoint.selectPreferredAddress(
            serviceAddresses = listOf(neighborLan),
            deviceAddresses = listOf(ownLan),
        )

        assertNull(selected)
    }

    @Test
    fun fallsBackToLoopbackWhenOnlyLoopbackIsAdvertised() {
        val loopback = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
        val selected = AdbEndpoint.selectPreferredAddress(
            serviceAddresses = listOf(loopback),
            deviceAddresses = emptyList(),
        )
        assertEquals(loopback, selected)
    }

    @Test
    fun encodesAndDecodesAdbAndPairingWireFrames() {
        val payload = "shell:id\u0000".toByteArray(Charsets.UTF_8)
        val encoded = AdbFrame(AdbFrame.OPEN, 1, 0, payload).encode()
        val decoded = AdbFrame.read(ByteArrayInputStream(encoded))
        assertEquals(AdbFrame.OPEN, decoded.command)
        assertEquals(1, decoded.arg0)
        assertArrayEquals(payload, decoded.payload)

        val pairBytes = ByteArray(32) { (it + 1).toByte() }
        val pairEncoded = PairingFrame(0, pairBytes).encode()
        val pairDecoded = PairingFrame.read(ByteArrayInputStream(pairEncoded), 0)
        assertEquals(0, pairDecoded.type)
        assertArrayEquals(pairBytes, pairDecoded.payload)
    }

    @Test
    fun pairingExchangeRejectsInvalidPairingCodeDecryptFailure() {
        val peerSpake = PairingFrame(0, ByteArray(32) { 7 }).encode()
        val peerEncrypted = PairingFrame(1, ByteArray(64) { 9 }).encode()
        val input = ByteArrayInputStream(peerSpake + peerEncrypted)
        val output = ByteArrayOutputStream()
        val fakeCipher = object : PairingCipher {
            override fun message(): ByteArray = ByteArray(32) { 1 }
            override fun initCipher(peer: ByteArray): Boolean = true
            override fun encrypt(data: ByteArray): ByteArray = ByteArray(64) { 2 }
            override fun decrypt(data: ByteArray): ByteArray? = null
            override fun close() = Unit
        }
        try {
            AdbPairingClient.exchange(input, output, "pubkey".toByteArray(), fakeCipher)
            fail("Expected InvalidPairingCodeException")
        } catch (_: InvalidPairingCodeException) {
        }
    }

    @Test
    fun createsHardenedBootstrapCommands() {
        val signer = "a".repeat(64)
        val challenge = "b".repeat(64)
        val wireless = AdbTlsClient.createWirelessCommand(
            userId = 0,
            uid = 10234,
            versionCode = 1L,
            signer = signer,
            challenge = challenge,
            apkPath = "/data/app/~~abc==/dev.taehwan.pixellte-xyz==/base.apk",
        )
        assertTrue(wireless.contains("dev.taehwan.pixellte.bridge.BridgeServerMain"))

        val usb = AdbTlsClient.createUsbCommand(
            starterPath = "/data/app/~~abc==/dev.taehwan.pixellte-xyz==/lib/arm64/libpixellte_starter.so",
            userId = 0,
        )
        assertEquals(
            "adb shell /data/app/~~abc==/dev.taehwan.pixellte-xyz==/lib/arm64/libpixellte_starter.so --user 0",
            usb,
        )
    }
}

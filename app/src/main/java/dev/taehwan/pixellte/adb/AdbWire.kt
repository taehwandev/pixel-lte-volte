/*
 * Based on RikkaApps/Shizuku & Pixel-Tailor-CN/TensorIMS ADB wire framing (Apache-2.0).
 */
package dev.taehwan.pixellte.adb

import java.io.DataInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal open class AdbProtocolException(message: String = "Invalid ADB protocol") : IOException(message)

internal class AdbServiceRejectedException : AdbProtocolException("ADB service rejected")

internal data class AdbFrame(
    val command: Int,
    val arg0: Int,
    val arg1: Int,
    val payload: ByteArray = byteArrayOf(),
) {
    fun encode(): ByteArray {
        require(payload.size <= MAX_PAYLOAD)
        return ByteBuffer.allocate(24 + payload.size)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(command)
            .putInt(arg0)
            .putInt(arg1)
            .putInt(payload.size)
            .putInt(checksum(payload))
            .putInt(command.inv())
            .put(payload)
            .array()
    }

    companion object {
        const val CNXN = 0x4e584e43
        const val STLS = 0x534c5453
        const val OPEN = 0x4e45504f
        const val OKAY = 0x59414b4f
        const val CLSE = 0x45534c43
        const val WRTE = 0x45545257
        const val VERSION = 0x01000000
        const val MAX_PAYLOAD = 4096
        private val COMMANDS = setOf(CNXN, STLS, OPEN, OKAY, CLSE, WRTE)

        fun read(input: InputStream): AdbFrame {
            val stream = DataInputStream(input)
            val header = ByteBuffer.wrap(ByteArray(24).also(stream::readFully))
                .order(ByteOrder.LITTLE_ENDIAN)
            val command = header.int
            val arg0 = header.int
            val arg1 = header.int
            val size = header.int
            val expectedChecksum = header.int
            val magic = header.int
            if (command !in COMMANDS || magic != command.inv() || size !in 0..MAX_PAYLOAD) {
                throw AdbProtocolException()
            }
            val payload = ByteArray(size).also(stream::readFully)
            if (checksum(payload) != expectedChecksum) throw AdbProtocolException()
            return AdbFrame(command, arg0, arg1, payload)
        }

        private fun checksum(data: ByteArray): Int = data.sumOf { it.toInt() and 0xff }
    }
}

internal data class PairingFrame(
    val type: Int,
    val payload: ByteArray,
) {
    fun encode(): ByteArray {
        require(type in 0..1 && payload.size in 1..MAX_PAYLOAD)
        return ByteBuffer.allocate(6 + payload.size)
            .order(ByteOrder.BIG_ENDIAN)
            .put(1.toByte())
            .put(type.toByte())
            .putInt(payload.size)
            .put(payload)
            .array()
    }

    companion object {
        const val PEER_INFO_SIZE = 8192
        const val MAX_PAYLOAD = PEER_INFO_SIZE * 2

        fun read(input: InputStream, expectedType: Int): PairingFrame {
            val stream = DataInputStream(input)
            val header = ByteBuffer.wrap(ByteArray(6).also(stream::readFully))
                .order(ByteOrder.BIG_ENDIAN)
            val version = header.get().toInt()
            val actualType = header.get().toInt()
            val size = header.int
            if (version != 1 || actualType !in 0..1 || actualType != expectedType || size !in 1..MAX_PAYLOAD) {
                throw AdbProtocolException()
            }
            return PairingFrame(actualType, ByteArray(size).also(stream::readFully))
        }
    }
}

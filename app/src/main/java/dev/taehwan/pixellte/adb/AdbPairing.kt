/*
 * Based on RikkaApps/Shizuku & Pixel-Tailor-CN/TensorIMS SPAKE2 pairing client (Apache-2.0).
 */
package dev.taehwan.pixellte.adb

import moe.shizuku.manager.adb.PairingContext
import org.lsposed.hiddenapibypass.LSPass
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.lang.reflect.InvocationTargetException
import javax.net.ssl.SSLSocket

internal interface PairingCipher : Closeable {
    fun message(): ByteArray
    fun initCipher(peer: ByteArray): Boolean
    fun encrypt(data: ByteArray): ByteArray?
    fun decrypt(data: ByteArray): ByteArray?
}

internal class InvalidPairingCodeException : IOException("Pairing authentication failed")

internal class AdbPairingClient(
    private val connection: LocalAdbConnection,
    private val identity: AdbIdentity,
) {
    fun pair(code: String) {
        require(AdbEndpoint.validPairCode(code)) { "Invalid 6-digit pairing code" }
        val publicKey = identity.adbPublicKey
        connection.connect()
        val tls = connection.upgrade(identity)
        val codeBytes = code.toByteArray(Charsets.US_ASCII)
        var exported: ByteArray? = null
        var password: ByteArray? = null
        try {
            exported = exportTlsKeyingMaterial(tls)
            password = codeBytes + exported
            NativePairingCipher(PairingContext(password)).use { cipher ->
                exchange(tls.inputStream, tls.outputStream, publicKey, cipher)
            }
        } finally {
            codeBytes.fill(0)
            exported?.fill(0)
            password?.fill(0)
        }
    }

    private class NativePairingCipher(private val context: PairingContext) : PairingCipher {
        override fun message(): ByteArray = context.message()
        override fun initCipher(peer: ByteArray): Boolean = context.initCipher(peer)
        override fun encrypt(data: ByteArray): ByteArray? = context.encrypt(data)
        override fun decrypt(data: ByteArray): ByteArray? = context.decrypt(data)
        override fun close() = context.close()
    }

    companion object {
        const val SPAKE2_MAX_MESSAGE_SIZE = 32
        private const val EXPORTER_LABEL = "adb-label\u0000"
        private const val EXPORTER_KEY_SIZE = 64

        internal fun exchange(
            input: InputStream,
            output: OutputStream,
            publicKey: ByteArray,
            pairing: PairingCipher,
        ) {
            val clientMsg = pairing.message()
            if (clientMsg.size !in 1..SPAKE2_MAX_MESSAGE_SIZE) throw AdbProtocolException()
            output.write(PairingFrame(0, clientMsg).encode())
            output.flush()

            val peerMsg = PairingFrame.read(input, 0).payload
            if (peerMsg.size > SPAKE2_MAX_MESSAGE_SIZE || !pairing.initCipher(peerMsg)) {
                throw AdbProtocolException()
            }
            if (publicKey.isEmpty() || publicKey.size >= PairingFrame.PEER_INFO_SIZE) {
                throw AdbProtocolException()
            }

            val peerInfo = ByteArray(PairingFrame.PEER_INFO_SIZE)
            publicKey.copyInto(peerInfo, 1)
            val encrypted = try {
                pairing.encrypt(peerInfo) ?: throw AdbProtocolException()
            } finally {
                peerInfo.fill(0)
            }
            output.write(PairingFrame(1, encrypted).encode())
            output.flush()

            val peerEncrypted = PairingFrame.read(input, 1).payload
            val response = pairing.decrypt(peerEncrypted) ?: throw InvalidPairingCodeException()
            try {
                if (response.size != PairingFrame.PEER_INFO_SIZE ||
                    response[0].toInt() != 1 ||
                    response[1] == 0.toByte()
                ) {
                    throw AdbProtocolException()
                }
            } finally {
                response.fill(0)
            }
        }

        private fun exportTlsKeyingMaterial(socket: SSLSocket): ByteArray {
            val conscryptClass = Class.forName("com.android.org.conscrypt.Conscrypt")
            val params = arrayOf(
                SSLSocket::class.java,
                String::class.java,
                ByteArray::class.java,
                Int::class.javaPrimitiveType!!,
            )
            val method = try {
                conscryptClass.getDeclaredMethod("exportKeyingMaterial", *params)
            } catch (_: NoSuchMethodException) {
                LSPass.getDeclaredMethod(conscryptClass, "exportKeyingMaterial", *params)
            }
            method.isAccessible = true
            val material = try {
                method.invoke(null, socket, EXPORTER_LABEL, null, EXPORTER_KEY_SIZE) as? ByteArray
            } catch (failure: InvocationTargetException) {
                throw failure.targetException
            } ?: throw IOException("TLS exporter unavailable")
            if (material.size != EXPORTER_KEY_SIZE) {
                material.fill(0)
                throw AdbProtocolException()
            }
            return material
        }
    }
}

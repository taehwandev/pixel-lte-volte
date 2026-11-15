/*
 * Based on RikkaApps/Shizuku AdbClient & Pixel-Tailor-CN/TensorIMS AdbTlsClient (Apache-2.0).
 */
package dev.taehwan.pixellte.adb

import dev.taehwan.pixellte.bridge.BridgeConstants
import java.io.InputStream
import java.io.OutputStream

internal class AdbTlsClient(
    private val connection: LocalAdbConnection,
    private val identity: AdbIdentity,
) {
    fun bootstrap(command: String) {
        val raw = connection.connect()
        val hello = AdbFrame(
            AdbFrame.CNXN,
            AdbFrame.VERSION,
            AdbFrame.MAX_PAYLOAD,
            "host::\u0000".toByteArray(),
        )
        raw.outputStream.write(hello.encode())
        raw.outputStream.flush()
        val greeting = AdbFrame.read(raw.inputStream)
        if (greeting.command != AdbFrame.STLS ||
            greeting.arg0 != AdbFrame.VERSION ||
            greeting.payload.isNotEmpty()
        ) {
            throw AdbProtocolException()
        }
        raw.outputStream.write(AdbFrame(AdbFrame.STLS, AdbFrame.VERSION, 0).encode())
        raw.outputStream.flush()
        val tls = connection.upgrade(identity)
        bootstrapSession(tls.inputStream, tls.outputStream, command)
    }

    companion object {
        private val HEX_64 = Regex("[0-9a-f]{64}")
        private val STARTER_PATH = Regex(
            "^/data/app/[A-Za-z0-9._=~-]+/(?:[A-Za-z0-9._=~-]+/)?lib/(arm64|x86_64)/libpixellte_starter\\.so$",
        )

        fun createWirelessCommand(
            userId: Int,
            uid: Int,
            versionCode: Long,
            signer: String,
            challenge: String,
            apkPath: String,
        ): String {
            require(userId >= 0 && uid >= 10000 && uid / 100000 == userId && versionCode > 0)
            require(HEX_64.matches(signer) && HEX_64.matches(challenge))
            require(apkPath.startsWith("/data/app/") && apkPath.endsWith(".apk"))
            require(apkPath.split('/').none { it == "." || it == ".." })
            val args = listOf(
                userId.toString(),
                uid.toString(),
                versionCode.toString(),
                signer,
                challenge,
                apkPath,
            ).joinToString(" ", transform = ::shellQuote)
            val processName = "${BridgeConstants.PACKAGE_NAME}:embedded:$userId"
            return "trap '' HUP; CLASSPATH=${shellQuote(apkPath)} /system/bin/setsid " +
                "/system/bin/app_process /system/bin --nice-name=${shellQuote(processName)} " +
                "dev.taehwan.pixellte.bridge.BridgeServerMain $args </dev/null >/dev/null 2>&1 &"
        }

        fun createUsbCommand(starterPath: String, userId: Int): String {
            require(STARTER_PATH.matches(starterPath)) { "Invalid installed starter path" }
            require(userId in 0..10_000) { "Invalid Android user ID" }
            return "adb shell $starterPath --user $userId"
        }

        internal fun bootstrapSession(input: InputStream, output: OutputStream, command: String) {
            val connected = AdbFrame.read(input)
            if (connected.command != AdbFrame.CNXN ||
                connected.arg0 < AdbFrame.VERSION ||
                connected.arg1 <= 0
            ) {
                throw AdbProtocolException()
            }
            val service = "shell:$command\u0000".toByteArray(Charsets.UTF_8)
            if (service.size > minOf(connected.arg1, AdbFrame.MAX_PAYLOAD)) {
                throw AdbProtocolException()
            }
            output.write(AdbFrame(AdbFrame.OPEN, 1, 0, service).encode())
            output.flush()
            val open = AdbFrame.read(input)
            if (open.command == AdbFrame.CLSE && open.arg0 == 0 && open.arg1 == 1 && open.payload.isEmpty()) {
                throw AdbServiceRejectedException()
            }
            if (open.command != AdbFrame.OKAY || open.arg0 <= 0 || open.arg1 != 1 || open.payload.isNotEmpty()) {
                throw AdbProtocolException()
            }
            drainStream(input, output, open.arg0)
        }

        private fun drainStream(input: InputStream, output: OutputStream, remoteId: Int) {
            var receivedBytes = 0
            while (true) {
                val frame = AdbFrame.read(input)
                if (frame.arg1 != 1) throw AdbProtocolException()
                when (frame.command) {
                    AdbFrame.WRTE -> {
                        if (frame.arg0 != remoteId) throw AdbProtocolException()
                        receivedBytes += frame.payload.size
                        if (receivedBytes > 65_536) throw AdbProtocolException()
                        output.write(AdbFrame(AdbFrame.OKAY, 1, remoteId).encode())
                        output.flush()
                    }
                    AdbFrame.CLSE -> {
                        if ((frame.arg0 != 0 && frame.arg0 != remoteId) || frame.payload.isNotEmpty()) {
                            throw AdbProtocolException()
                        }
                        output.write(AdbFrame(AdbFrame.CLSE, 1, remoteId).encode())
                        output.flush()
                        return
                    }
                    else -> throw AdbProtocolException()
                }
            }
        }

        private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
    }
}

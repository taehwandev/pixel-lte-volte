/*
 * Based on Pixel-Tailor-CN/TensorIMS EmbeddedLauncher (Apache-2.0).
 * Connects to mDNS-resolved AdbEndpoint (supporting Android 17 LAN IP Wireless ADB).
 */
package dev.taehwan.pixellte.bridge

import android.content.Context
import android.os.Process
import dev.taehwan.pixellte.BuildConfig
import dev.taehwan.pixellte.adb.AdbEndpoint
import dev.taehwan.pixellte.adb.AdbIdentity
import dev.taehwan.pixellte.adb.AdbPairingClient
import dev.taehwan.pixellte.adb.AdbTlsClient
import dev.taehwan.pixellte.adb.LocalAdbConnection
import dev.taehwan.pixellte.adb.withAdbNetworkResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.security.SecureRandom
import kotlin.coroutines.coroutineContext

internal class BridgeLauncher(context: Context) {
    private val appContext = context.applicationContext

    suspend fun pair(endpoint: AdbEndpoint, code: String): String? = BridgeLaunchGuard.runExclusive("pair") {
        if (!AdbEndpoint.validPairCode(code)) return@runExclusive "6자리 숫자 페어링 코드를 입력해 주세요."
        val connection = LocalAdbConnection(endpoint)
        withAdbNetworkResource(connection) {
            AdbPairingClient(connection, AdbIdentity.load(appContext, pairing = true)).pair(code)
        }
        null
    }

    suspend fun startWireless(endpoint: AdbEndpoint): String? = BridgeLaunchGuard.runExclusive("wireless-connect") {
        if (BridgeConnectionStore.currentServer() != null) return@runExclusive null
        val challenge = randomChallengeHex()
        val command = withContext(Dispatchers.IO) { buildWirelessBootstrapCommand(challenge) }
        BridgeConnectionStore.expect(challenge, allowUsbClaim = false, timeoutMs = 20_000L)
        try {
            try {
                val connection = LocalAdbConnection(endpoint)
                withAdbNetworkResource(connection) {
                    AdbTlsClient(connection, AdbIdentity.load(appContext, pairing = false)).bootstrap(command)
                }
            } catch (failure: Exception) {
                coroutineContext.ensureActive()
                if (BridgeConnectionStore.isChallengeAccepted(challenge)) return@runExclusive null
                throw failure
            }
            withTimeout(15_000L) {
                while (!BridgeConnectionStore.isChallengeAccepted(challenge)) delay(100L)
            }
            null
        } finally {
            BridgeConnectionStore.clearPendingIfUnaccepted(challenge)
        }
    }

    suspend fun waitForUsbBootstrap(onCommandReady: (String) -> Unit): String? = BridgeLaunchGuard.runExclusive("usb-wait") {
        if (BridgeConnectionStore.currentServer() != null) return@runExclusive null
        val identity = InstalledAppIdentity.read(appContext)
        check(identity.uid == Process.myUid() && identity.versionCode == BuildConfig.VERSION_CODE.toLong())
        val starterFile = File(identity.nativeLibDir, BridgeConstants.NATIVE_STARTER_NAME).canonicalFile
        check(starterFile.isFile && starterFile.canExecute()) { "내장 네이티브 스타터 파일을 찾을 수 없습니다." }
        val challenge = randomChallengeHex()
        val timeoutMs = 120_000L
        BridgeConnectionStore.expect(challenge, allowUsbClaim = true, timeoutMs = timeoutMs)
        try {
            onCommandReady(AdbTlsClient.createUsbCommand(starterFile.path, identity.userId))
            withTimeout(timeoutMs) {
                while (!BridgeConnectionStore.isChallengeAccepted(challenge)) delay(150L)
            }
            null
        } finally {
            BridgeConnectionStore.clearPendingIfUnaccepted(challenge)
        }
    }

    private fun buildWirelessBootstrapCommand(challenge: String): String {
        val identity = InstalledAppIdentity.read(appContext)
        check(identity.uid == Process.myUid() && identity.versionCode == BuildConfig.VERSION_CODE.toLong())
        return AdbTlsClient.createWirelessCommand(
            userId = identity.userId,
            uid = identity.uid,
            versionCode = identity.versionCode,
            signer = identity.signer.split(',').single(),
            challenge = challenge,
            apkPath = identity.apkPath,
        )
    }

    private fun randomChallengeHex(): String =
        ByteArray(32).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }
}

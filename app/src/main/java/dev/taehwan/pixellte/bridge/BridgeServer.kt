/*
 * Based on Pixel-Tailor-CN/TensorIMS EmbeddedServer (Apache-2.0).
 * Runs in app_process (UID 2000/0) and dispatches TelephonyBrokerInstrumentation in app UID.
 */
package dev.taehwan.pixellte.bridge

import android.content.Context
import android.os.Binder
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import java.util.UUID
import java.util.concurrent.Executors

internal class BridgeServer(
    private val context: Context,
    private val identity: InstalledAppIdentity,
    private val expectedChallenge: String,
    private val exitOwnedProcess: () -> Unit,
) : IEmbeddedServer.Stub() {
    private val lock = Any()
    private val instanceId = UUID.randomUUID().toString()
    private val worker = Executors.newSingleThreadExecutor()
    private val dispatcher = BridgeBrokerDispatcher(context, identity)
    private var handshaken = false
    private var activeOperationId: String? = null
    private var clientToken: IBinder? = null
    private var lastActivityMs = SystemClock.elapsedRealtime()
    private var clientDead = false

    private val deathRecipient = IBinder.DeathRecipient {
        synchronized(lock) { clientDead = true }
    }

    override fun handshake(challenge: String, token: IBinder): Bundle = synchronized(lock) {
        authenticateCaller()
        check(!handshaken && challenge == expectedChallenge) { "AUTH_FAILED: invalid challenge" }
        handshaken = true
        lastActivityMs = SystemClock.elapsedRealtime()
        token.linkToDeath(deathRecipient, 0)
        clientToken = token
        Bundle().apply {
            putString(BridgeConstants.KEY_CHALLENGE, challenge)
            putString(BridgeConstants.KEY_INSTANCE_ID, instanceId)
            putInt(BridgeConstants.KEY_RUNTIME_UID, Process.myUid())
            putLong(BridgeConstants.KEY_VERSION_CODE, identity.versionCode)
            putString(BridgeConstants.KEY_SIGNER, identity.signer)
        }
    }

    override fun execute(request: Bundle, callback: IEmbeddedResult) {
        authenticateCaller()
        val operationId = requireNotNull(request.getString(BridgeConstants.KEY_OPERATION_ID))
        synchronized(lock) {
            check(handshaken && !clientDead) { "AUTH_FAILED: session inactive" }
            check(activeOperationId == null) { "OPERATION_BUSY" }
            activeOperationId = operationId
            lastActivityMs = SystemClock.elapsedRealtime()
        }
        worker.execute { dispatcher.dispatch(operationId, Bundle(request), callback, ::completeOperation) }
    }

    override fun shutdownOwnedServer(requestedInstanceId: String): Boolean = synchronized(lock) {
        authenticateCaller()
        if (requestedInstanceId != instanceId || activeOperationId != null) return false
        clientToken?.let { runCatching { it.unlinkToDeath(deathRecipient, 0) } }
        clientToken = null
        Handler(Looper.getMainLooper()).postDelayed({ exitOwnedProcess() }, 150L)
        true
    }

    fun checkIdleLease() {
        val shouldExit = synchronized(lock) {
            val now = SystemClock.elapsedRealtime()
            (!handshaken && now - lastActivityMs > HANDSHAKE_TIMEOUT_MS) ||
                (clientDead && activeOperationId == null) ||
                (activeOperationId == null && now - lastActivityMs > IDLE_LEASE_MS)
        }
        if (shouldExit) exitOwnedProcess()
    }

    private fun completeOperation(operationId: String, callback: IEmbeddedResult, reply: Bundle) {
        synchronized(lock) {
            if (activeOperationId == operationId) activeOperationId = null
            lastActivityMs = SystemClock.elapsedRealtime()
        }
        runCatching { callback.onResult(operationId, reply) }
    }

    private fun authenticateCaller() {
        identity.requireCurrent(context, Binder.getCallingUid())
    }

    companion object {
        private const val HANDSHAKE_TIMEOUT_MS = 25_000L
        private const val IDLE_LEASE_MS = 30 * 60 * 1000L
    }
}

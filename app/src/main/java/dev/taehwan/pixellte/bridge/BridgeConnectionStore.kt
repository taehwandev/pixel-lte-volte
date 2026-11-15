/*
 * Based on Pixel-Tailor-CN/TensorIMS EmbeddedConnection (Apache-2.0).
 */
package dev.taehwan.pixellte.bridge

import android.content.Context
import android.os.Binder
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal object BridgeConnectionStore {
    private val lock = Any()
    private val clientToken = Binder()
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private var pendingChallenge: String? = null
    private var usbClaimable = false
    private var expectedUntilMs = 0L
    private var acceptedChallenge: String? = null
    private var server: IEmbeddedServer? = null
    private var instanceId: String? = null
    private var deathRecipient: IBinder.DeathRecipient? = null

    fun currentServer(): IEmbeddedServer? = synchronized(lock) {
        server?.takeIf { it.asBinder().isBinderAlive }
    }

    fun isChallengeAccepted(challenge: String): Boolean = synchronized(lock) {
        acceptedChallenge == challenge && server?.asBinder()?.isBinderAlive == true
    }

    fun expect(challenge: String, allowUsbClaim: Boolean, timeoutMs: Long) = synchronized(lock) {
        require(challenge.matches(Regex("[a-f0-9]{64}")))
        detachLocked(shutdownRemote = false)
        pendingChallenge = challenge
        usbClaimable = allowUsbClaim
        expectedUntilMs = SystemClock.elapsedRealtime() + timeoutMs
        acceptedChallenge = null
    }

    fun claimUsbChallenge(): Bundle = synchronized(lock) {
        val challenge = pendingChallenge
        val valid = challenge != null &&
            usbClaimable &&
            server == null &&
            SystemClock.elapsedRealtime() < expectedUntilMs
        check(valid) { "AUTH_FAILED: no USB wait active" }
        usbClaimable = false
        Bundle().apply {
            putBoolean("accepted", true)
            putString(BridgeConstants.KEY_CHALLENGE, challenge)
        }
    }

    fun accept(context: Context, callerUid: Int, challenge: String, binder: IBinder): Boolean = synchronized(lock) {
        require(callerUid == 0 || callerUid == 2000)
        if (pendingChallenge != challenge || SystemClock.elapsedRealtime() > expectedUntilMs) return false
        pendingChallenge = null
        usbClaimable = false
        val candidate = IEmbeddedServer.Stub.asInterface(binder)
        val reply = candidate.handshake(challenge, clientToken)
        val identity = InstalledAppIdentity.read(context)
        val verified = reply.getString(BridgeConstants.KEY_CHALLENGE) == challenge &&
            reply.getInt(BridgeConstants.KEY_RUNTIME_UID, -1) == callerUid &&
            reply.getLong(BridgeConstants.KEY_VERSION_CODE, -1L) == identity.versionCode &&
            reply.getString(BridgeConstants.KEY_SIGNER) == identity.signer &&
            !reply.getString(BridgeConstants.KEY_INSTANCE_ID).isNullOrBlank()
        check(verified) { "AUTH_FAILED: server handshake mismatch" }
        val recipient = IBinder.DeathRecipient {
            synchronized(lock) { if (server?.asBinder() == binder) detachLocked(shutdownRemote = false) }
        }
        binder.linkToDeath(recipient, 0)
        server = candidate
        instanceId = reply.getString(BridgeConstants.KEY_INSTANCE_ID)
        acceptedChallenge = challenge
        deathRecipient = recipient
        _connected.value = true
        true
    }

    fun clearPendingIfUnaccepted(challenge: String) = synchronized(lock) {
        if (pendingChallenge == challenge) {
            pendingChallenge = null
            usbClaimable = false
        }
    }

    fun disconnect() = synchronized(lock) { detachLocked(shutdownRemote = true) }

    private fun detachLocked(shutdownRemote: Boolean) {
        pendingChallenge = null
        usbClaimable = false
        val existing = server
        val id = instanceId
        if (shutdownRemote && existing != null && id != null && existing.asBinder().isBinderAlive) {
            runCatching { existing.shutdownOwnedServer(id) }
        }
        deathRecipient?.let { recipient -> runCatching { existing?.asBinder()?.unlinkToDeath(recipient, 0) } }
        server = null
        instanceId = null
        deathRecipient = null
        acceptedChallenge = null
        _connected.value = false
    }
}

/*
 * Based on Pixel-Tailor-CN/TensorIMS ShellPermissionDelegation & SessionInstrumentation (Apache-2.0).
 * Includes Android 17 (API 37) stopDelegateShellPermissionIdentity(int uid) compatibility fallback.
 */
package dev.taehwan.pixellte.bridge

import android.content.Context
import android.os.Binder
import android.util.Log

internal class PrivilegeSessionImpl(
    private val context: Context,
    private val identity: InstalledAppIdentity,
    private val operationId: String,
) : IPrivilegeSession.Stub() {
    private val lock = Any()
    private var delegated = false
    private var closed = false

    override fun beginDelegation(requestedOperationId: String) = synchronized(lock) {
        verifyAppCaller(requestedOperationId)
        check(!closed) { "Session already closed" }
        if (delegated) return@synchronized
        val token = Binder.clearCallingIdentity()
        try {
            PrivilegeServiceRegistry.activityManager().startDelegateShellPermissionIdentity(
                identity.uid,
                PrivilegeServiceRegistry.DELEGATED_PERMISSIONS,
            )
            delegated = true
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    override fun endDelegation(requestedOperationId: String) {
        synchronized(lock) {
            verifyAppCaller(requestedOperationId)
            stopDelegationLocked()
        }
    }

    override fun getSlotIndex(requestedOperationId: String, subId: Int): Int {
        verifyAppCaller(requestedOperationId)
        val token = Binder.clearCallingIdentity()
        return try {
            PrivilegeServiceRegistry.subscriptionService()?.getSlotIndex(subId) ?: -1
        } catch (failure: Throwable) {
            Log.w(TAG, "getSlotIndex failed (${failure.javaClass.simpleName})")
            -1
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    override fun resetIms(requestedOperationId: String, slotIndex: Int) {
        verifyAppCaller(requestedOperationId)
        require(slotIndex >= 0) { "Invalid SIM slot index" }
        val token = Binder.clearCallingIdentity()
        try {
            PrivilegeServiceRegistry.telephonyService()?.resetIms(slotIndex)
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    override fun isImsRegistered(requestedOperationId: String, subId: Int): Boolean {
        verifyAppCaller(requestedOperationId)
        val token = Binder.clearCallingIdentity()
        return try {
            PrivilegeServiceRegistry.telephonyService()?.isImsRegistered(subId) == true
        } catch (failure: Throwable) {
            Log.w(TAG, "isImsRegistered fallback (${failure.javaClass.simpleName})")
            false
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    /**
     * Restarts the modem for [slotIndex] through the real framework `ITelephony.rebootModem(int)`.
     * On Pixel 10 / Android 17 beta after a modem firmware OTA, IMS stayed in IMS_REGISTERING until a
     * RADIO_UNAVAILABLE modem restart; `resetIms` alone never completed registration. The method is
     * invoked reflectively so the compile-only `stub` ITelephony does not need to mirror it.
     */
    override fun restartModem(requestedOperationId: String, slotIndex: Int): Boolean {
        verifyAppCaller(requestedOperationId)
        require(slotIndex >= 0) { "Invalid SIM slot index" }
        val token = Binder.clearCallingIdentity()
        return try {
            val telephony = PrivilegeServiceRegistry.telephonyService() ?: return false
            val result = telephony.javaClass
                .getMethod("rebootModem", Int::class.javaPrimitiveType)
                .invoke(telephony, slotIndex)
            result as? Boolean ?: true
        } catch (failure: Throwable) {
            Log.w(TAG, "restartModem failed (${failure.javaClass.simpleName})")
            false
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    fun finishAndCleanup(): Boolean = synchronized(lock) {
        closed = true
        stopDelegationLocked()
    }

    private fun verifyAppCaller(requestedOperationId: String) {
        require(requestedOperationId == operationId) { "AUTH_FAILED: operation mismatch" }
        identity.requireCurrent(context, Binder.getCallingUid())
    }

    private fun stopDelegationLocked(): Boolean {
        if (!delegated) return true
        val token = Binder.clearCallingIdentity()
        return try {
            PrivilegeServiceRegistry.stopDelegateShellPermissionCompat(PrivilegeServiceRegistry.activityManager(), identity.uid)
            delegated = false
            true
        } catch (failure: Throwable) {
            Log.e(TAG, "Failed to stop shell permission delegation", failure)
            false
        } finally {
            Binder.restoreCallingIdentity(token)
        }
    }

    companion object {
        private const val TAG = "PrivilegeSession"
    }
}

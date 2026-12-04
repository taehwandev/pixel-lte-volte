package dev.taehwan.pixellte.telephony

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.telephony.CarrierConfigManager
import android.telephony.TelephonyManager
import android.telephony.ims.ImsMmTelManager
import java.io.IOException

internal object TelephonyReflectionCompat {
    private const val REASON_USER = 0

    fun overrideCarrierConfig(context: Context, subId: Int, values: PersistableBundle?) {
        val mgr = context.getSystemService(CarrierConfigManager::class.java)
            ?: throw IOException("CarrierConfigManager unavailable")
        val method = CarrierConfigManager::class.java.getMethod(
            "overrideConfig",
            Int::class.javaPrimitiveType,
            PersistableBundle::class.java,
            Boolean::class.javaPrimitiveType,
        )
        if (Build.TYPE == "user") {
            method.invoke(mgr, subId, values, false)
            return
        }
        try {
            method.invoke(mgr, subId, values, true)
        } catch (_: Throwable) {
            method.invoke(mgr, subId, values, false)
        }
    }

    fun readAllowedUserBitmaskOrZero(context: Context, subId: Int): Long =
        runCatching { readAllowedUserBitmaskStrict(context, subId) }.getOrDefault(0L)

    fun readAllowedUserBitmaskStrict(context: Context, subId: Int): Long {
        val tm = context.getSystemService(TelephonyManager::class.java)?.createForSubscriptionId(subId)
            ?: throw IOException("TelephonyManager unavailable")
        val mask = TelephonyManager::class.java
            .getMethod("getAllowedNetworkTypesForReason", Int::class.javaPrimitiveType)
            .invoke(tm, REASON_USER) as? Long ?: 0L
        if (mask <= 0L) {
            throw IOException("현재 허용 네트워크 비트마스크를 읽을 수 없어 백업 전 하드 고정을 중단했습니다.")
        }
        return mask
    }

    fun writeAllowedUserBitmask(context: Context, subId: Int, bitmask: Long) {
        val tm = context.getSystemService(TelephonyManager::class.java)?.createForSubscriptionId(subId)
            ?: throw IOException("TelephonyManager unavailable")
        TelephonyManager::class.java.getMethod(
            "setAllowedNetworkTypesForReason",
            Int::class.javaPrimitiveType,
            Long::class.javaPrimitiveType,
        ).invoke(tm, REASON_USER, bitmask)
    }

    fun isImsRegisteredCompat(context: Context, subId: Int): Boolean {
        runCatching {
            val tm = context.getSystemService(TelephonyManager::class.java)?.createForSubscriptionId(subId)
            if (tm != null) {
                val registered = TelephonyManager::class.java.getMethod("isImsRegistered").invoke(tm) as? Boolean
                if (registered == true) return true
            }
        }
        return false
    }

    fun readAdvancedCallingEnabled(subId: Int): Boolean? = runCatching {
        val mgr = mmTelManager(subId) ?: return null
        ImsMmTelManager::class.java.getMethod("isAdvancedCallingSettingEnabled").invoke(mgr) as? Boolean
    }.getOrNull()

    fun setAdvancedCallingEnabled(subId: Int, enabled: Boolean): Boolean = runCatching {
        val mgr = mmTelManager(subId) ?: return false
        ImsMmTelManager::class.java
            .getMethod("setAdvancedCallingSettingEnabled", Boolean::class.javaPrimitiveType)
            .invoke(mgr, enabled)
        true
    }.getOrDefault(false)

    /** Last-resort fallback only. Always tries to leave the user's VoLTE switch ON, even on failure. */
    fun bounceAdvancedCallingForImsReconnect(subId: Int) {
        if (!setAdvancedCallingEnabled(subId, false)) return
        try {
            Thread.sleep(450L)
        } finally {
            setAdvancedCallingEnabled(subId, true)
        }
    }

    /** `true` idle, `false` ringing/off-hook, `null` when the call state cannot be read. */
    @SuppressLint("MissingPermission")
    fun isCallStateIdle(context: Context, subId: Int): Boolean? = runCatching {
        val tm = context.getSystemService(TelephonyManager::class.java)?.createForSubscriptionId(subId)
            ?: return null
        tm.callStateForSubscription == TelephonyManager.CALL_STATE_IDLE
    }.getOrNull()

    private fun mmTelManager(subId: Int): Any? =
        ImsMmTelManager::class.java
            .getMethod("createForSubscriptionId", Int::class.javaPrimitiveType)
            .invoke(null, subId)

    @Suppress("UNCHECKED_CAST")
    fun toPersistableBundle(map: Map<String, Any>): PersistableBundle =
        PersistableBundle().apply {
            for ((key, value) in map) {
                when (value) {
                    is Boolean -> putBoolean(key, value)
                    is Int -> putInt(key, value)
                    is Long -> putLong(key, value)
                    is String -> putString(key, value)
                    is IntArray -> putIntArray(key, value)
                    is Array<*> -> putStringArray(key, value as Array<String>)
                }
            }
        }
}

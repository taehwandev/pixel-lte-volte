/*
 * Based on Pixel-Tailor-CN/TensorIMS PersistentVolteSettings (Apache-2.0).
 */
package dev.taehwan.pixellte.telephony

import android.telephony.SubscriptionManager
import android.telephony.ims.ImsMmTelManager
import android.util.Log

internal class PersistentVolteController(private val backupStore: TelephonyBackupStore) {
    fun isOptedIn(subId: Int): Boolean = readProvisioningInt(subId, KEY_VOIMS_OPT_IN_STATUS) == 1

    fun enable(subId: Int): Boolean = try {
        val currentOptIn = readProvisioningInt(subId, KEY_VOIMS_OPT_IN_STATUS)
        val currentUi = readEnhanced4gSetting(subId)
        backupStore.savePersistentVolteIfAbsent(
            subId,
            TelephonyBackupStore.PersistentVolteBackup(
                optInStatus = currentOptIn,
                enhanced4gEnabled = currentUi,
            ),
        )
        writeProvisioningInt(subId, KEY_VOIMS_OPT_IN_STATUS, 1)
        writeSubscriptionProp(subId, "voims_opt_in_status", "1")
        writeEnhanced4gSetting(subId, true)
        true
    } catch (failure: Throwable) {
        Log.w(TAG, "Persistent VoLTE provisioning failed (${failure.javaClass.simpleName})")
        false
    }

    fun restoreIfBackedUp(subId: Int) {
        val backup = backupStore.readPersistentVolte(subId) ?: return
        if (backup.optInStatus >= 0) {
            writeProvisioningInt(subId, KEY_VOIMS_OPT_IN_STATUS, backup.optInStatus)
            writeSubscriptionProp(subId, "voims_opt_in_status", backup.optInStatus.toString())
        }
        if (backup.enhanced4gEnabled in 0..1) {
            writeEnhanced4gSetting(subId, backup.enhanced4gEnabled == 1)
        }
        backupStore.clearPersistentVolte(subId)
    }

    private fun readProvisioningInt(subId: Int, key: Int): Int = runCatching {
        val pmClass = Class.forName("android.telephony.ims.ProvisioningManager")
        val instance = pmClass
            .getMethod("createForSubscriptionId", Int::class.javaPrimitiveType)
            .invoke(null, subId)
        pmClass.getMethod("getProvisioningIntValue", Int::class.javaPrimitiveType)
            .invoke(instance, key) as? Int ?: -1
    }.getOrDefault(-1)

    private fun writeProvisioningInt(subId: Int, key: Int, value: Int) {
        val pmClass = Class.forName("android.telephony.ims.ProvisioningManager")
        val instance = pmClass
            .getMethod("createForSubscriptionId", Int::class.javaPrimitiveType)
            .invoke(null, subId)
        pmClass.getMethod(
            "setProvisioningIntValue",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        ).invoke(instance, key, value)
    }

    private fun readEnhanced4gSetting(subId: Int): Int = runCatching {
        val mgr = createMmTelManager(subId)
        val enabled = ImsMmTelManager::class.java
            .getMethod("isAdvancedCallingSettingEnabled")
            .invoke(mgr) as? Boolean
        if (enabled == true) 1 else 0
    }.getOrDefault(-1)

    private fun writeEnhanced4gSetting(subId: Int, enabled: Boolean) {
        runCatching {
            val mgr = createMmTelManager(subId)
            ImsMmTelManager::class.java
                .getMethod("setAdvancedCallingSettingEnabled", Boolean::class.javaPrimitiveType)
                .invoke(mgr, enabled)
        }
        writeSubscriptionProp(subId, "volte_vt_enabled", if (enabled) "1" else "0")
    }

    private fun createMmTelManager(subId: Int): Any =
        ImsMmTelManager::class.java
            .getMethod("createForSubscriptionId", Int::class.javaPrimitiveType)
            .invoke(null, subId)!!

    private fun writeSubscriptionProp(subId: Int, propKey: String, value: String) {
        runCatching {
            SubscriptionManager::class.java.getMethod(
                "setSubscriptionProperty",
                Int::class.javaPrimitiveType,
                String::class.java,
                String::class.java,
            ).invoke(null, subId, propKey, value)
        }
    }

    companion object {
        private const val TAG = "PersistentVolte"
        private const val KEY_VOIMS_OPT_IN_STATUS = 68
    }
}

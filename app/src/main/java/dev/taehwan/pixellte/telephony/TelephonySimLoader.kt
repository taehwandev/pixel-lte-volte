package dev.taehwan.pixellte.telephony

import android.content.Context
import android.os.Bundle
import android.telephony.CarrierConfigManager
import android.telephony.SubscriptionInfo
import android.telephony.SubscriptionManager
import dev.taehwan.pixellte.bridge.BridgeConstants
import dev.taehwan.pixellte.bridge.IPrivilegeSession
import dev.taehwan.pixellte.model.SimStatus

internal object TelephonySimLoader {
    fun loadSims(
        context: Context,
        opId: String,
        session: IPrivilegeSession,
        backupStore: TelephonyBackupStore,
        persistentVolte: PersistentVolteController,
    ): Bundle {
        val subMgr = context.getSystemService(SubscriptionManager::class.java)
        val carrierMgr = context.getSystemService(CarrierConfigManager::class.java)
        val activeList = subMgr?.activeSubscriptionInfoList.orEmpty().filter { it.simSlotIndex >= 0 }
        val sims = activeList.map { info ->
            buildSimStatus(context, info, carrierMgr, opId, session, backupStore, persistentVolte)
        }
        return Bundle().apply { putString(BridgeConstants.KEY_PAYLOAD_JSON, SimJsonCodec.encodeList(sims)) }
    }

    @Suppress("DEPRECATION")
    private fun buildSimStatus(
        context: Context,
        info: SubscriptionInfo,
        carrierMgr: CarrierConfigManager?,
        opId: String,
        session: IPrivilegeSession,
        backupStore: TelephonyBackupStore,
        persistentVolte: PersistentVolteController,
    ): SimStatus {
        val subId = info.subscriptionId
        val cfg = carrierMgr?.getConfigForSubId(subId)
        val nrAvail = cfg?.getIntArray(CarrierOverrideSpecBuilder.KEY_NR_AVAILABILITIES)
        val bitmask = TelephonyReflectionCompat.readAllowedUserBitmaskOrZero(context, subId)
        return SimStatus(
            subId = subId,
            slotIndex = info.simSlotIndex,
            displayName = info.displayName?.toString().orEmpty().ifBlank { "SIM ${info.simSlotIndex + 1}" },
            carrierName = info.carrierName?.toString().orEmpty(),
            mcc = info.mccString.orEmpty(),
            mnc = info.mncString.orEmpty(),
            imsRegistered = isSimImsRegistered(context, opId, session, subId),
            volteEnabledByConfig = cfg?.getBoolean(CarrierOverrideSpecBuilder.KEY_VOLTE_AVAILABLE, false) == true,
            persistentVolteOptIn = persistentVolte.isOptedIn(subId),
            persistentBackupAvailable = backupStore.readPersistentVolte(subId) != null,
            fiveGDisabledByConfig = nrAvail != null && nrAvail.isEmpty(),
            hardLteOnlyLocked = SafeLteLockPolicy.isHardLteOnly(bitmask),
            networkBackupAvailable = backupStore.readOriginalNetworkBitmask(subId) != null,
            currentUserAgent = cfg?.getString(BridgeConstants.KEY_IMS_USER_AGENT).orEmpty(),
            carrierNameOverride = cfg
                ?.takeIf { it.getBoolean(CarrierOverrideSpecBuilder.KEY_CARRIER_NAME_OVERRIDE, false) }
                ?.getString(CarrierOverrideSpecBuilder.KEY_CARRIER_NAME_STRING)
                .orEmpty(),
        )
    }

    fun isSimImsRegistered(context: Context, opId: String, session: IPrivilegeSession, subId: Int): Boolean =
        runCatching { session.isImsRegistered(opId, subId) }.getOrDefault(false) ||
            TelephonyReflectionCompat.isImsRegisteredCompat(context, subId)
}

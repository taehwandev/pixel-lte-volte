package dev.taehwan.pixellte.telephony

import android.content.Context
import android.os.Bundle
import android.telephony.SubscriptionManager
import dev.taehwan.pixellte.bridge.BridgeConstants
import dev.taehwan.pixellte.bridge.IPrivilegeSession
import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.LteLockMode

internal object TelephonyBrokerOperations {
    fun applyKoreaSetup(
        context: Context,
        args: Bundle,
        opId: String,
        session: IPrivilegeSession,
        persistentVolte: PersistentVolteController,
    ): Bundle {
        val subId = args.getInt(BridgeConstants.KEY_SUB_ID)
        val config = KoreaSetupConfig(
            enableVolte = args.getBoolean(BridgeConstants.ARG_ENABLE_VOLTE, true),
            applyLguUserAgent = args.getBoolean(BridgeConstants.ARG_APPLY_LGU_UA, true),
            installLguDataApn = args.getBoolean(BridgeConstants.ARG_INSTALL_LGU_DATA_APN, true),
            installImsApn = args.getBoolean(BridgeConstants.ARG_INSTALL_IMS_APN, true),
            enablePersistentVolte = args.getBoolean(BridgeConstants.ARG_PERSISTENT_VOLTE, false),
            useDetectedSimMccMnc = args.getBoolean(BridgeConstants.ARG_USE_DETECTED_MCC_MNC, true),
            customMcc = args.getString(BridgeConstants.ARG_CUSTOM_MCC, "450"),
            customMnc = args.getString(BridgeConstants.ARG_CUSTOM_MNC, "06"),
        )
        val subInfo = context.getSystemService(SubscriptionManager::class.java)
            ?.activeSubscriptionInfoList?.firstOrNull { it.subscriptionId == subId }
        val overrides = CarrierOverrideSpecBuilder.buildKoreaSetupOverrides(config)
        if (overrides.isNotEmpty()) {
            TelephonyReflectionCompat.overrideCarrierConfig(
                context,
                subId,
                TelephonyReflectionCompat.toPersistableBundle(overrides),
            )
            Thread.sleep(350L)
        }
        val persistentNote = when {
            !config.enablePersistentVolte -> ""
            persistentVolte.enable(subId) -> " · 재부팅 유지(Key 68) 활성화됨"
            else -> " · 재부팅 유지 미지원"
        }
        val apnEntries = ApnPresetBuilder.buildEntries(
            config = config,
            detectedMcc = subInfo?.mccString.orEmpty(),
            detectedMnc = subInfo?.mncString.orEmpty(),
        )
        val apnOutcome = ApnDatabaseInstaller(context).installOrPrepareFallback(subId, apnEntries)
        TelephonyReflectionCompat.bounceAdvancedCallingForImsReconnect(subId)
        triggerImsResetBestEffort(opId, session, subId)
        return Bundle().apply {
            putBoolean(BridgeConstants.OUT_DIRECT_APN_APPLIED, apnOutcome.directDatabaseApplied)
            putInt(BridgeConstants.OUT_APPLIED_COUNT, apnOutcome.appliedCount)
            putString(BridgeConstants.OUT_CLIPBOARD_TEXT, apnOutcome.manualClipboardText)
            putString(BridgeConstants.KEY_MESSAGE, "한국 VoLTE 설정 완료$persistentNote — ${apnOutcome.detailMessage}")
        }
    }

    fun applyLteLock(
        context: Context,
        args: Bundle,
        opId: String,
        session: IPrivilegeSession,
        backupStore: TelephonyBackupStore,
    ): Bundle {
        val subId = args.getInt(BridgeConstants.KEY_SUB_ID)
        val mode = LteLockMode.valueOf(args.getString(BridgeConstants.ARG_LTE_LOCK_MODE, LteLockMode.SOFT_DISABLE_5G.name))
        val force = args.getBoolean(BridgeConstants.ARG_FORCE_WITHOUT_IMS, false)
        val imsRegistered = TelephonySimLoader.isSimImsRegistered(context, opId, session, subId)
        val savedBitmask = backupStore.readOriginalNetworkBitmask(subId)
        return when (val decision = SafeLteLockPolicy.evaluate(mode, imsRegistered, force, savedBitmask)) {
            is SafeLteLockPolicy.Decision.BlockedImsRequired -> errorBundle(decision.reason)
            is SafeLteLockPolicy.Decision.AllowSoftDisable5g -> {
                val spec = CarrierOverrideSpecBuilder.buildSoftDisable5gOverrides()
                TelephonyReflectionCompat.overrideCarrierConfig(context, subId, TelephonyReflectionCompat.toPersistableBundle(spec))
                Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, decision.summary) }
            }
            is SafeLteLockPolicy.Decision.AllowBitmaskWrite -> {
                if (mode == LteLockMode.HARD_LTE_ONLY && savedBitmask == null) {
                    val current = TelephonyReflectionCompat.readAllowedUserBitmaskStrict(context, subId)
                    if (!SafeLteLockPolicy.isHardLteOnly(current)) backupStore.saveOriginalNetworkBitmaskIfAbsent(subId, current)
                }
                TelephonyReflectionCompat.writeAllowedUserBitmask(context, subId, decision.targetBitmask)
                if (mode == LteLockMode.RESTORE_ORIGINAL) backupStore.clearNetworkBitmask(subId)
                Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, decision.summary) }
            }
        }
    }

    fun restartIms(args: Bundle, opId: String, session: IPrivilegeSession): Bundle {
        val subId = args.getInt(BridgeConstants.KEY_SUB_ID)
        TelephonyReflectionCompat.bounceAdvancedCallingForImsReconnect(subId)
        triggerImsResetBestEffort(opId, session, subId)
        return Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, "IMS 재등록을 요청했습니다.") }
    }

    fun resetAll(
        context: Context,
        args: Bundle,
        opId: String,
        session: IPrivilegeSession,
        backupStore: TelephonyBackupStore,
        persistentVolte: PersistentVolteController,
    ): Bundle {
        val subId = args.getInt(BridgeConstants.KEY_SUB_ID)
        TelephonyReflectionCompat.overrideCarrierConfig(context, subId, null)
        persistentVolte.restoreIfBackedUp(subId)
        backupStore.readOriginalNetworkBitmask(subId)?.let { original ->
            TelephonyReflectionCompat.writeAllowedUserBitmask(context, subId, original)
            backupStore.clearNetworkBitmask(subId)
        }
        triggerImsResetBestEffort(opId, session, subId)
        return Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, "모든 오버라이드 및 네트워크 설정을 복구했습니다.") }
    }

    fun errorBundle(message: String): Bundle = Bundle().apply { putString(BridgeConstants.KEY_ERROR, message) }

    private fun triggerImsResetBestEffort(opId: String, session: IPrivilegeSession, subId: Int) {
        runCatching {
            val slot = session.getSlotIndex(opId, subId)
            if (slot >= 0) session.resetIms(opId, slot)
        }
    }
}

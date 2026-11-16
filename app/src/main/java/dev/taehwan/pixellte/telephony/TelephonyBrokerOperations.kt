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
        backupStore: TelephonyBackupStore,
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
        val overrideState = backupStore.updateCarrierOverrideState(subId) { current ->
            current.copy(
                enableVolte = config.enableVolte,
                unlockApn = config.installLguDataApn || config.installImsApn,
                imsUserAgent = when {
                    config.applyLguUserAgent -> BridgeConstants.LGU_IMS_USER_AGENT
                    config.enableVolte -> current.imsUserAgent ?: CarrierOverrideSpecBuilder.KOREA_DEFAULT_TTA_USER_AGENT
                    else -> current.imsUserAgent
                },
            )
        }
        val overrides = CarrierOverrideSpecBuilder.buildMergedOverrides(overrideState)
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
                val nextState = backupStore.updateCarrierOverrideState(subId) { it.copy(disable5g = true) }
                val spec = CarrierOverrideSpecBuilder.buildMergedOverrides(nextState)
                TelephonyReflectionCompat.overrideCarrierConfig(context, subId, TelephonyReflectionCompat.toPersistableBundle(spec))
                Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, decision.summary) }
            }
            is SafeLteLockPolicy.Decision.AllowBitmaskWrite -> {
                if (mode == LteLockMode.HARD_LTE_ONLY && savedBitmask == null) {
                    val current = TelephonyReflectionCompat.readAllowedUserBitmaskStrict(context, subId)
                    if (!SafeLteLockPolicy.isHardLteOnly(current)) backupStore.saveOriginalNetworkBitmaskIfAbsent(subId, current)
                }
                TelephonyReflectionCompat.writeAllowedUserBitmask(context, subId, decision.targetBitmask)
                if (mode == LteLockMode.RESTORE_ORIGINAL) {
                    backupStore.clearNetworkBitmask(subId)
                    val currentState = backupStore.readCarrierOverrideState(subId)
                    if (currentState.disable5g) {
                        val nextState = backupStore.updateCarrierOverrideState(subId) { it.copy(disable5g = false) }
                        val merged = CarrierOverrideSpecBuilder.buildMergedOverrides(nextState)
                        TelephonyReflectionCompat.overrideCarrierConfig(
                            context,
                            subId,
                            merged.takeIf { it.isNotEmpty() }?.let(TelephonyReflectionCompat::toPersistableBundle),
                        )
                    }
                }
                Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, decision.summary) }
            }
        }
    }

    fun applyCustomOverride(
        context: Context,
        args: Bundle,
        opId: String,
        session: IPrivilegeSession,
        backupStore: TelephonyBackupStore,
    ): Bundle {
        val subId = args.getInt(BridgeConstants.KEY_SUB_ID)
        val carrierNameArg = args.getString(BridgeConstants.ARG_CUSTOM_CARRIER_NAME)?.trim()?.takeIf { it.isNotEmpty() }
        val userAgentArg = args.getString(BridgeConstants.ARG_CUSTOM_IMS_USER_AGENT)?.trim()?.takeIf { it.isNotEmpty() }
        if (carrierNameArg == null && userAgentArg == null) {
            return errorBundle("적용할 통신사 이름 또는 IMS User-Agent 값을 입력해 주세요.")
        }
        val nextState = backupStore.updateCarrierOverrideState(subId) { current ->
            current.copy(
                carrierName = carrierNameArg ?: current.carrierName,
                imsUserAgent = userAgentArg ?: current.imsUserAgent,
            )
        }
        val merged = CarrierOverrideSpecBuilder.buildMergedOverrides(nextState)
        TelephonyReflectionCompat.overrideCarrierConfig(
            context,
            subId,
            TelephonyReflectionCompat.toPersistableBundle(merged),
        )
        if (userAgentArg != null) {
            Thread.sleep(250L)
            triggerImsResetBestEffort(opId, session, subId)
        }
        val msg = buildList {
            if (carrierNameArg != null) add("통신사 이름($carrierNameArg)")
            if (userAgentArg != null) add("IMS User-Agent")
        }.joinToString(" · ") + " 오버라이드를 적용했습니다."
        return Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, msg) }
    }

    fun reapplySavedOverrides(
        context: Context,
        opId: String,
        session: IPrivilegeSession,
        backupStore: TelephonyBackupStore,
    ): Bundle {
        val activeSubIds = context.getSystemService(SubscriptionManager::class.java)
            ?.activeSubscriptionInfoList.orEmpty().map { it.subscriptionId }.toSet()
        val savedSubIds = backupStore.listSavedOverrideSubIds().filter { it in activeSubIds }
        if (savedSubIds.isEmpty()) {
            return Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, "재적용할 저장된 오버라이드가 없습니다.") }
        }
        var applied = 0
        for (subId in savedSubIds) {
            val merged = CarrierOverrideSpecBuilder.buildMergedOverrides(backupStore.readCarrierOverrideState(subId))
            if (merged.isNotEmpty()) {
                TelephonyReflectionCompat.overrideCarrierConfig(
                    context,
                    subId,
                    TelephonyReflectionCompat.toPersistableBundle(merged),
                )
                triggerImsResetBestEffort(opId, session, subId)
                applied++
            }
        }
        return Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, "저장된 캐리어 오버라이드를 재적용했습니다 (${applied}개 유심).") }
    }

    fun restartIms(args: Bundle, opId: String, session: IPrivilegeSession): Bundle {
        val subId = args.getInt(BridgeConstants.KEY_SUB_ID)
        TelephonyReflectionCompat.bounceAdvancedCallingForImsReconnect(subId)
        triggerImsResetBestEffort(opId, session, subId)
        return Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, "IMS 재등록을 요청했습니다.") }
    }

    fun resetCarrierConfig(
        context: Context,
        args: Bundle,
        opId: String,
        session: IPrivilegeSession,
        backupStore: TelephonyBackupStore,
        persistentVolte: PersistentVolteController,
    ): Bundle {
        val subId = args.getInt(BridgeConstants.KEY_SUB_ID)
        TelephonyReflectionCompat.overrideCarrierConfig(context, subId, null)
        backupStore.clearCarrierOverrideState(subId)
        persistentVolte.restoreIfBackedUp(subId)
        triggerImsResetBestEffort(opId, session, subId)
        return Bundle().apply { putString(BridgeConstants.KEY_MESSAGE, "선택한 유심의 CarrierConfig 오버라이드 및 백업된 VoLTE 설정을 초기화했습니다.") }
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
        backupStore.clearCarrierOverrideState(subId)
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

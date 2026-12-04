package dev.taehwan.pixellte.bridge

import android.content.Context
import android.os.Bundle
import dev.taehwan.pixellte.model.ApnApplyOutcome
import dev.taehwan.pixellte.model.BridgeState
import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.LteLockMode
import dev.taehwan.pixellte.model.PixelLteGateway
import dev.taehwan.pixellte.model.SimStatus
import dev.taehwan.pixellte.telephony.SimJsonCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EmbeddedPixelLteGateway(context: Context) : PixelLteGateway {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val usbState = MutableStateFlow<BridgeState?>(null)
    private var usbWaitJob: Job? = null

    override val bridgeState: StateFlow<BridgeState> = combine(
        BridgeConnectionStore.connected,
        WirelessAdbService.serviceState,
        usbState,
    ) { connected, wireless, usb ->
        when {
            connected -> BridgeState(BridgeState.Phase.READY, "내장 권한 브리지 활성됨 (외부 Shizuku 불필요)")
            usb != null -> usb
            else -> wireless
        }
    }.stateIn(scope, SharingStarted.Eagerly, BridgeState())

    override fun startWirelessPairingAndConnect() {
        usbWaitJob?.cancel(); usbState.value = null
        WirelessAdbService.startPairing(appContext)
    }

    override fun connectExistingWirelessDebugging() {
        usbWaitJob?.cancel(); usbState.value = null
        WirelessAdbService.startConnect(appContext)
    }

    override fun startUsbBootstrapWait() {
        WirelessAdbService.cancel(); usbWaitJob?.cancel()
        usbWaitJob = scope.launch {
            val error = BridgeLauncher(appContext).waitForUsbBootstrap { command ->
                usbState.value = BridgeState(
                    phase = BridgeState.Phase.WAITING_USB_ADB,
                    detail = "PC 터미널에서 아래 1줄 명령어를 실행하세요 (Wi-Fi 없이 즉시 활성화):",
                    usbBootstrapCommand = command,
                )
            }
            usbState.value = error?.let { BridgeState(BridgeState.Phase.FAILED, it) }
        }
    }

    override fun cancelConnectionAttempt() {
        usbWaitJob?.cancel(); usbState.value = null
        WirelessAdbService.cancel()
    }

    override suspend fun loadActiveSims(): Result<List<SimStatus>> = runCatching {
        val reply = BridgeBrokerClient.execute(
            Bundle().apply { putString(BridgeConstants.KEY_ACTION, BridgeConstants.ACTION_LOAD_SIMS) },
        )
        SimJsonCodec.decodeList(reply.getString(BridgeConstants.KEY_PAYLOAD_JSON).orEmpty())
    }

    override suspend fun applyKoreaVolteAndApn(subId: Int, config: KoreaSetupConfig): Result<ApnApplyOutcome> = runCatching {
        val request = Bundle().apply {
            putString(BridgeConstants.KEY_ACTION, BridgeConstants.ACTION_APPLY_KOREA_SETUP)
            putInt(BridgeConstants.KEY_SUB_ID, subId)
            putBoolean(BridgeConstants.ARG_ENABLE_VOLTE, config.enableVolte)
            putBoolean(BridgeConstants.ARG_APPLY_LGU_UA, config.applyLguUserAgent)
            putBoolean(BridgeConstants.ARG_INSTALL_LGU_DATA_APN, config.installLguDataApn)
            putBoolean(BridgeConstants.ARG_INSTALL_IMS_APN, config.installImsApn)
            putBoolean(BridgeConstants.ARG_PERSISTENT_VOLTE, config.enablePersistentVolte)
            putBoolean(BridgeConstants.ARG_USE_DETECTED_MCC_MNC, config.useDetectedSimMccMnc)
            putString(BridgeConstants.ARG_CUSTOM_MCC, config.customMcc)
            putString(BridgeConstants.ARG_CUSTOM_MNC, config.customMnc)
        }
        val reply = BridgeBrokerClient.execute(request)
        ApnApplyOutcome(
            directDatabaseApplied = reply.getBoolean(BridgeConstants.OUT_DIRECT_APN_APPLIED, false),
            appliedCount = reply.getInt(BridgeConstants.OUT_APPLIED_COUNT, 0),
            manualClipboardText = reply.getString(BridgeConstants.OUT_CLIPBOARD_TEXT).orEmpty(),
            detailMessage = reply.getString(BridgeConstants.KEY_MESSAGE).orEmpty(),
        )
    }

    override suspend fun applyLteLock(subId: Int, mode: LteLockMode, forceWithoutIms: Boolean): Result<String> = runCatching {
        val request = Bundle().apply {
            putString(BridgeConstants.KEY_ACTION, BridgeConstants.ACTION_APPLY_LTE_LOCK)
            putInt(BridgeConstants.KEY_SUB_ID, subId)
            putString(BridgeConstants.ARG_LTE_LOCK_MODE, mode.name)
            putBoolean(BridgeConstants.ARG_FORCE_WITHOUT_IMS, forceWithoutIms)
        }
        BridgeBrokerClient.execute(request).getString(BridgeConstants.KEY_MESSAGE).orEmpty()
    }

    override suspend fun applyCustomCarrierOverride(
        subId: Int,
        carrierName: String?,
        imsUserAgent: String?,
    ): Result<String> = runCatching {
        val request = Bundle().apply {
            putString(BridgeConstants.KEY_ACTION, BridgeConstants.ACTION_APPLY_CUSTOM_OVERRIDE)
            putInt(BridgeConstants.KEY_SUB_ID, subId)
            if (carrierName != null) putString(BridgeConstants.ARG_CUSTOM_CARRIER_NAME, carrierName)
            if (imsUserAgent != null) putString(BridgeConstants.ARG_CUSTOM_IMS_USER_AGENT, imsUserAgent)
        }
        BridgeBrokerClient.execute(request).getString(BridgeConstants.KEY_MESSAGE).orEmpty()
    }

    override suspend fun restartImsRegistration(subId: Int): Result<Unit> = runCatching {
        BridgeBrokerClient.execute(Bundle().apply {
            putString(BridgeConstants.KEY_ACTION, BridgeConstants.ACTION_RESTART_IMS)
            putInt(BridgeConstants.KEY_SUB_ID, subId)
        })
    }

    override suspend fun restartModem(subId: Int): Result<Unit> = runCatching {
        BridgeBrokerClient.execute(Bundle().apply {
            putString(BridgeConstants.KEY_ACTION, BridgeConstants.ACTION_RESTART_MODEM)
            putInt(BridgeConstants.KEY_SUB_ID, subId)
        })
    }

    override suspend fun resetCarrierConfiguration(subId: Int): Result<Unit> = runCatching {
        BridgeBrokerClient.execute(Bundle().apply {
            putString(BridgeConstants.KEY_ACTION, BridgeConstants.ACTION_RESET_CARRIER_CONFIG)
            putInt(BridgeConstants.KEY_SUB_ID, subId)
        })
    }

    override suspend fun resetAllOverrides(subId: Int): Result<Unit> = runCatching {
        BridgeBrokerClient.execute(Bundle().apply {
            putString(BridgeConstants.KEY_ACTION, BridgeConstants.ACTION_RESET_ALL)
            putInt(BridgeConstants.KEY_SUB_ID, subId)
        })
    }
}

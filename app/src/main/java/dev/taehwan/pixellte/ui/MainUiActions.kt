package dev.taehwan.pixellte.ui

import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.LteLockMode

data class MainScreenCallbacks(
    val connection: Connection,
    val koreaSetup: KoreaSetup,
    val onRequestLteLock: (LteLockMode) -> Unit,
    val onConfirmForceHardLte: () -> Unit,
    val onDismissForceHardLte: () -> Unit,
    val onApplyCustomCarrierName: (String) -> Unit,
    val onApplyCustomUserAgent: (String) -> Unit,
    val onResetCarrierConfig: () -> Unit,
    val onResetAll: () -> Unit,
) {
    data class Connection(
        val isWifiConnected: Boolean = true,
        val canDrawOverlays: Boolean = true,
        val onOpenWifiSettings: () -> Unit,
        val onRequestOverlayPermission: () -> Unit = {},
        val onStartPairing: () -> Unit,
        val onConnectExisting: () -> Unit,
        val onStartUsbWait: () -> Unit,
        val onCancel: () -> Unit,
        val onOpenDeveloperOptions: () -> Unit,
        val onCopyUsbCommand: () -> Unit,
    )

    data class KoreaSetup(
        val onSelectSim: (Int) -> Unit,
        val onRefreshSims: () -> Unit,
        val onUpdateConfig: ((KoreaSetupConfig) -> KoreaSetupConfig) -> Unit,
        val onApplySetup: () -> Unit,
        val onRestartIms: () -> Unit,
        val onCopyApnAndOpenSettings: () -> Unit,
    )
}

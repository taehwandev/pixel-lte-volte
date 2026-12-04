package dev.taehwan.pixellte.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.taehwan.pixellte.model.BridgeState
import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.SimStatus

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    snackbarHostState: SnackbarHostState,
    isWifiConnected: Boolean,
    canDrawOverlays: Boolean,
    onOpenWifiSettings: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onCopyUsbCommand: () -> Unit,
    onCopyApnAndOpenSettings: () -> Unit,
    onReportIssue: () -> Unit = {},
    onOpenUrl: (String) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val controlsEnabled = state.bridgeState.isReady && !state.isWorking
    val callbacks = MainScreenCallbacks(
        connection = MainScreenCallbacks.Connection(
            isWifiConnected = isWifiConnected,
            canDrawOverlays = canDrawOverlays,
            onOpenWifiSettings = onOpenWifiSettings,
            onRequestOverlayPermission = onRequestOverlayPermission,
            onStartPairing = {
                viewModel.startWirelessPairing()
                onOpenDeveloperOptions()
            },
            onConnectExisting = viewModel::connectExistingWireless,
            onStartUsbWait = viewModel::startUsbWait,
            onCancel = viewModel::cancelConnection,
            onOpenDeveloperOptions = onOpenDeveloperOptions,
            onCopyUsbCommand = onCopyUsbCommand,
        ),
        koreaSetup = MainScreenCallbacks.KoreaSetup(
            onSelectSim = viewModel::selectSim,
            onRefreshSims = viewModel::refreshSims,
            onUpdateConfig = viewModel::updateSetupConfig,
            onApplySetup = viewModel::applyKoreaSetup,
            onRestartIms = viewModel::restartIms,
            onCopyApnAndOpenSettings = onCopyApnAndOpenSettings,
        ),
        onRequestLteLock = viewModel::requestLteLock,
        onConfirmForceHardLte = viewModel::confirmForceHardLteLock,
        onDismissForceHardLte = viewModel::dismissForceHardLteDialog,
        onApplyCustomCarrierName = viewModel::applyCustomCarrierName,
        onApplyCustomUserAgent = viewModel::applyCustomUserAgent,
        onResetCarrierConfig = viewModel::resetCarrierConfiguration,
        onResetAll = viewModel::resetAll,
    )
    MainScreenContent(
        state = state,
        controlsEnabled = controlsEnabled,
        snackbarHostState = snackbarHostState,
        onReportIssue = onReportIssue,
        onOpenUrl = onOpenUrl,
        callbacks = callbacks,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainScreenContent(
    state: MainUiState,
    controlsEnabled: Boolean,
    snackbarHostState: SnackbarHostState,
    onReportIssue: () -> Unit,
    onOpenUrl: (String) -> Unit,
    callbacks: MainScreenCallbacks,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.SignalCellularAlt, contentDescription = "VoLTE 설정") },
                    label = { Text("VoLTE 설정") },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Info, contentDescription = "정보 및 서비스") },
                    label = { Text("정보") },
                )
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (selectedTab == 0) "Pixel LTE" else "정보 · 서비스",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (selectedTab == 0) {
                                "한국 VoLTE · 네트워크 설정"
                            } else {
                                "만든 사람 · 함께 소개하는 도구"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (selectedTab == 1) {
            AboutServicesTab(
                onOpenUrl = onOpenUrl,
                onReportIssue = onReportIssue,
                modifier = Modifier.padding(innerPadding),
            )
            return@Scaffold
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isExpandedWidth = maxWidth >= 680.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.isWorking) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                state.statusBanner?.let {
                    StatusBannerCard(
                        message = it,
                        isError = state.isErrorBanner,
                        onReportIssue = onReportIssue,
                    )
                }
                StatusOverviewCard(bridgeState = state.bridgeState, selectedSim = state.selectedSim)
                if (isExpandedWidth) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            ConnectionStepCard(bridgeState = state.bridgeState, callbacks = callbacks.connection)
                            KoreaVolteApnCard(
                                input = KoreaVolteViewModelInput(
                                    enabled = controlsEnabled,
                                    sims = state.sims,
                                    selectedSim = state.selectedSim,
                                    config = state.setupConfig,
                                    showApnSettingsAction = state.showManualApnFallback || state.manualApnClipboardText.isNotBlank(),
                                ),
                                callbacks = callbacks.koreaSetup,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            SafeLteLockCard(
                                enabled = controlsEnabled,
                                selectedSim = state.selectedSim,
                                showForceDialog = state.showForceHardLteDialog,
                                onRequestMode = callbacks.onRequestLteLock,
                                onForceDialogDecision = { ok ->
                                    if (ok) callbacks.onConfirmForceHardLte() else callbacks.onDismissForceHardLte()
                                },
                            )
                            CustomOverridesCard(
                                enabled = controlsEnabled,
                                selectedSim = state.selectedSim,
                                onApplyCarrierName = callbacks.onApplyCustomCarrierName,
                                onApplyUserAgent = callbacks.onApplyCustomUserAgent,
                                onResetCarrierConfig = callbacks.onResetCarrierConfig,
                            )
                            AttributionFooterCard(
                                resetEnabled = controlsEnabled && state.selectedSim != null,
                                onResetAll = callbacks.onResetAll,
                                onReportIssue = onReportIssue,
                            )
                        }
                    }
                } else {
                    ConnectionStepCard(bridgeState = state.bridgeState, callbacks = callbacks.connection)
                    KoreaVolteApnCard(
                        input = KoreaVolteViewModelInput(
                            enabled = controlsEnabled,
                            sims = state.sims,
                            selectedSim = state.selectedSim,
                            config = state.setupConfig,
                            showApnSettingsAction = state.showManualApnFallback || state.manualApnClipboardText.isNotBlank(),
                        ),
                        callbacks = callbacks.koreaSetup,
                    )
                    SafeLteLockCard(
                        enabled = controlsEnabled,
                        selectedSim = state.selectedSim,
                        showForceDialog = state.showForceHardLteDialog,
                        onRequestMode = callbacks.onRequestLteLock,
                        onForceDialogDecision = { ok ->
                            if (ok) callbacks.onConfirmForceHardLte() else callbacks.onDismissForceHardLte()
                        },
                    )
                    CustomOverridesCard(
                        enabled = controlsEnabled,
                        selectedSim = state.selectedSim,
                        onApplyCarrierName = callbacks.onApplyCustomCarrierName,
                        onApplyUserAgent = callbacks.onApplyCustomUserAgent,
                        onResetCarrierConfig = callbacks.onResetCarrierConfig,
                    )
                    AttributionFooterCard(
                        resetEnabled = controlsEnabled && state.selectedSim != null,
                        onResetAll = callbacks.onResetAll,
                        onReportIssue = onReportIssue,
                    )
                }
            }
        }
    }
}

private fun previewCallbacks(isWifiConnected: Boolean = true): MainScreenCallbacks =
    MainScreenCallbacks(
        connection = MainScreenCallbacks.Connection(
            isWifiConnected = isWifiConnected,
            canDrawOverlays = false,
            onOpenWifiSettings = {},
            onRequestOverlayPermission = {},
            onStartPairing = {},
            onConnectExisting = {},
            onStartUsbWait = {},
            onCancel = {},
            onOpenDeveloperOptions = {},
            onCopyUsbCommand = {},
        ),
        koreaSetup = MainScreenCallbacks.KoreaSetup(
            onSelectSim = {},
            onRefreshSims = {},
            onUpdateConfig = {},
            onApplySetup = {},
            onRestartIms = {},
            onCopyApnAndOpenSettings = {},
        ),
        onRequestLteLock = {},
        onConfirmForceHardLte = {},
        onDismissForceHardLte = {},
        onApplyCustomCarrierName = {},
        onApplyCustomUserAgent = {},
        onResetCarrierConfig = {},
        onResetAll = {},
    )

private fun previewSim(
    imsRegistered: Boolean,
    fiveGDisabled: Boolean = false,
): SimStatus = SimStatus(
    subId = 1,
    slotIndex = 0,
    displayName = "LG U+",
    carrierName = "LG U+",
    mcc = "450",
    mnc = "06",
    imsRegistered = imsRegistered,
    volteEnabledByConfig = imsRegistered,
    persistentVolteOptIn = false,
    persistentBackupAvailable = false,
    fiveGDisabledByConfig = fiveGDisabled,
    hardLteOnlyLocked = false,
    networkBackupAvailable = false,
    currentUserAgent = "",
)

@Preview(name = "미연결 (Light)", showBackground = true)
@Preview(name = "미연결 (Dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MainScreenDisconnectedPreview() {
    PixelLteTheme {
        MainScreenContent(
            state = MainUiState(
                bridgeState = BridgeState(phase = BridgeState.Phase.DISCONNECTED),
            ),
            controlsEnabled = false,
            snackbarHostState = remember { SnackbarHostState() },
            onReportIssue = {},
            onOpenUrl = {},
            callbacks = previewCallbacks(),
        )
    }
}

@Preview(name = "연결됨 · VoLTE 미등록 (Light)", showBackground = true)
@Preview(name = "연결됨 · VoLTE 미등록 (Dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MainScreenConnectedPreview() {
    val sim = previewSim(imsRegistered = false)
    PixelLteTheme {
        MainScreenContent(
            state = MainUiState(
                bridgeState = BridgeState(phase = BridgeState.Phase.READY),
                sims = listOf(sim),
                selectedSubId = sim.subId,
                setupConfig = KoreaSetupConfig(),
            ),
            controlsEnabled = true,
            snackbarHostState = remember { SnackbarHostState() },
            onReportIssue = {},
            onOpenUrl = {},
            callbacks = previewCallbacks(),
        )
    }
}

@Preview(name = "IMS 등록됨 · 5G 꺼짐 (Light)", showBackground = true)
@Preview(name = "IMS 등록됨 · 5G 꺼짐 (Dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MainScreenImsRegisteredPreview() {
    val sim = previewSim(imsRegistered = true, fiveGDisabled = true)
    PixelLteTheme {
        MainScreenContent(
            state = MainUiState(
                bridgeState = BridgeState(phase = BridgeState.Phase.READY),
                sims = listOf(sim),
                selectedSubId = sim.subId,
                setupConfig = KoreaSetupConfig(),
                statusBanner = "VoLTE 및 LG U+ APN 설정이 적용되었어요.",
            ),
            controlsEnabled = true,
            snackbarHostState = remember { SnackbarHostState() },
            onReportIssue = {},
            onOpenUrl = {},
            callbacks = previewCallbacks(),
        )
    }
}

package dev.taehwan.pixellte.ui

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
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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
private fun MainScreenContent(
    state: MainUiState,
    controlsEnabled: Boolean,
    snackbarHostState: SnackbarHostState,
    onReportIssue: () -> Unit,
    onOpenUrl: (String) -> Unit,
    callbacks: MainScreenCallbacks,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "VoLTE 설정") },
                    label = { Text("VoLTE 설정") },
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Info, contentDescription = "정보 및 서비스") },
                    label = { Text("정보 · 서비스") },
                )
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Pixel LTE · 한국 VoLTE", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (selectedTab == 0) {
                                "외부 Shizuku 없이 LG U+ APN · VoLTE · LTE 고정"
                            } else {
                                "만든 사람 · 서비스 소개 · 이슈 제보"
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
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.isWorking) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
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
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            verticalArrangement = Arrangement.spacedBy(14.dp),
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

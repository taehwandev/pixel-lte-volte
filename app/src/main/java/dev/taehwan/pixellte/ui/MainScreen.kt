package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onOpenDeveloperOptions: () -> Unit,
    onCopyUsbCommand: () -> Unit,
    onCopyApnAndOpenSettings: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val controlsEnabled = state.bridgeState.isReady && !state.isWorking
    val callbacks = MainScreenCallbacks(
        connection = MainScreenCallbacks.Connection(
            onStartPairing = viewModel::startWirelessPairing,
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
        onResetAll = viewModel::resetAll,
    )
    MainScreenContent(state = state, controlsEnabled = controlsEnabled, callbacks = callbacks)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainScreenContent(
    state: MainUiState,
    controlsEnabled: Boolean,
    callbacks: MainScreenCallbacks,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Pixel LTE · 한국 VoLTE", fontWeight = FontWeight.Bold)
                        Text(
                            text = "외부 Shizuku 없이 LG U+ APN · VoLTE · LTE 고정",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.isWorking) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.statusBanner?.let { StatusBannerCard(message = it, isError = state.isErrorBanner) }
            StatusOverviewCard(bridgeState = state.bridgeState, selectedSim = state.selectedSim)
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
            AttributionFooterCard(
                resetEnabled = controlsEnabled && state.selectedSim != null,
                onResetAll = callbacks.onResetAll,
            )
        }
    }
}

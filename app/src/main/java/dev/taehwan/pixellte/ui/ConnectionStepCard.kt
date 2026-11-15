package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.model.BridgeState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectionStepCard(
    bridgeState: BridgeState,
    callbacks: MainScreenCallbacks.Connection,
    modifier: Modifier = Modifier,
) {
    val container = if (bridgeState.isReady) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    PixelLteCard(modifier = modifier, containerColor = container) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "1단계 · 내장 권한 브리지",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            SuggestionChip(
                onClick = {},
                label = { Text(phaseBadgeText(bridgeState.phase)) },
            )
        }
        bridgeState.detail?.takeIf { it.isNotBlank() }?.let { detail ->
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        bridgeState.usbBootstrapCommand?.let { cmd ->
            UsbCommandBox(command = cmd, onCopyUsbCommand = callbacks.onCopyUsbCommand)
        }
        if (!bridgeState.isReady) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = callbacks.onStartPairing, enabled = !bridgeState.isBusy) {
                    Text("무선 페어링 및 연결")
                }
                OutlinedButton(onClick = callbacks.onConnectExisting, enabled = !bridgeState.isBusy) {
                    Text("기존 페어링 연결")
                }
                OutlinedButton(onClick = callbacks.onStartUsbWait, enabled = !bridgeState.isBusy) {
                    Text("PC USB ADB 연결")
                }
                OutlinedButton(onClick = callbacks.onOpenDeveloperOptions) {
                    Text("개발자 옵션 열기")
                }
                if (bridgeState.isBusy) {
                    OutlinedButton(onClick = callbacks.onCancel) {
                        Text("연결 취소")
                    }
                }
            }
        }
    }
}

private fun phaseBadgeText(phase: BridgeState.Phase): String = when (phase) {
    BridgeState.Phase.READY -> "연결 완료"
    BridgeState.Phase.WAITING_PAIRING_CODE -> "6자리 코드 대기"
    BridgeState.Phase.WAITING_USB_ADB -> "USB 명령 대기"
    BridgeState.Phase.FAILED -> "확인 필요"
    BridgeState.Phase.DISCONNECTED -> "미연결"
    else -> "진행 중"
}

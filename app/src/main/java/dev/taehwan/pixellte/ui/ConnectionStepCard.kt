package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.model.BridgeState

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
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (bridgeState.isReady) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Text(
                    text = phaseBadgeText(bridgeState.phase),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (bridgeState.isReady) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        if (!bridgeState.isReady) {
            Text(
                text = if (callbacks.isWifiConnected) {
                    "Wi-Fi 연결됨 · 개발자 옵션에서 무선 디버깅을 켠 뒤 아래 버튼으로 연결하세요."
                } else {
                    "Wi-Fi 미연결 · 무선 디버깅을 쓰려면 먼저 Wi-Fi에 연결해야 합니다."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (callbacks.isWifiConnected) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!callbacks.isWifiConnected) {
                    Button(
                        onClick = callbacks.onOpenWifiSettings,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("Wi-Fi 설정 열기")
                    }
                } else {
                    Button(
                        onClick = callbacks.onStartPairing,
                        enabled = !bridgeState.isBusy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("무선 페어링 및 연결")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = callbacks.onConnectExisting,
                        enabled = !bridgeState.isBusy,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text("기존 페어링 연결")
                    }
                    OutlinedButton(
                        onClick = callbacks.onStartUsbWait,
                        enabled = !bridgeState.isBusy,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) {
                        Text("PC USB 연결")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(onClick = callbacks.onOpenDeveloperOptions) {
                        Text("개발자 옵션")
                    }
                    if (callbacks.isWifiConnected) {
                        TextButton(onClick = callbacks.onOpenWifiSettings) {
                            Text("Wi-Fi 설정")
                        }
                    } else {
                        TextButton(onClick = callbacks.onStartPairing, enabled = !bridgeState.isBusy) {
                            Text("무선 페어링")
                        }
                    }
                    if (!callbacks.canDrawOverlays) {
                        TextButton(onClick = callbacks.onRequestOverlayPermission) {
                            Text("숫자 입력창 허용")
                        }
                    }
                    if (bridgeState.isBusy) {
                        TextButton(onClick = callbacks.onCancel) {
                            Text("연결 취소")
                        }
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

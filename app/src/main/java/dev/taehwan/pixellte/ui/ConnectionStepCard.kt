package dev.taehwan.pixellte.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    val hasUsbCommand = !bridgeState.usbBootstrapCommand.isNullOrBlank()
    var showUsbSection by rememberSaveable { mutableStateOf(false) }
    val usbExpanded = showUsbSection || hasUsbCommand || bridgeState.phase == BridgeState.Phase.WAITING_USB_ADB

    PixelLteCard(modifier = modifier) {
        StepCardHeader(
            stepNumber = 1,
            title = "기기 연결",
            badgeText = phaseBadgeText(bridgeState.phase),
            isCompleted = bridgeState.isReady,
            isActive = !bridgeState.isReady,
        )

        if (bridgeState.isReady) {
            Text(
                text = bridgeState.detail?.takeIf { it.isNotBlank() }
                    ?: "기기가 안전하게 연결되었어요. 아래에서 VoLTE를 설정할 수 있습니다.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@PixelLteCard
        }

        Surface(
            shape = InnerSurfaceShape,
            color = if (callbacks.isWifiConnected) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (callbacks.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = if (callbacks.isWifiConnected) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (callbacks.isWifiConnected) {
                        "Wi-Fi 연결됨 · 개발자 옵션에서 무선 디버깅을 켠 뒤 연결해 주세요."
                    } else {
                        "무선 연결을 위해 먼저 Wi-Fi에 연결해 주세요."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (callbacks.isWifiConnected) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                )
            }
        }

        bridgeState.detail?.takeIf { it.isNotBlank() }?.let { detail ->
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!callbacks.isWifiConnected) {
                Button(
                    onClick = callbacks.onOpenWifiSettings,
                    shape = PrimaryButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Wi-Fi 설정 열기", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = callbacks.onStartPairing,
                    enabled = !bridgeState.isBusy,
                    shape = PrimaryButtonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Text("무선으로 연결하기", style = MaterialTheme.typography.labelLarge)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = callbacks.onConnectExisting,
                    enabled = !bridgeState.isBusy,
                    shape = PrimaryButtonShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text("기존 연결로 시작")
                }
                if (bridgeState.isBusy) {
                    OutlinedButton(
                        onClick = callbacks.onCancel,
                        shape = PrimaryButtonShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("취소")
                    }
                }
            }

            val utilityTextColors = ButtonDefaults.textButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                TextButton(onClick = callbacks.onOpenDeveloperOptions, colors = utilityTextColors) {
                    Icon(
                        imageVector = Icons.Rounded.DeveloperMode,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("개발자 옵션")
                }
                if (callbacks.isWifiConnected) {
                    TextButton(onClick = callbacks.onOpenWifiSettings, colors = utilityTextColors) {
                        Text("Wi-Fi 설정")
                    }
                } else {
                    TextButton(
                        onClick = callbacks.onStartPairing,
                        enabled = !bridgeState.isBusy,
                        colors = utilityTextColors,
                    ) {
                        Text("무선 페어링")
                    }
                }
                if (!callbacks.canDrawOverlays) {
                    TextButton(onClick = callbacks.onRequestOverlayPermission, colors = utilityTextColors) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("숫자 입력창 허용")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(InnerSurfaceShape)
                    .clickable { showUsbSection = !usbExpanded }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Usb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "PC USB로 연결 (고급)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Icon(
                    imageVector = if (usbExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (usbExpanded) "접기" else "펼치기",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = usbExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Wi-Fi 없이 PC와 USB 케이블로 연결할 때 사용합니다.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = callbacks.onStartUsbWait,
                        enabled = !bridgeState.isBusy,
                        shape = PrimaryButtonShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text("PC USB 연결 대기 시작")
                    }
                    bridgeState.usbBootstrapCommand?.let { cmd ->
                        UsbCommandBox(
                            command = cmd,
                            onCopyUsbCommand = callbacks.onCopyUsbCommand,
                        )
                    }
                }
            }
        }
    }
}

private fun phaseBadgeText(phase: BridgeState.Phase): String = when (phase) {
    BridgeState.Phase.READY -> "연결됨"
    BridgeState.Phase.WAITING_PAIRING_CODE -> "코드 대기"
    BridgeState.Phase.WAITING_USB_ADB -> "USB 대기"
    BridgeState.Phase.FAILED -> "확인 필요"
    BridgeState.Phase.DISCONNECTED -> "연결 전"
    else -> "연결 중"
}

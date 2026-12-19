package dev.taehwan.pixellte.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.model.LteLockMode
import dev.taehwan.pixellte.model.SimStatus

@Composable
fun SafeLteLockCard(
    enabled: Boolean,
    selectedSim: SimStatus?,
    showForceDialog: Boolean,
    onRequestMode: (LteLockMode) -> Unit,
    onForceDialogDecision: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionEnabled = enabled && selectedSim != null
    val isHardLocked = selectedSim?.hardLteOnlyLocked == true
    val isSoft5gOff = selectedSim?.fiveGDisabledByConfig == true
    val isLocked = isHardLocked || isSoft5gOff

    val currentStatusLabel = when {
        selectedSim == null -> "확인 전"
        isHardLocked -> "LTE 전용"
        isSoft5gOff -> "5G 꺼짐"
        else -> "기본"
    }

    PixelLteCard(modifier = modifier) {
        StepCardHeader(
            stepNumber = 3,
            title = "LTE 고정",
            badgeText = currentStatusLabel,
            isCompleted = isLocked,
            isActive = actionEnabled && selectedSim.imsRegistered && !isLocked,
        )

        Text(
            text = "2단계에서 VoLTE 등록을 확인한 뒤 사용해 주세요. 순정 OS에서는 재부팅 시 VoLTE가 초기화되므로 ‘5G 끄기’를 권장해요.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            NetworkModeOptionTile(
                title = "5G 끄기",
                subtitle = "안전하게 LTE 유지",
                badge = "권장",
                selected = isSoft5gOff && !isHardLocked,
                enabled = actionEnabled,
                onClick = { onRequestMode(LteLockMode.SOFT_DISABLE_5G) },
                modifier = Modifier.weight(1f),
            )
            NetworkModeOptionTile(
                title = "LTE 전용",
                subtitle = "3G·5G 모두 차단",
                badge = null,
                selected = isHardLocked,
                enabled = actionEnabled,
                onClick = { onRequestMode(LteLockMode.HARD_LTE_ONLY) },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = { onRequestMode(LteLockMode.RESTORE_ORIGINAL) },
                enabled = actionEnabled,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = " 원래 네트워크로 되돌리기",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }

    if (showForceDialog) {
        ForceHardLteWarningDialog(
            onConfirm = { onForceDialogDecision(true) },
            onDismiss = { onForceDialogDecision(false) },
        )
    }
}

@Composable
private fun NetworkModeOptionTile(
    title: String,
    subtitle: String,
    badge: String?,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val borderColor = when {
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }
    val titleColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        selected -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 84.dp),
        shape = InnerSurfaceShape,
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 0.75.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                    )
                    if (!badge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "적용됨",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = if (selected) "현재 적용됨" else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = subtitleColor,
            )
        }
    }
}

package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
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
    val currentStatusLabel = when {
        selectedSim == null -> "확인 전"
        isHardLocked -> "LTE 전용"
        isSoft5gOff -> "5G 꺼짐"
        else -> "기본"
    }
    PixelLteCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "3단계 · 안전 LTE 고정",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isHardLocked || isSoft5gOff) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ) {
                Text(
                    text = currentStatusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isHardLocked || isSoft5gOff) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Text(
            text = "2단계로 VoLTE(IMS) 등록을 확인한 뒤 사용하세요. 순정 OS에서는 재부팅 시 VoLTE가 초기화되므로 '5G 끄기'를 권장합니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isSoft5gOff && !isHardLocked) {
                Button(
                    onClick = { onRequestMode(LteLockMode.SOFT_DISABLE_5G) },
                    enabled = actionEnabled,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("5G 끄기 (적용됨)")
                }
            } else {
                OutlinedButton(
                    onClick = { onRequestMode(LteLockMode.SOFT_DISABLE_5G) },
                    enabled = actionEnabled,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("5G 끄기 (권장)")
                }
            }
            if (isHardLocked) {
                Button(
                    onClick = { onRequestMode(LteLockMode.HARD_LTE_ONLY) },
                    enabled = actionEnabled,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("LTE 전용 (적용됨)")
                }
            } else {
                OutlinedButton(
                    onClick = { onRequestMode(LteLockMode.HARD_LTE_ONLY) },
                    enabled = actionEnabled,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("LTE 전용 고정")
                }
            }
        }
        TextButton(
            onClick = { onRequestMode(LteLockMode.RESTORE_ORIGINAL) },
            enabled = actionEnabled,
        ) {
            Text("원래 네트워크 복구")
        }
    }
    if (showForceDialog) {
        ForceHardLteWarningDialog(
            onConfirm = { onForceDialogDecision(true) },
            onDismiss = { onForceDialogDecision(false) },
        )
    }
}

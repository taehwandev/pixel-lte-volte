package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.model.LteLockMode
import dev.taehwan.pixellte.model.SimStatus

@OptIn(ExperimentalLayoutApi::class)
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
    PixelLteCard(modifier = modifier) {
        Text(
            text = "3단계 · 안전 LTE 고정",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "한국(특히 LG U+)에서는 3G 음성망이 없으므로 2단계로 VoLTE(IMS) 등록을 확인한 뒤 LTE 고정을 적용하세요.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { onRequestMode(LteLockMode.SOFT_DISABLE_5G) },
                enabled = actionEnabled,
            ) {
                Text("5G 끄기 (안전 LTE 권장)")
            }
            OutlinedButton(
                onClick = { onRequestMode(LteLockMode.HARD_LTE_ONLY) },
                enabled = actionEnabled,
            ) {
                Text("LTE 전용 고정 (재부팅 유지)")
            }
            TextButton(
                onClick = { onRequestMode(LteLockMode.RESTORE_ORIGINAL) },
                enabled = actionEnabled,
            ) {
                Text("원래 네트워크 복구")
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

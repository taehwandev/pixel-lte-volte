package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.model.SimStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimSelectorSection(
    enabled: Boolean,
    sims: List<SimStatus>,
    selectedSim: SimStatus?,
    onSelectSim: (Int) -> Unit,
    onRefreshSims: () -> Unit,
) {
    if (sims.isEmpty()) {
        Text(
            text = if (enabled) "감지된 유심이 없습니다. [유심 새로고침]을 눌러 주세요." else "1단계 연결 완료 후 유심 및 IMS 상태가 표시됩니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (enabled) {
            OutlinedButton(onClick = onRefreshSims) { Text("유심 새로고침") }
        }
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sims.forEach { sim ->
            FilterChip(
                selected = sim.subId == selectedSim?.subId,
                onClick = { onSelectSim(sim.subId) },
                label = {
                    Text(
                        text = "${sim.displayName} (${sim.mcc}/${sim.mnc})",
                        style = MaterialTheme.typography.labelLarge.merge(
                            TextStyle(fontFeatureSettings = "tnum"),
                        ),
                    )
                },
            )
        }
        OutlinedButton(onClick = onRefreshSims, enabled = enabled) {
            Text("상태 새로고침")
        }
    }
    selectedSim?.let { sim ->
        val imsText = if (sim.imsRegistered) "IMS 등록됨 (통화 가능)" else "IMS 미등록"
        val lockText = when {
            sim.hardLteOnlyLocked -> "LTE 전용 하드 고정"
            sim.fiveGDisabledByConfig -> "5G 꺼짐 (안전 LTE)"
            else -> "기본 네트워크"
        }
        Text(
            text = "통신사: ${sim.carrierName.ifBlank { "확인 중" }} · $imsText · $lockText",
            style = MaterialTheme.typography.bodyMedium,
            color = if (sim.imsRegistered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Medium,
        )
    }
}

package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.model.BridgeState
import dev.taehwan.pixellte.model.SimStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatusOverviewCard(
    bridgeState: BridgeState,
    selectedSim: SimStatus?,
    modifier: Modifier = Modifier,
) {
    val imsReady = selectedSim?.imsRegistered == true
    val container = when {
        imsReady -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        bridgeState.isReady -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    PixelLteCard(modifier = modifier, containerColor = container) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selectedSim?.carrierName?.ifBlank { selectedSim.displayName } ?: "기기 상태 요약",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            selectedSim?.let { sim ->
                Text(
                    text = "SIM ${sim.slotIndex + 1} · ${sim.mcc}/${sim.mnc}",
                    style = MaterialTheme.typography.labelMedium.merge(
                        TextStyle(fontFeatureSettings = "tnum"),
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusPill(
                label = "브리지",
                value = if (bridgeState.isReady) "연결됨" else "대기 중",
                highlighted = bridgeState.isReady,
            )
            StatusPill(
                label = "VoLTE",
                value = when {
                    selectedSim == null -> "유심 확인 전"
                    selectedSim.imsRegistered -> "IMS 등록됨"
                    else -> "미등록"
                },
                highlighted = imsReady,
            )
            StatusPill(
                label = "망 고정",
                value = when {
                    selectedSim == null -> "기본"
                    selectedSim.hardLteOnlyLocked -> "LTE 전용"
                    selectedSim.fiveGDisabledByConfig -> "5G 꺼짐"
                    else -> "기본"
                },
                highlighted = selectedSim?.hardLteOnlyLocked == true || selectedSim?.fiveGDisabledByConfig == true,
            )
        }
    }
}

@Composable
private fun StatusPill(
    label: String,
    value: String,
    highlighted: Boolean,
) {
    val bg: Color = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val fg: Color = if (highlighted) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
            Text(text = value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = fg)
        }
    }
}

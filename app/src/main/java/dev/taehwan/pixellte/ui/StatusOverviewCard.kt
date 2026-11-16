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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusPill(
                label = "브리지",
                value = if (bridgeState.isReady) "연결됨" else "대기 중",
                highlighted = bridgeState.isReady,
                modifier = Modifier.weight(1f),
            )
            StatusPill(
                label = "VoLTE",
                value = when {
                    selectedSim == null -> "확인 전"
                    selectedSim.imsRegistered -> "IMS 등록됨"
                    else -> "미등록"
                },
                highlighted = imsReady,
                modifier = Modifier.weight(1f),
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
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatusPill(
    label: String,
    value: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg: Color = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fg: Color = if (highlighted) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg,
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) fg.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = fg,
            )
        }
    }
}

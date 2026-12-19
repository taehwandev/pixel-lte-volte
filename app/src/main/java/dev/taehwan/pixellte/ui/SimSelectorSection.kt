package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val semantic = LocalPixelLteColors.current
    if (sims.isEmpty()) {
        Surface(
            shape = InnerSurfaceShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SimCard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (enabled) {
                        "감지된 유심이 없어요. 새로고침을 눌러 다시 확인해 주세요."
                    } else {
                        "1단계 연결이 끝나면 유심과 VoLTE 상태가 표시돼요."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (enabled) {
            OutlinedButton(
                onClick = onRefreshSims,
                shape = PrimaryButtonShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("유심 새로고침")
            }
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                sims.forEach { sim ->
                    val label = sim.carrierName.ifBlank { sim.displayName }
                    FilterChip(
                        selected = sim.subId == selectedSim?.subId,
                        onClick = { onSelectSim(sim.subId) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.SimCard,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = "SIM ${sim.slotIndex + 1} · $label",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                    )
                }
            }
            IconButton(
                onClick = onRefreshSims,
                enabled = enabled,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "상태 새로고침",
                    tint = if (enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    },
                )
            }
        }

        selectedSim?.let { sim ->
            val imsReady = sim.imsRegistered
            val statusBg = if (imsReady) semantic.successContainer else semantic.warningContainer
            val statusFg = if (imsReady) semantic.onSuccessContainer else semantic.onWarningContainer
            val statusIconTint = if (imsReady) semantic.success else semantic.warning
            val carrierText = sim.carrierName.ifBlank { sim.displayName.ifBlank { "확인 중" } }
            val imsText = if (imsReady) "VoLTE 등록됨 (통화 가능)" else "VoLTE 미등록"

            Surface(
                shape = InnerSurfaceShape,
                color = statusBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (imsReady) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                        contentDescription = null,
                        tint = statusIconTint,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "$carrierText · $imsText",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusFg,
                    )
                }
            }
        }
    }
}

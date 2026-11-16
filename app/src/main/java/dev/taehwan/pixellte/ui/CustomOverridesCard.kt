package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.bridge.BridgeConstants
import dev.taehwan.pixellte.model.SimStatus
import dev.taehwan.pixellte.telephony.CarrierOverrideSpecBuilder

@Composable
fun CustomOverridesCard(
    enabled: Boolean,
    selectedSim: SimStatus?,
    onApplyCarrierName: (String) -> Unit,
    onApplyUserAgent: (String) -> Unit,
    onResetCarrierConfig: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actionEnabled = enabled && selectedSim != null
    var showCarrierDialog by rememberSaveable { mutableStateOf(false) }
    var showUserAgentDialog by rememberSaveable { mutableStateOf(false) }

    val displayedCarrierName = when {
        selectedSim == null -> "유심 확인 전"
        selectedSim.carrierNameOverride.isNotBlank() -> "${selectedSim.carrierNameOverride} (오버라이드 적용됨)"
        selectedSim.carrierName.isNotBlank() -> selectedSim.carrierName
        else -> "미설정"
    }
    val displayedUserAgent = when {
        selectedSim == null -> "유심 확인 전"
        selectedSim.currentUserAgent.isNotBlank() -> selectedSim.currentUserAgent
        else -> "기본값"
    }

    PixelLteCard(modifier = modifier) {
        Text(
            text = "커스텀 오버라이드 (초기화로 복구)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "LG U+ 통신사 추노마크 중복(LG U+ - LG U+)을 정리하거나 IMS User-Agent를 직접 지정할 수 있습니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OverrideValueRow(
            title = "통신사 이름 (Carrier Name)",
            value = displayedCarrierName,
            enabled = actionEnabled,
            onEdit = { showCarrierDialog = true },
        )
        OverrideValueRow(
            title = "IMS User-Agent",
            value = displayedUserAgent,
            enabled = actionEnabled,
            onEdit = { showUserAgentDialog = true },
        )
        Text(
            text = "이 설정은 개별 끄기 스위치가 없으며, 아래 초기화 버튼으로 선택한 유심의 모든 CarrierConfig 오버라이드와 백업된 VoLTE 설정을 복구할 수 있습니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
            onClick = onResetCarrierConfig,
            enabled = actionEnabled,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = "캐리어 설정 초기화 (Reset carrier configuration)",
                color = if (actionEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showCarrierDialog) {
        val initial = selectedSim?.carrierNameOverride?.ifBlank { null }
            ?: selectedSim?.carrierName?.ifBlank { null }
            ?: "LG U+"
        CustomValueEditDialog(
            title = "통신사 이름 (Carrier Name)",
            description = "상태표시줄·잠금화면 통신사 표기를 덮어씁니다. LG U+ 중복 표기(LG U+ - LG U+)가 보이면 'LG U+'로 지정해 주세요.",
            label = "표시할 통신사 이름",
            initialValue = initial,
            presets = listOf("LG U+" to "LG U+", "LGU+" to "LGU+", "KT" to "KT"),
            onConfirm = {
                showCarrierDialog = false
                onApplyCarrierName(it)
            },
            onDismiss = { showCarrierDialog = false },
        )
    }

    if (showUserAgentDialog) {
        val initial = selectedSim?.currentUserAgent?.ifBlank { null }
            ?: BridgeConstants.LGU_IMS_USER_AGENT
        CustomValueEditDialog(
            title = "IMS User-Agent",
            description = "IMS 등록 시 사용하는 User-Agent 문자열을 지정합니다.",
            label = "IMS User-Agent",
            initialValue = initial,
            presets = listOf(
                "LG U+ OMD" to BridgeConstants.LGU_IMS_USER_AGENT,
                "TTA-VoLTE/3.0 기본" to CarrierOverrideSpecBuilder.KOREA_DEFAULT_TTA_USER_AGENT,
            ),
            onConfirm = {
                showUserAgentDialog = false
                onApplyUserAgent(it)
            },
            onDismiss = { showUserAgentDialog = false },
        )
    }
}

@Composable
private fun OverrideValueRow(
    title: String,
    value: String,
    enabled: Boolean,
    onEdit: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onEdit,
                enabled = enabled,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("수정")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomValueEditDialog(
    title: String,
    description: String,
    label: String,
    initialValue: String,
    presets: List<Pair<String, String>>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable(title, initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(label) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    presets.forEach { (chipLabel, presetValue) ->
                        AssistChip(
                            onClick = { text = presetValue },
                            label = { Text(chipLabel) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank(),
            ) {
                Text("적용")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        },
    )
}

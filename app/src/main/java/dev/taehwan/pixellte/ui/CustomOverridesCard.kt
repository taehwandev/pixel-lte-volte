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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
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
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showCarrierDialog by rememberSaveable { mutableStateOf(false) }
    var showUserAgentDialog by rememberSaveable { mutableStateOf(false) }

    val displayedCarrierName = when {
        selectedSim == null -> "유심 확인 전"
        selectedSim.carrierNameOverride.isNotBlank() -> "${selectedSim.carrierNameOverride} (적용됨)"
        selectedSim.carrierName.isNotBlank() -> selectedSim.carrierName
        else -> "미설정"
    }
    val displayedUserAgent = when {
        selectedSim == null -> "유심 확인 전"
        selectedSim.currentUserAgent.isNotBlank() -> selectedSim.currentUserAgent
        else -> "기본값"
    }

    PixelLteCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(InnerSurfaceShape)
                .clickable { expanded = !expanded }
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "고급 설정",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "통신사 이름 · IMS User-Agent · 캐리어 초기화",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "고급 설정 접기" else "고급 설정 열기",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text(
                    text = "LG U+ 통신사 중복 표기(LG U+ - LG U+)를 정리하거나 IMS User-Agent를 직접 지정할 수 있어요.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OverrideValueRow(
                    title = "통신사 표시 이름",
                    value = displayedCarrierName,
                    isMonospace = false,
                    enabled = actionEnabled,
                    onEdit = { showCarrierDialog = true },
                )
                OverrideValueRow(
                    title = "IMS User-Agent",
                    value = displayedUserAgent,
                    isMonospace = selectedSim?.currentUserAgent?.isNotBlank() == true,
                    enabled = actionEnabled,
                    onEdit = { showUserAgentDialog = true },
                )
                Text(
                    text = "이 설정은 개별 끄기 스위치가 없으며, 아래 버튼으로 선택한 유심의 모든 캐리어 오버라이드와 백업된 VoLTE 설정을 복구할 수 있어요.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = onResetCarrierConfig,
                    enabled = actionEnabled,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = if (actionEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "캐리어 설정 초기화",
                        color = if (actionEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showCarrierDialog) {
        val initial = selectedSim?.carrierNameOverride?.ifBlank { null }
            ?: selectedSim?.carrierName?.ifBlank { null }
            ?: "LG U+"
        CustomValueEditDialog(
            title = "통신사 표시 이름",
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
    isMonospace: Boolean,
    enabled: Boolean,
    onEdit: () -> Unit,
) {
    Surface(
        shape = InnerSurfaceShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onEdit,
                enabled = enabled,
                shape = PrimaryButtonShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.heightIn(min = 44.dp),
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
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
            Button(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank(),
                shape = PrimaryButtonShape,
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

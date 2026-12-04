package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.model.KoreaSetupConfig

@Composable
fun AdvancedKoreaOptions(
    enabled: Boolean,
    config: KoreaSetupConfig,
    onUpdateConfig: ((KoreaSetupConfig) -> KoreaSetupConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        OptionCheckRow(
            label = "유심 통신사 코드 자동 감지",
            subtitle = "해제 시 MCC/MNC(예: 450/06)를 직접 지정합니다",
            checked = config.useDetectedSimMccMnc,
            enabled = enabled,
            onCheckedChange = { v -> onUpdateConfig { it.copy(useDetectedSimMccMnc = v) } },
        )
        if (!config.useDetectedSimMccMnc) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = config.customMcc,
                    onValueChange = { v -> onUpdateConfig { it.copy(customMcc = v.take(3)) } },
                    enabled = enabled,
                    label = { Text("MCC") },
                    singleLine = true,
                    modifier = Modifier.width(110.dp),
                )
                OutlinedTextField(
                    value = config.customMnc,
                    onValueChange = { v -> onUpdateConfig { it.copy(customMnc = v.take(3)) } },
                    enabled = enabled,
                    label = { Text("MNC (LGU+ 06)") },
                    singleLine = true,
                    modifier = Modifier.width(148.dp),
                )
            }
        }
        OptionCheckRow(
            label = "재부팅 유지 VoLTE",
            subtitle = "순정 OS 미지원(Key 68)으로 현재 비활성화되어 있습니다",
            checked = false,
            enabled = false,
            onCheckedChange = {},
        )
    }
}

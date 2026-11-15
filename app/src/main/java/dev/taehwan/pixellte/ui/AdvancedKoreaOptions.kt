package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TextButton(
            onClick = { expanded = !expanded },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = if (expanded) "고급 설정 접기 (MCC/MNC · Key 68)" else "고급 설정 열기 (MCC/MNC · Key 68)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        if (!expanded) return@Column
        OptionCheckRow(
            label = "유심 MCC/MNC 자동 감지 사용 (해제 시 450/06 수동 지정)",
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
                    modifier = Modifier.width(140.dp),
                )
            }
        }
        OptionCheckRow(
            label = "실험적 재부팅 유지 VoLTE (Provisioning Key 68)",
            checked = config.enablePersistentVolte,
            enabled = enabled,
            onCheckedChange = { v -> onUpdateConfig { it.copy(enablePersistentVolte = v) } },
        )
    }
}

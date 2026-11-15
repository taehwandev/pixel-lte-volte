package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.model.KoreaSetupConfig
import dev.taehwan.pixellte.model.SimStatus

data class KoreaVolteViewModelInput(
    val enabled: Boolean,
    val sims: List<SimStatus>,
    val selectedSim: SimStatus?,
    val config: KoreaSetupConfig,
    val showApnSettingsAction: Boolean,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KoreaVolteApnCard(
    input: KoreaVolteViewModelInput,
    callbacks: MainScreenCallbacks.KoreaSetup,
    modifier: Modifier = Modifier,
) {
    val config = input.config
    val enabled = input.enabled
    PixelLteCard(modifier = modifier) {
        Text(
            text = "2단계 · 한국 VoLTE + LG U+ APN",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        SimSelectorSection(
            enabled = enabled,
            sims = input.sims,
            selectedSim = input.selectedSim,
            onSelectSim = callbacks.onSelectSim,
            onRefreshSims = callbacks.onRefreshSims,
        )
        Text(
            text = "LG U+ APN 및 OMD User-Agent는 기본 On 상태입니다. KT/SKT 유심에서도 기존 기본 데이터 APN(preferapn)은 안전하게 유지됩니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OptionCheckRow("VoLTE 활성화 및 APN 잠금 해제", config.enableVolte, enabled) { v ->
            callbacks.onUpdateConfig { it.copy(enableVolte = v) }
        }
        OptionCheckRow("LG U+ 데이터/MMS APN 등록 (internet.lguplus.co.kr)", config.installLguDataApn, enabled) { v ->
            callbacks.onUpdateConfig { it.copy(installLguDataApn = v) }
        }
        OptionCheckRow("LG U+ IMS APN 등록 (apn=ims, type=ims)", config.installImsApn, enabled) { v ->
            callbacks.onUpdateConfig { it.copy(installImsApn = v) }
        }
        OptionCheckRow("LG U+ 공식 OMD IMS User-Agent 적용 (수·발신 필수)", config.applyLguUserAgent, enabled) { v ->
            callbacks.onUpdateConfig { it.copy(applyLguUserAgent = v) }
        }
        AdvancedKoreaOptions(
            enabled = enabled,
            config = config,
            onUpdateConfig = callbacks.onUpdateConfig,
        )
        val applyLabel = if (config.installLguDataApn || config.installImsApn || config.applyLguUserAgent) {
            "한국 VoLTE + LG U+ APN 원탭 적용"
        } else {
            "한국 VoLTE 원탭 적용"
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = callbacks.onApplySetup, enabled = enabled && input.selectedSim != null) {
                Text(applyLabel)
            }
            OutlinedButton(onClick = callbacks.onRestartIms, enabled = enabled && input.selectedSim != null) {
                Text("IMS 재등록")
            }
            if (input.showApnSettingsAction) {
                OutlinedButton(onClick = callbacks.onCopyApnAndOpenSettings) {
                    Text("APN 값 복사 후 설정 열기")
                }
            }
        }
    }
}

package dev.taehwan.pixellte.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

@Composable
fun KoreaVolteApnCard(
    input: KoreaVolteViewModelInput,
    callbacks: MainScreenCallbacks.KoreaSetup,
    modifier: Modifier = Modifier,
) {
    val config = input.config
    val enabled = input.enabled
    val imsRegistered = input.selectedSim?.imsRegistered == true
    val isLguPreset = config.installLguDataApn || config.installImsApn || config.applyLguUserAgent
    var showDetailOptions by rememberSaveable { mutableStateOf(false) }

    val badgeText = when {
        imsRegistered -> "등록됨"
        input.selectedSim != null -> "설정 필요"
        else -> null
    }

    PixelLteCard(modifier = modifier) {
        StepCardHeader(
            stepNumber = 2,
            title = "VoLTE 설정",
            badgeText = badgeText,
            isCompleted = imsRegistered,
            isActive = enabled && !imsRegistered,
        )

        SimSelectorSection(
            enabled = enabled,
            sims = input.sims,
            selectedSim = input.selectedSim,
            onSelectSim = callbacks.onSelectSim,
            onRefreshSims = callbacks.onRefreshSims,
        )

        Text(
            text = if (isLguPreset) {
                "통신사에 맞춰 VoLTE와 LG U+ APN 설정이 자동으로 선택되었어요. 재부팅하면 설정이 초기화되므로 다시 적용해 주세요."
            } else {
                "통신사에 맞춰 한국 VoLTE 설정이 자동으로 선택되었어요. 재부팅하면 설정이 초기화되므로 다시 적용해 주세요."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val applyLabel = if (isLguPreset) {
            "VoLTE · LG U+ 설정 적용"
        } else {
            "한국 VoLTE 원탭 적용"
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = callbacks.onApplySetup,
                enabled = enabled && input.selectedSim != null,
                shape = PrimaryButtonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoFixHigh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(applyLabel, style = MaterialTheme.typography.labelLarge)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = callbacks.onRestartIms,
                    enabled = enabled && input.selectedSim != null,
                    shape = PrimaryButtonShape,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text("IMS 재등록")
                }
                if (input.showApnSettingsAction) {
                    OutlinedButton(
                        onClick = callbacks.onCopyApnAndOpenSettings,
                        shape = PrimaryButtonShape,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text("APN 수동 설정")
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(InnerSurfaceShape)
                .clickable { showDetailOptions = !showDetailOptions }
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "세부 옵션 · 고급 설정",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                )
            }
            Icon(
                imageVector = if (showDetailOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (showDetailOptions) "접기" else "펼치기",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        AnimatedVisibility(visible = showDetailOptions) {
            Surface(
                shape = InnerSurfaceShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    OptionCheckRow(
                        label = "VoLTE 활성화 및 APN 잠금 해제",
                        checked = config.enableVolte,
                        enabled = enabled,
                    ) { v ->
                        callbacks.onUpdateConfig { it.copy(enableVolte = v) }
                    }
                    OptionCheckRow(
                        label = "LG U+ 데이터·MMS APN 등록",
                        subtitle = "internet.lguplus.co.kr",
                        checked = config.installLguDataApn,
                        enabled = enabled,
                    ) { v ->
                        callbacks.onUpdateConfig { it.copy(installLguDataApn = v) }
                    }
                    OptionCheckRow(
                        label = "LG U+ IMS APN 등록",
                        subtitle = "apn=ims, type=ims",
                        checked = config.installImsApn,
                        enabled = enabled,
                    ) { v ->
                        callbacks.onUpdateConfig { it.copy(installImsApn = v) }
                    }
                    OptionCheckRow(
                        label = "LG U+ 공식 OMD IMS User-Agent 적용",
                        subtitle = "수·발신 호환을 위해 권장됩니다",
                        checked = config.applyLguUserAgent,
                        enabled = enabled,
                    ) { v ->
                        callbacks.onUpdateConfig { it.copy(applyLguUserAgent = v) }
                    }
                    AdvancedKoreaOptions(
                        enabled = enabled,
                        config = config,
                        onUpdateConfig = callbacks.onUpdateConfig,
                    )
                }
            }
        }
    }
}

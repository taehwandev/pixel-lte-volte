package dev.taehwan.pixellte.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.model.BridgeState
import dev.taehwan.pixellte.model.SimStatus

@Composable
fun StatusOverviewCard(
    bridgeState: BridgeState,
    selectedSim: SimStatus?,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPixelLteColors.current
    val imsReady = selectedSim?.imsRegistered == true
    val carrierDisplay = selectedSim?.carrierName?.ifBlank { selectedSim.displayName }

    val heroIcon: ImageVector
    val heroIconBg: Color
    val heroIconTint: Color
    val heroTitle: String
    val heroSubtitle: String
    val cardContainer: Color
    val cardBorder: Color?

    when {
        imsReady -> {
            heroIcon = Icons.Rounded.CheckCircle
            heroIconBg = semantic.successContainer
            heroIconTint = semantic.success
            heroTitle = "VoLTE 통화 준비 완료"
            heroSubtitle = "${carrierDisplay ?: "유심"} · 고음질 통화와 문자를 사용할 수 있어요"
            cardContainer = MaterialTheme.colorScheme.surfaceContainerLow
            cardBorder = semantic.success.copy(alpha = 0.35f)
        }
        bridgeState.isReady -> {
            heroIcon = Icons.Rounded.PhonelinkSetup
            heroIconBg = MaterialTheme.colorScheme.primaryContainer
            heroIconTint = MaterialTheme.colorScheme.primary
            heroTitle = "기기 연결됨 · VoLTE 설정 필요"
            heroSubtitle = if (carrierDisplay != null) {
                "$carrierDisplay 감지됨 · 아래 2단계에서 VoLTE를 켜 보세요"
            } else {
                "아래 2단계에서 유심을 확인하고 VoLTE를 켜 보세요"
            }
            cardContainer = MaterialTheme.colorScheme.surfaceContainerLow
            cardBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
        }
        else -> {
            heroIcon = Icons.Rounded.Smartphone
            heroIconBg = MaterialTheme.colorScheme.surfaceContainerHigh
            heroIconTint = MaterialTheme.colorScheme.onSurfaceVariant
            heroTitle = "기기 연결이 필요해요"
            heroSubtitle = "1단계에서 무선으로 간편하게 연결해 주세요"
            cardContainer = MaterialTheme.colorScheme.surfaceContainerLow
            cardBorder = null
        }
    }

    PixelLteCard(
        modifier = modifier,
        containerColor = cardContainer,
        borderColor = cardBorder,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(heroIconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = heroIcon,
                    contentDescription = null,
                    tint = heroIconTint,
                    modifier = Modifier.size(26.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = heroTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    selectedSim?.let { sim ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                text = "SIM ${sim.slotIndex + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Text(
                    text = heroSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusTile(
                icon = if (bridgeState.isReady) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                label = "연결",
                value = if (bridgeState.isReady) "연결됨" else "대기 중",
                tone = if (bridgeState.isReady) StatusTone.Positive else StatusTone.Neutral,
                modifier = Modifier.weight(1f),
            )
            StatusTile(
                icon = Icons.Rounded.PhoneInTalk,
                label = "VoLTE",
                value = when {
                    selectedSim == null -> "확인 전"
                    selectedSim.imsRegistered -> "등록됨"
                    else -> "미등록"
                },
                tone = when {
                    imsReady -> StatusTone.Positive
                    selectedSim != null -> StatusTone.Warning
                    else -> StatusTone.Neutral
                },
                modifier = Modifier.weight(1f),
            )
            val lteLocked = selectedSim?.hardLteOnlyLocked == true || selectedSim?.fiveGDisabledByConfig == true
            StatusTile(
                icon = Icons.Rounded.SignalCellularAlt,
                label = "네트워크",
                value = when {
                    selectedSim == null -> "기본"
                    selectedSim.hardLteOnlyLocked -> "LTE 전용"
                    selectedSim.fiveGDisabledByConfig -> "5G 꺼짐"
                    else -> "기본"
                },
                tone = if (lteLocked) StatusTone.Accent else StatusTone.Neutral,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private enum class StatusTone {
    Neutral,
    Accent,
    Positive,
    Warning,
}

@Composable
private fun StatusTile(
    icon: ImageVector,
    label: String,
    value: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalPixelLteColors.current
    val bg: Color
    val iconTint: Color
    val valueColor: Color

    when (tone) {
        StatusTone.Positive -> {
            bg = semantic.successContainer
            iconTint = semantic.success
            valueColor = semantic.onSuccessContainer
        }
        StatusTone.Accent -> {
            bg = MaterialTheme.colorScheme.primaryContainer
            iconTint = MaterialTheme.colorScheme.primary
            valueColor = MaterialTheme.colorScheme.onPrimaryContainer
        }
        StatusTone.Warning -> {
            bg = semantic.warningContainer
            iconTint = semantic.warning
            valueColor = semantic.onWarningContainer
        }
        StatusTone.Neutral -> {
            bg = MaterialTheme.colorScheme.surfaceContainer
            iconTint = MaterialTheme.colorScheme.onSurfaceVariant
            valueColor = MaterialTheme.colorScheme.onSurface
        }
    }

    Surface(
        modifier = modifier,
        shape = InnerSurfaceShape,
        color = bg,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

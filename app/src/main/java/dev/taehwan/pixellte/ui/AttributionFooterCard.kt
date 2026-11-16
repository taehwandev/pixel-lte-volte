package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AttributionFooterCard(
    resetEnabled: Boolean,
    onResetAll: () -> Unit,
    onReportIssue: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(
            onClick = onResetAll,
            enabled = resetEnabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("모든 VoLTE · 네트워크 오버라이드 초기화")
        }
        OutlinedButton(
            onClick = onReportIssue,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("이슈 제보하기 (GitHub Issues)")
        }
        PixelLteCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Text(
                text = "오픈소스 기반 및 라이선스 명시 (Apache License 2.0)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "• 내장 무선 ADB 및 app_process 브리지 아키텍처는 Pixel-Tailor-CN/TensorIMS " +
                    "(Apache-2.0) 및 RikkaApps/Shizuku (Apache-2.0)를 기반으로 Android 16/17 최신 Pixel 환경에 맞게 수정·확장했습니다.\n" +
                    "• 한국 LG U+ 공개 통신 규격(internet.lguplus.co.kr / ims APN / TTA-VoLTE OMD User-Agent) 및 안전 LTE 고정 정책은 독립적으로 구현되었습니다.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

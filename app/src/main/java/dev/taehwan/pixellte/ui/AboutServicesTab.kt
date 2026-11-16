package dev.taehwan.pixellte.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.taehwan.pixellte.BuildConfig

private data class FeaturedService(
    val name: String,
    val badge: String,
    val description: String,
    val url: String,
)

private val featuredServices = listOf(
    FeaturedService(
        name = "Moru (모루)",
        badge = "제작",
        description = "Claude Code·Codex·Antigravity 터미널, Git diff, 모바일 미리보기를 한 화면에서 다루는 Mac ADE 워크벤치",
        url = "https://getmoru.com/moru",
    ),
    FeaturedService(
        name = "Moru Core (모루코어)",
        badge = "제작",
        description = "코딩 에이전트의 작업 흐름·검증·안전 기준을 관리하는 오픈소스 에이전트 코어",
        url = "https://getmoru.com/core",
    ),
    FeaturedService(
        name = "KeyFlow (keyflow.me)",
        badge = "제작",
        description = "Markdown 기반 개발자 기술 블로그·글쓰기 워크스페이스 플랫폼",
        url = "https://www.keyflow.me",
    ),
    FeaturedService(
        name = "Agent Cat",
        badge = "친구 서비스",
        description = "Codex·Claude·Gemini 사용량과 토큰 활동을 깔끔하게 모아 보는 커넥터 & 트래커",
        url = "https://github.com/yong076/agentcat-connectors",
    ),
)

@Composable
fun AboutServicesTab(
    onOpenUrl: (String) -> Unit,
    onReportIssue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpandedWidth = maxWidth >= 680.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (isExpandedWidth) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CreatorSupportCard(
                        onOpenUrl = onOpenUrl,
                        onReportIssue = onReportIssue,
                        modifier = Modifier.weight(1f),
                    )
                    ServicesShowcaseCard(
                        onOpenUrl = onOpenUrl,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                CreatorSupportCard(
                    onOpenUrl = onOpenUrl,
                    onReportIssue = onReportIssue,
                )
                ServicesShowcaseCard(
                    onOpenUrl = onOpenUrl,
                )
            }
        }
    }
}

@Composable
private fun CreatorSupportCard(
    onOpenUrl: (String) -> Unit,
    onReportIssue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PixelLteCard(modifier = modifier) {
        Text(
            text = "만든 사람 · 오픈소스",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Taehwan Kwon (@taehwandev)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Pixel LTE · 한국 VoLTE v${BuildConfig.VERSION_NAME} · Apache License 2.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Button(
            onClick = onReportIssue,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("GitHub 이슈 제보하기")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { onOpenUrl("https://github.com/taehwandev/pixel-lte-volte") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text("GitHub 저장소")
            }
            OutlinedButton(
                onClick = { onOpenUrl("https://github.com/taehwandev") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text("@taehwandev")
            }
        }
    }
}

@Composable
private fun ServicesShowcaseCard(
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    PixelLteCard(modifier = modifier) {
        Text(
            text = "만든 서비스 · 함께 소개하는 도구",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "직접 만든 개발 도구들과 친구가 만든 오픈소스 프로젝트를 함께 소개합니다.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            featuredServices.forEach { service ->
                ServiceRow(service = service, onOpenUrl = onOpenUrl)
            }
        }
    }
}

@Composable
private fun ServiceRow(
    service: FeaturedService,
    onOpenUrl: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = service.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = service.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = service.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = { onOpenUrl(service.url) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("열기")
            }
        }
    }
}

package dev.taehwan.pixellte.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun ForceHardLteWarningDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("IMS(VoLTE) 미등록 경고") },
        text = {
            Text(
                "현재 유심이 IMS(VoLTE)에 등록되어 있지 않습니다. 이 상태에서 LTE 전용 하드 고정을 걸면 " +
                    "3G 폴백이 함께 차단되어 전화 수·발신이 되지 않을 수 있습니다.\n\n" +
                    "먼저 2단계 [한국 VoLTE + LG U+ APN 원탭 적용]을 권장합니다. 그래도 강제로 고정할까요?",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("강제로 LTE 전용 고정")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        },
    )
}

package dev.taehwan.pixellte.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = {
            Text(
                text = "VoLTE가 아직 등록되지 않았어요",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Text(
                text = "현재 유심이 VoLTE(IMS)에 등록되어 있지 않습니다. 이 상태에서 LTE 전용으로 고정하면 " +
                    "3G 통화 전환이 차단되어 전화 수·발신이 되지 않을 수 있어요.\n\n" +
                    "먼저 2단계에서 VoLTE 설정을 적용하는 것을 권장합니다. 그래도 강제로 고정할까요?",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = PrimaryButtonShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text("강제로 고정")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("취소")
            }
        },
    )
}

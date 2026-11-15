package dev.taehwan.pixellte

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import dev.taehwan.pixellte.ui.MainScreen
import dev.taehwan.pixellte.ui.MainViewModel
import dev.taehwan.pixellte.ui.PixelLteTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as PixelLteApp).gateway)
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestRuntimePermissionsIfNeeded()
        setContent {
            PixelLteTheme {
                MainScreen(
                    viewModel = viewModel,
                    onOpenDeveloperOptions = ::openDeveloperOptions,
                    onCopyUsbCommand = ::copyUsbCommand,
                    onCopyApnAndOpenSettings = ::copyApnGuideAndOpenSettings,
                )
            }
        }
    }

    private fun requestRuntimePermissionsIfNeeded() {
        val needed = buildList {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT >= ANDROID_17_SDK &&
                checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.ACCESS_LOCAL_NETWORK)
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    private fun openDeveloperOptions() {
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
            .onFailure { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }

    private fun copyUsbCommand() {
        val command = viewModel.uiState.value.bridgeState.usbBootstrapCommand ?: return
        copyToClipboard("USB ADB 명령어", command)
        Toast.makeText(this, "USB ADB 명령어를 복사했습니다.", Toast.LENGTH_SHORT).show()
    }

    private fun copyApnGuideAndOpenSettings() {
        val guide = viewModel.uiState.value.manualApnClipboardText
        if (guide.isNotBlank()) {
            copyToClipboard("LG U+ APN 설정값", guide)
            Toast.makeText(this, "APN 설정값을 클립보드에 복사했습니다.", Toast.LENGTH_SHORT).show()
        }
        val intent = Intent(Settings.ACTION_APN_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
            .onFailure { startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
    }

    private fun copyToClipboard(label: String, value: String) {
        val clipboard = getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
    }

    companion object {
        private const val ANDROID_17_SDK = 37
    }
}

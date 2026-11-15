package dev.taehwan.pixellte.bridge

import android.util.Log
import dev.taehwan.pixellte.adb.AdbIdentityUnavailableException
import dev.taehwan.pixellte.adb.AdbProtocolException
import dev.taehwan.pixellte.adb.AdbServiceRejectedException
import dev.taehwan.pixellte.adb.InvalidPairingCodeException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import java.net.ConnectException
import java.net.SocketTimeoutException
import kotlin.coroutines.coroutineContext

internal object BridgeLaunchGuard {
    private const val TAG = "BridgeLauncher"
    private val mutex = Mutex()

    suspend fun runExclusive(stage: String, block: suspend () -> String?): String? {
        if (!mutex.tryLock()) return "이미 다른 연결 작업이 진행 중입니다."
        return try {
            block()
        } catch (cancelled: CancellationException) {
            if (cancelled is TimeoutCancellationException) {
                coroutineContext.ensureActive()
                "권한 브리지 응답 시간이 초과되었습니다 ($stage)."
            } else {
                throw cancelled
            }
        } catch (failure: Exception) {
            Log.w(TAG, "Bridge launch failed at $stage (${failure.javaClass.simpleName})")
            mapLaunchError(stage, failure)
        } catch (linkage: LinkageError) {
            Log.w(TAG, "Native pairing error at $stage (${linkage.javaClass.simpleName})")
            "네이티브 페어링 모듈을 불러오지 못했습니다."
        } finally {
            mutex.unlock()
        }
    }

    private fun mapLaunchError(stage: String, failure: Exception): String = when (failure) {
        is AdbIdentityUnavailableException ->
            "저장된 무선 디버깅 인증서가 없습니다. 먼저 [무선 페어링 및 연결]을 진행해 주세요."
        is InvalidPairingCodeException ->
            "페어링 코드가 일치하지 않습니다. 무선 디버깅의 새 6자리 코드를 다시 입력해 주세요."
        is AdbServiceRejectedException ->
            "무선 디버깅이 이 앱의 키를 거부했습니다. [무선 페어링 및 연결]로 다시 등록해 주세요."
        is AdbProtocolException -> "무선 ADB 프로토콜 응답이 올바르지 않습니다."
        is SocketTimeoutException -> "무선 디버깅 소켓 응답 시간이 초과되었습니다."
        is ConnectException -> "무선 디버깅 포트 연결이 거부되었습니다. 무선 디버깅이 켜져 있는지 확인해 주세요."
        else -> "연결 실패 ($stage): ${failure.message ?: failure.javaClass.simpleName}"
    }
}

package dev.taehwan.pixellte.bridge

import android.app.Activity
import android.app.IActivityManager
import android.app.IInstrumentationWatcher
import android.app.UiAutomationConnection
import android.content.ComponentName
import android.content.Context
import android.os.Binder
import android.os.Bundle
import android.os.ServiceManager
import android.util.Log

internal class BridgeBrokerDispatcher(
    private val context: Context,
    private val identity: InstalledAppIdentity,
) {
    fun dispatch(
        operationId: String,
        args: Bundle,
        callback: IEmbeddedResult,
        onComplete: (operationId: String, callback: IEmbeddedResult, reply: Bundle) -> Unit,
    ) {
        val session = PrivilegeSessionImpl(context, identity, operationId)
        args.putBinder(BridgeConstants.KEY_SESSION_BINDER, session)
        val watcher = object : IInstrumentationWatcher.Stub() {
            override fun instrumentationStatus(name: ComponentName?, code: Int, results: Bundle?) = Unit
            override fun instrumentationFinished(name: ComponentName?, code: Int, results: Bundle?) {
                val clean = session.finishAndCleanup()
                val reply = if (code == Activity.RESULT_OK && results != null) {
                    Bundle(results)
                } else {
                    errorBundle(
                        results?.getString(BridgeConstants.KEY_ERROR)
                            ?: "권한 브로커 실행이 비정상 종료되었습니다 (code=$code)",
                    )
                }
                if (!clean && reply.getString(BridgeConstants.KEY_ERROR) == null) {
                    reply.putString(BridgeConstants.KEY_ERROR, "권한 위임 해제 확인 실패")
                }
                onComplete(operationId, callback, reply)
            }
        }
        try {
            identity.requireCurrent(context, identity.uid)
            val token = Binder.clearCallingIdentity()
            val started = try {
                val am = IActivityManager.Stub.asInterface(
                    requireNotNull(ServiceManager.getService(Context.ACTIVITY_SERVICE)),
                )
                am.startInstrumentation(
                    ComponentName(BridgeConstants.PACKAGE_NAME, BridgeConstants.BROKER_COMPONENT_CLASS),
                    null, 8, args, watcher, UiAutomationConnection(), identity.userId, null,
                )
            } finally {
                Binder.restoreCallingIdentity(token)
            }
            if (!started) {
                session.finishAndCleanup()
                onComplete(operationId, callback, errorBundle("시스템이 브로커 실행을 거부했습니다."))
            }
        } catch (failure: Throwable) {
            Log.e(TAG, "Broker dispatch failed", failure)
            session.finishAndCleanup()
            onComplete(
                operationId,
                callback,
                errorBundle("브로커 시작 오류: ${failure.message ?: failure.javaClass.simpleName}"),
            )
        }
    }

    private fun errorBundle(message: String): Bundle =
        Bundle().apply { putString(BridgeConstants.KEY_ERROR, message) }

    companion object {
        private const val TAG = "PixelLteBridge"
    }
}

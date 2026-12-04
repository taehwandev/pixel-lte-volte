package dev.taehwan.pixellte.telephony

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import dev.taehwan.pixellte.bridge.BridgeConstants
import dev.taehwan.pixellte.bridge.IPrivilegeSession
import java.lang.reflect.InvocationTargetException

class TelephonyBrokerInstrumentation : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        val args = arguments ?: Bundle()
        Thread {
            val reply = executeSafely(args)
            finish(Activity.RESULT_OK, reply)
        }.start()
    }

    private fun executeSafely(args: Bundle): Bundle {
        val opId = args.getString(BridgeConstants.KEY_OPERATION_ID).orEmpty()
        val binder = args.getBinder(BridgeConstants.KEY_SESSION_BINDER)
        val session = binder?.let(IPrivilegeSession.Stub::asInterface)
            ?: return TelephonyBrokerOperations.errorBundle("권한 세션 바인더가 전달되지 않았습니다.")
        return try {
            session.beginDelegation(opId)
            dispatchAction(args, opId, session)
        } catch (failure: Throwable) {
            val root = (failure as? InvocationTargetException)?.targetException ?: failure
            TelephonyBrokerOperations.errorBundle(root.message ?: "작업 실패 (${root.javaClass.simpleName})")
        } finally {
            runCatching { session.endDelegation(opId) }
        }
    }

    private fun dispatchAction(args: Bundle, opId: String, session: IPrivilegeSession): Bundle {
        val appContext = targetContext.applicationContext
        val backupStore = TelephonyBackupStore(appContext.noBackupFilesDir)
        val persistentVolte = PersistentVolteController(backupStore)
        return when (args.getString(BridgeConstants.KEY_ACTION)) {
            BridgeConstants.ACTION_LOAD_SIMS ->
                TelephonySimLoader.loadSims(appContext, opId, session, backupStore, persistentVolte)
            BridgeConstants.ACTION_APPLY_KOREA_SETUP ->
                TelephonyBrokerOperations.applyKoreaSetup(appContext, args, opId, session, backupStore, persistentVolte)
            BridgeConstants.ACTION_APPLY_LTE_LOCK ->
                TelephonyBrokerOperations.applyLteLock(appContext, args, opId, session, backupStore)
            BridgeConstants.ACTION_APPLY_CUSTOM_OVERRIDE ->
                TelephonyBrokerOperations.applyCustomOverride(appContext, args, opId, session, backupStore)
            BridgeConstants.ACTION_REAPPLY_SAVED_OVERRIDES ->
                TelephonyBrokerOperations.reapplySavedOverrides(appContext, opId, session, backupStore)
            BridgeConstants.ACTION_RESTART_IMS -> TelephonyBrokerOperations.restartIms(args, opId, session)
            BridgeConstants.ACTION_RESTART_MODEM -> TelephonyBrokerOperations.restartModem(appContext, args, opId, session)
            BridgeConstants.ACTION_RESET_CARRIER_CONFIG ->
                TelephonyBrokerOperations.resetCarrierConfig(appContext, args, opId, session, backupStore, persistentVolte)
            BridgeConstants.ACTION_RESET_ALL ->
                TelephonyBrokerOperations.resetAll(appContext, args, opId, session, backupStore, persistentVolte)
            else -> TelephonyBrokerOperations.errorBundle("지원하지 않는 작업 요청입니다.")
        }
    }
}

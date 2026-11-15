package dev.taehwan.pixellte.bridge

import android.app.IActivityManager
import android.content.Context
import android.os.Build
import android.os.ServiceManager
import android.telephony.TelephonyFrameworkInitializer
import com.android.internal.telephony.ISub
import com.android.internal.telephony.ITelephony

internal object PrivilegeServiceRegistry {
    private const val ANDROID_17_SDK = 37
    val DELEGATED_PERMISSIONS = arrayOf(
        "android.permission.MODIFY_PHONE_STATE",
        "android.permission.READ_PRIVILEGED_PHONE_STATE",
        "android.permission.WRITE_APN_SETTINGS",
    )

    fun activityManager(): IActivityManager =
        IActivityManager.Stub.asInterface(
            requireNotNull(ServiceManager.getService(Context.ACTIVITY_SERVICE)),
        )

    fun subscriptionService(): ISub? {
        val binder = ServiceManager.getService("isub")
            ?: runCatching {
                TelephonyFrameworkInitializer.getTelephonyServiceManager()?.subscriptionServiceRegisterer?.get()
            }.getOrNull()
        return ISub.Stub.asInterface(binder)
    }

    fun telephonyService(): ITelephony? {
        val binder = ServiceManager.getService(Context.TELEPHONY_SERVICE)
            ?: runCatching {
                TelephonyFrameworkInitializer.getTelephonyServiceManager()?.telephonyServiceRegisterer?.get()
            }.getOrNull()
        return ITelephony.Stub.asInterface(binder)
    }

    fun stopDelegateShellPermissionCompat(manager: IActivityManager, targetUid: Int) {
        if (Build.VERSION.SDK_INT >= ANDROID_17_SDK) {
            try {
                manager.stopDelegateShellPermissionIdentity(targetUid)
                return
            } catch (_: LinkageError) {
            }
            manager.stopDelegateShellPermissionIdentity()
            return
        }
        try {
            manager.stopDelegateShellPermissionIdentity()
        } catch (_: LinkageError) {
            manager.stopDelegateShellPermissionIdentity(targetUid)
        }
    }
}

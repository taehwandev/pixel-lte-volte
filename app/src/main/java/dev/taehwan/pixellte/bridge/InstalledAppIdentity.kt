/*
 * Based on Pixel-Tailor-CN/TensorIMS InstalledIdentity & BootstrapPlatform (Apache-2.0).
 */
package dev.taehwan.pixellte.bridge

import android.app.IActivityManager
import android.content.AttributionSource
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.IBinder
import android.os.Process
import android.os.ServiceManager
import android.os.UserHandle
import java.io.File
import java.security.MessageDigest

internal data class InstalledAppIdentity(
    val uid: Int,
    val userId: Int,
    val versionCode: Long,
    val signer: String,
    val apkPath: String,
    val nativeLibDir: String,
) {
    fun requireCurrent(context: Context, callingUid: Int) {
        check(callingUid == uid) { "AUTH_FAILED: caller UID mismatch" }
        check(read(context) == this) { "AUTH_FAILED: installation changed" }
        val packages = context.packageManager.getPackagesForUid(uid)?.toSet().orEmpty()
        check(packages == setOf(BridgeConstants.PACKAGE_NAME)) { "AUTH_FAILED: shared UID" }
    }

    companion object {
        fun read(context: Context): InstalledAppIdentity {
            val info = context.packageManager.getPackageInfo(
                BridgeConstants.PACKAGE_NAME,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()),
            )
            val app = requireNotNull(info.applicationInfo)
            check(app.packageName == BridgeConstants.PACKAGE_NAME)
            val certs = requireNotNull(info.signingInfo).apkContentsSigners
            check(certs.isNotEmpty()) { "AUTH_FAILED: missing APK signer" }
            val signerHex = certs.map { sha256Hex(it.toByteArray()) }.sorted().joinToString(",")
            return InstalledAppIdentity(
                uid = app.uid,
                userId = app.uid / 100_000,
                versionCode = info.longVersionCode,
                signer = signerHex,
                apkPath = File(app.sourceDir).canonicalPath,
                nativeLibDir = File(app.nativeLibraryDir).canonicalPath,
            )
        }

        fun sha256Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256")
                .digest(bytes)
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}

internal object BootstrapPlatform {
    fun systemContextForUser(userId: Int): Context {
        require(userId >= 0)
        val threadClass = Class.forName("android.app.ActivityThread")
        val thread = threadClass.getMethod("systemMain").invoke(null)
        val sysContext = threadClass.getMethod("getSystemContext").invoke(thread) as Context
        val user = UserHandle::class.java
            .getDeclaredMethod("of", Int::class.javaPrimitiveType)
            .invoke(null, userId)
        return Context::class.java.getMethod(
            "createContextAsUser",
            UserHandle::class.java,
            Int::class.javaPrimitiveType,
        ).invoke(sysContext, user, 0) as Context
    }

    fun callProvider(method: String, extras: Bundle, userId: Int): Bundle {
        val manager = IActivityManager.Stub.asInterface(
            requireNotNull(ServiceManager.getService(Context.ACTIVITY_SERVICE)),
        )
        var acquired = false
        try {
            val holder = manager.javaClass.getMethod(
                "getContentProviderExternal",
                String::class.java,
                Int::class.javaPrimitiveType,
                IBinder::class.java,
                String::class.java,
            ).invoke(manager, BridgeConstants.PROVIDER_AUTHORITY, userId, null, "PixelLTE bootstrap")
                ?: error("Bridge provider unavailable")
            acquired = true
            val provider = requireNotNull(holder.javaClass.getField("provider").get(holder))
            val source = AttributionSource.Builder(Process.myUid()).build()
            return requireNotNull(
                provider.javaClass.getMethod(
                    "call",
                    AttributionSource::class.java,
                    String::class.java,
                    String::class.java,
                    String::class.java,
                    Bundle::class.java,
                ).invoke(
                    provider,
                    source,
                    BridgeConstants.PROVIDER_AUTHORITY,
                    method,
                    null,
                    extras,
                ) as? Bundle,
            ) { "Bridge provider returned null" }
        } finally {
            if (acquired) {
                runCatching {
                    manager.javaClass.getMethod(
                        "removeContentProviderExternalAsUser",
                        String::class.java,
                        IBinder::class.java,
                        Int::class.javaPrimitiveType,
                    ).invoke(manager, BridgeConstants.PROVIDER_AUTHORITY, null, userId)
                }
            }
        }
    }
}

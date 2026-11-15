/*
 * Based on Pixel-Tailor-CN/TensorIMS ComputerBootstrapMain (Apache-2.0).
 */
package dev.taehwan.pixellte.bridge

import android.os.Bundle
import android.os.Looper
import android.os.Process
import android.util.Log
import dev.taehwan.pixellte.BuildConfig
import org.lsposed.hiddenapibypass.LSPass
import java.io.File
import kotlin.system.exitProcess

object UsbBootstrapMain {
    @Suppress("DEPRECATION")
    @JvmStatic
    fun main(args: Array<String>) {
        var stage = "args"
        try {
            require(Process.myUid() == 0 || Process.myUid() == 2000) { "Unsupported UID" }
            require(args.size == 3) { "Invalid USB bootstrap arguments" }
            val userId = args[0].toInt()
            val launcherPath = File(args[1]).canonicalPath
            val apkPath = File(args[2]).canonicalPath

            LSPass.setHiddenApiExemptions("")
            Looper.prepareMainLooper()
            stage = "context"
            val context = BootstrapPlatform.systemContextForUser(userId)
            val identity = InstalledAppIdentity.read(context)
            val expectedLauncher = File(identity.nativeLibDir, BridgeConstants.NATIVE_STARTER_NAME).canonicalPath
            check(
                identity.userId == userId &&
                    identity.versionCode == BuildConfig.VERSION_CODE.toLong() &&
                    identity.apkPath == apkPath &&
                    expectedLauncher == launcherPath,
            ) { "USB starter path mismatch" }

            stage = "claim"
            val claim = BootstrapPlatform.callProvider(
                BridgeConstants.PROVIDER_METHOD_CLAIM_USB,
                Bundle(),
                userId,
            )
            check(claim.getBoolean("accepted")) { "No active USB bootstrap wait" }
            val challenge = requireNotNull(claim.getString(BridgeConstants.KEY_CHALLENGE))

            stage = "deliver"
            BridgeServerMain.runServerLoop(context, identity, challenge) { server ->
                val extras = Bundle().apply {
                    putString(BridgeConstants.KEY_CHALLENGE, challenge)
                    putBinder(BridgeConstants.KEY_SERVER_BINDER, server)
                }
                val reply = BootstrapPlatform.callProvider(
                    BridgeConstants.PROVIDER_METHOD_DELIVER,
                    extras,
                    userId,
                )
                check(reply.getBoolean("accepted")) { "USB server binder rejected" }
            }
        } catch (failure: Throwable) {
            Log.e("PixelLteBridge", "USB bootstrap failed at $stage (${failure.javaClass.simpleName})")
            exitProcess(1)
        }
    }
}

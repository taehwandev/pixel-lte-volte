/*
 * Based on Pixel-Tailor-CN/TensorIMS EmbeddedServerMain (Apache-2.0).
 */
package dev.taehwan.pixellte.bridge

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.Log
import dev.taehwan.pixellte.BuildConfig
import org.lsposed.hiddenapibypass.LSPass
import kotlin.system.exitProcess

object BridgeServerMain {
    @Suppress("DEPRECATION")
    @JvmStatic
    fun main(args: Array<String>) {
        var stage = "args"
        try {
            require(Process.myUid() == 0 || Process.myUid() == 2000) { "Unsupported UID" }
            require(args.size == 6) { "Invalid bootstrap arguments" }
            val userId = args[0].toInt()
            val uid = args[1].toInt()
            val version = args[2].toLong()
            val signer = args[3]
            val challenge = args[4]
            val apkPath = args[5]
            require(userId >= 0 && uid / 100_000 == userId && challenge.matches(Regex("[a-f0-9]{64}")))

            stage = "platform"
            LSPass.setHiddenApiExemptions("")
            Looper.prepareMainLooper()
            val context = BootstrapPlatform.systemContextForUser(userId)
            val identity = InstalledAppIdentity.read(context)
            require(
                identity.uid == uid &&
                    identity.userId == userId &&
                    identity.versionCode == version &&
                    identity.signer == signer &&
                    identity.apkPath == apkPath &&
                    version == BuildConfig.VERSION_CODE.toLong(),
            ) { "Installation identity mismatch" }

            runServerLoop(context, identity, challenge) { server ->
                val extras = Bundle().apply {
                    putString(BridgeConstants.KEY_CHALLENGE, challenge)
                    putBinder(BridgeConstants.KEY_SERVER_BINDER, server)
                }
                val reply = BootstrapPlatform.callProvider(
                    BridgeConstants.PROVIDER_METHOD_DELIVER,
                    extras,
                    userId,
                )
                check(reply.getBoolean("accepted")) { "Provider rejected server binder" }
            }
        } catch (failure: Throwable) {
            Log.e("PixelLteBridge", "Server bootstrap failed at $stage (${failure.javaClass.simpleName})")
            exitProcess(1)
        }
    }

    internal fun runServerLoop(
        context: Context,
        identity: InstalledAppIdentity,
        challenge: String,
        deliver: (BridgeServer) -> Unit,
    ) {
        val server = BridgeServer(context, identity, challenge) { exitProcess(0) }
        deliver(server)
        val handler = Handler(Looper.getMainLooper())
        val leaseTask = object : Runnable {
            override fun run() {
                server.checkIdleLease()
                handler.postDelayed(this, 2_000L)
            }
        }
        handler.postDelayed(leaseTask, 2_000L)
        Looper.loop()
    }
}

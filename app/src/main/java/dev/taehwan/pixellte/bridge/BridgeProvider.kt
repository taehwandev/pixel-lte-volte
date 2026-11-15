/*
 * Based on Pixel-Tailor-CN/TensorIMS EmbeddedBridgeProvider (Apache-2.0).
 */
package dev.taehwan.pixellte.bridge

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Bundle

class BridgeProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val callerUid = Binder.getCallingUid()
        require(callerUid == 0 || callerUid == 2000) { "AUTH_FAILED: bootstrap UID" }
        val appContext = requireNotNull(context)
        return when (method) {
            BridgeConstants.PROVIDER_METHOD_CLAIM_USB -> BridgeConnectionStore.claimUsbChallenge()
            BridgeConstants.PROVIDER_METHOD_DELIVER -> {
                val payload = requireNotNull(extras)
                val challenge = requireNotNull(payload.getString(BridgeConstants.KEY_CHALLENGE))
                val binder = requireNotNull(payload.getBinder(BridgeConstants.KEY_SERVER_BINDER))
                val accepted = BridgeConnectionStore.accept(appContext, callerUid, challenge, binder)
                Bundle().apply { putBoolean("accepted", accepted) }
            }
            else -> error("Unknown bridge provider method: $method")
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException()

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException()
}

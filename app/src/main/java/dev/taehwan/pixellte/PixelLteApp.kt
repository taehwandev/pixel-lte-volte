package dev.taehwan.pixellte

import android.app.Application
import android.content.Context
import dev.taehwan.pixellte.bridge.EmbeddedPixelLteGateway
import dev.taehwan.pixellte.model.PixelLteGateway
import org.lsposed.hiddenapibypass.LSPass

class PixelLteApp : Application() {
    val gateway: PixelLteGateway by lazy { EmbeddedPixelLteGateway(this) }

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        runCatching { LSPass.setHiddenApiExemptions("") }
    }
}

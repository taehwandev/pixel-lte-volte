/*
 * Based on RikkaApps/Shizuku AdbKey & Pixel-Tailor-CN/TensorIMS AdbIdentity (Apache-2.0).
 */
package dev.taehwan.pixellte.adb

import android.annotation.SuppressLint
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.net.Socket
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPrivateKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAKeyGenParameterSpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.SSLEngine
import javax.net.ssl.X509ExtendedTrustManager

internal class AdbIdentityUnavailableException : IOException("ADB identity unavailable")

internal object AdbIdentityStore {
    private const val WRAP_ALIAS = "dev.taehwan.pixellte.adb.wrap.v1"
    private val AAD = "dev.taehwan.pixellte:adb:v1".toByteArray(Charsets.UTF_8)

    @Synchronized
    fun loadPrivateKey(context: Context, pairing: Boolean): RSAPrivateKey {
        val file = AtomicFile(File(context.noBackupFilesDir, "pixellte_adb_identity.v1"))
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existingWrap = runCatching { store.getKey(WRAP_ALIAS, null) as? SecretKey }.getOrNull()
        if (file.baseFile.exists() && existingWrap != null) {
            val restored = runCatching { decryptKey(file, existingWrap) }.getOrNull()
            if (restored != null) return restored
        }
        if (!pairing) throw AdbIdentityUnavailableException()
        return generateAndPersist(file, existingWrap)
    }

    private fun decryptKey(file: AtomicFile, wrapKey: SecretKey): RSAPrivateKey {
        val encrypted = file.readFully()
        check(encrypted.size in 29..8192)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, wrapKey, GCMParameterSpec(128, encrypted, 0, 12))
        cipher.updateAAD(AAD)
        val clear = cipher.doFinal(encrypted, 12, encrypted.size - 12)
        return try {
            KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(clear)) as RSAPrivateKey
        } finally {
            clear.fill(0)
        }
    }

    private fun generateAndPersist(file: AtomicFile, existingWrap: SecretKey?): RSAPrivateKey {
        val wrapKey = existingWrap ?: KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore",
        ).apply {
            init(
                KeyGenParameterSpec.Builder(
                    WRAP_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setKeySize(256)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build(),
            )
        }.generateKey()
        val privateKey = KeyPairGenerator.getInstance("RSA").apply {
            initialize(RSAKeyGenParameterSpec(2048, RSAKeyGenParameterSpec.F4))
        }.generateKeyPair().private as RSAPrivateKey
        val clear = privateKey.encoded
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, wrapKey)
            cipher.updateAAD(AAD)
            val encrypted = cipher.iv + cipher.doFinal(clear)
            val out = file.startWrite()
            runCatching { out.write(encrypted); file.finishWrite(out) }
                .onFailure { file.failWrite(out) }
                .getOrThrow()
        } finally {
            clear.fill(0)
        }
        return privateKey
    }
}

@SuppressLint("TrustAllX509TrustManager", "CustomX509TrustManager")
internal class AdbLocalTrust : X509ExtendedTrustManager() {
    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    override fun checkClientTrusted(chain: Array<out X509Certificate>?, type: String?) = Unit
    override fun checkClientTrusted(chain: Array<out X509Certificate>?, type: String?, socket: Socket?) = Unit
    override fun checkClientTrusted(chain: Array<out X509Certificate>?, type: String?, engine: SSLEngine?) = Unit
    override fun checkServerTrusted(chain: Array<out X509Certificate>?, type: String?) = Unit
    override fun checkServerTrusted(chain: Array<out X509Certificate>?, type: String?, socket: Socket?) = Unit
    override fun checkServerTrusted(chain: Array<out X509Certificate>?, type: String?, engine: SSLEngine?) = Unit
}

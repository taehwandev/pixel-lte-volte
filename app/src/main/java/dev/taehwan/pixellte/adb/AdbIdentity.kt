/*
 * Based on RikkaApps/Shizuku AdbKey & Pixel-Tailor-CN/TensorIMS AdbIdentity (Apache-2.0).
 */
package dev.taehwan.pixellte.adb

import android.content.Context
import org.bouncycastle.asn1.x500.X500Name
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo
import org.bouncycastle.cert.X509v3CertificateBuilder
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder
import java.io.ByteArrayInputStream
import java.math.BigInteger
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyFactory
import java.security.Principal
import java.security.PrivateKey
import java.security.SecureRandom
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.RSAKeyGenParameterSpec
import java.security.spec.RSAPublicKeySpec
import java.util.Base64
import java.util.Date
import javax.net.ssl.SSLContext
import javax.net.ssl.X509ExtendedKeyManager

internal class AdbIdentity private constructor(private val key: RSAPrivateKey) {
    private val publicKey = KeyFactory.getInstance("RSA")
        .generatePublic(RSAPublicKeySpec(key.modulus, RSAKeyGenParameterSpec.F4)) as RSAPublicKey

    private val certificate: X509Certificate by lazy {
        val name = X500Name("CN=PixelLTE Embedded ADB")
        val builder = X509v3CertificateBuilder(
            name,
            BigInteger.ONE,
            Date(0),
            Date(4102444800000L),
            name,
            SubjectPublicKeyInfo.getInstance(publicKey.encoded),
        )
        val encoded = builder.build(JcaContentSignerBuilder("SHA256withRSA").build(key)).encoded
        CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(encoded)) as X509Certificate
    }

    val adbPublicKey: ByteArray by lazy {
        val r32 = BigInteger.ONE.shiftLeft(32)
        val rr = BigInteger.ONE.shiftLeft(2048).modPow(BigInteger.TWO, publicKey.modulus)
        val buffer = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN)
        buffer.putInt(64).putInt(publicKey.modulus.mod(r32).modInverse(r32).negate().toInt())
        for (number in listOf(publicKey.modulus, rr)) {
            var current = number
            repeat(64) {
                buffer.putInt(current.toInt())
                current = current.shiftRight(32)
            }
        }
        buffer.putInt(publicKey.publicExponent.toInt())
        val base64 = Base64.getEncoder().encodeToString(buffer.array())
        "$base64 PixelLTE@localhost\u0000".toByteArray(Charsets.UTF_8)
    }

    val tlsContext: SSLContext by lazy {
        SSLContext.getInstance("TLSv1.3").apply {
            init(
                arrayOf(object : X509ExtendedKeyManager() {
                    override fun chooseClientAlias(
                        types: Array<out String>,
                        issuers: Array<out Principal>?,
                        socket: Socket?,
                    ): String? = if ("RSA" in types) KEY_ALIAS_NAME else null

                    override fun getCertificateChain(alias: String?): Array<X509Certificate>? =
                        if (alias == KEY_ALIAS_NAME) arrayOf(certificate) else null

                    override fun getPrivateKey(alias: String?): PrivateKey? =
                        if (alias == KEY_ALIAS_NAME) key else null

                    override fun getClientAliases(
                        type: String?,
                        issuers: Array<out Principal>?,
                    ): Array<String>? = if (type == "RSA") arrayOf(KEY_ALIAS_NAME) else null

                    override fun getServerAliases(type: String?, issuers: Array<out Principal>?): Array<String>? = null
                    override fun chooseServerAlias(
                        type: String?,
                        issuers: Array<out Principal>?,
                        socket: Socket?,
                    ): String? = null
                }),
                arrayOf(AdbLocalTrust()),
                SecureRandom(),
            )
        }
    }

    companion object {
        private const val KEY_ALIAS_NAME = "pixellte"

        fun load(context: Context, pairing: Boolean): AdbIdentity =
            AdbIdentity(AdbIdentityStore.loadPrivateKey(context, pairing))
    }
}

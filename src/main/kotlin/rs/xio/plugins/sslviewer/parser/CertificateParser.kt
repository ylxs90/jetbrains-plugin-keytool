package rs.xio.plugins.sslviewer.parser


import org.bouncycastle.cert.X509CertificateHolder
import org.bouncycastle.openssl.PEMParser
import org.bouncycastle.pkcs.PKCS12PfxPdu
import org.bouncycastle.pkcs.PKCS8EncryptedPrivateKeyInfo
import java.io.File
import java.io.StringReader
import java.security.KeyStore
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

data class CertificateInfo(
    val format: String,
    val subject: String,
    val issuer: String,
    val serialNumber: String,
    val notBefore: String,
    val notAfter: String,
    val signatureAlgorithm: String,
    val publicKeyAlgorithm: String,
    val subjectAltNames: List<String>,
    val fingerprint: String,
    val rawDetails: String? = null
)

object CertificateParser {

    fun parse(file: File): Result<List<CertificateInfo>> = runCatching {
        val bytes = file.readBytes()
        val ext = file.extension.lowercase()
        val content = runCatching { file.readText() }.getOrDefault("")

        when {
            ext == "p12" || ext == "pfx" -> parsePKCS12(bytes, file.name)
            ext == "der" || bytes.isProbablyDer() -> parseDER(bytes)
            content.contains("BEGIN") -> parsePEM(content)
            else -> parseDER(bytes) // fallback
        }
    }

    // ── PEM ──────────────────────────────────────────────────────────────
    private fun parsePEM(content: String): List<CertificateInfo> {
        val results = mutableListOf<CertificateInfo>()
        val parser = PEMParser(StringReader(content))
        var obj = parser.readObject()
        while (obj != null) {
            when (obj) {
                is X509CertificateHolder -> results.add(obj.toCertInfo("PEM"))
                is PKCS8EncryptedPrivateKeyInfo -> results.add(
                    CertificateInfo(
                        format = "PKCS#8 (Encrypted Private Key)",
                        subject = "N/A", issuer = "N/A",
                        serialNumber = "N/A", notBefore = "N/A", notAfter = "N/A",
                        signatureAlgorithm = "N/A",
                        publicKeyAlgorithm = obj.encryptionAlgorithm.algorithm.id,
                        subjectAltNames = emptyList(),
                        fingerprint = "N/A",
                        rawDetails = "Encrypted PKCS#8 Private Key"
                    )
                )
                // 可继续扩展 CSR、CRL 等
            }
            obj = parser.readObject()
        }
        return results
    }

    // ── DER ──────────────────────────────────────────────────────────────
    private fun parseDER(bytes: ByteArray): List<CertificateInfo> {
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(bytes.inputStream()) as X509Certificate
        return listOf(cert.toCertInfo("DER"))
    }

    // ── PKCS#12 ──────────────────────────────────────────────────────────
    private fun parsePKCS12(bytes: ByteArray, filename: String): List<CertificateInfo> {
        // 先尝试无密码
        val passwords = listOf(CharArray(0), "changeit".toCharArray(), "password".toCharArray())
        for (pwd in passwords) {
            runCatching {
                val ks = KeyStore.getInstance("PKCS12")
                ks.load(bytes.inputStream(), pwd)
                return ks.aliases().toList().mapNotNull { alias ->
                    (ks.getCertificate(alias) as? X509Certificate)
                        ?.toCertInfo("PKCS#12 [alias: $alias]")
                }
            }
        }
        // 无法自动解密，返回基本信息
        val pfx = PKCS12PfxPdu(bytes)
        return listOf(
            CertificateInfo(
                format = "PKCS#12 (password protected)",
                subject = "Requires password to decrypt",
                issuer = "N/A", serialNumber = "N/A",
                notBefore = "N/A", notAfter = "N/A",
                signatureAlgorithm = "N/A", publicKeyAlgorithm = "N/A",
                subjectAltNames = emptyList(), fingerprint = "N/A",
            )
        )
    }

    // ── 扩展函数 ─────────────────────────────────────────────────────────
    private fun X509CertificateHolder.toCertInfo(format: String): CertificateInfo {
        val cert = toX509Certificate()
        return cert.toCertInfo(format)
    }

    private fun X509CertificateHolder.toX509Certificate(): X509Certificate {
        return CertificateFactory.getInstance("X.509")
            .generateCertificate(encoded.inputStream()) as X509Certificate
    }

    private fun X509Certificate.toCertInfo(format: String): CertificateInfo {
        val san = subjectAlternativeNames?.mapNotNull { it.getOrNull(1)?.toString() } ?: emptyList()
        val fp = fingerprint()
        return CertificateInfo(
            format = format,
            subject = subjectX500Principal.name,
            issuer = issuerX500Principal.name,
            serialNumber = serialNumber.toString(16).uppercase(),
            notBefore = notBefore.toString(),
            notAfter = notAfter.toString(),
            signatureAlgorithm = sigAlgName,
            publicKeyAlgorithm = publicKey.algorithm,
            subjectAltNames = san,
            fingerprint = fp,
            rawDetails = toString()
        )
    }

    private fun X509Certificate.fingerprint(): String {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        return md.digest(encoded).joinToString(":") { "%02X".format(it) }
    }

    private fun ByteArray.isProbablyDer(): Boolean =
        size > 2 && this[0] == 0x30.toByte() && (this[1] == 0x82.toByte() || this[1] == 0x81.toByte())
}
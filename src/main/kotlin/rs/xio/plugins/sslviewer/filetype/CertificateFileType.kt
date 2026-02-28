package rs.xio.plugins.sslviewer.filetype

import com.intellij.openapi.fileTypes.LanguageFileType
import com.intellij.openapi.fileTypes.PlainTextLanguage
import com.intellij.openapi.util.IconLoader
import javax.swing.Icon

class CertificateFileType private constructor() : LanguageFileType(PlainTextLanguage.INSTANCE) {

    companion object {
        @JvmField
        val INSTANCE: CertificateFileType = CertificateFileType()
    }

    override fun getName(): String = "Certificate"

    override fun getDescription(): String =
        "SSL/TLS certificates, keys and CSR files"

    override fun getDefaultExtension(): String = "pem"

    override fun getIcon(): Icon =
        IconLoader.getIcon("/icons/certificateFileType.svg", CertificateFileType::class.java)


}


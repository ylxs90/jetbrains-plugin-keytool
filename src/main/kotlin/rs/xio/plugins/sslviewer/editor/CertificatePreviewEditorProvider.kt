package rs.xio.plugins.sslviewer.editor

import com.intellij.openapi.fileEditor.*
import com.intellij.openapi.fileEditor.impl.text.TextEditorProvider
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.UserDataHolderBase
import com.intellij.openapi.vfs.VirtualFile
import rs.xio.plugins.sslviewer.parser.CertificateParser
import rs.xio.plugins.sslviewer.ui.CertificatePanel
import java.beans.PropertyChangeListener
import javax.swing.JComponent

private val SUPPORTED_EXTENSIONS = setOf(
    "pem", "crt", "cer", "der", "pfx", "p12", "csr"
)

class CertificatePreviewEditorProvider : FileEditorProvider, DumbAware {

    override fun accept(project: Project, file: VirtualFile): Boolean {
        val ext = file.extension?.lowercase() ?: return false
        return ext in SUPPORTED_EXTENSIONS
    }

    override fun createEditor(project: Project, file: VirtualFile): FileEditor {
        val certPanel = CertificatePanel()
        val ioFile = java.io.File(file.path)
        val ext = file.extension?.lowercase()

        // ── 二进制格式：只显示预览，不创建文本编辑器 ─────────────
        if (ext == "p12" || ext == "pfx") {
            val bytes = ioFile.readBytes()
            val auto = CertificateParser.parse(ioFile)
            auto.onSuccess { certs ->
                if (certs.size == 1 && certs.first().format.startsWith("PKCS#12 (password protected)")) {
                    val pwd = com.intellij.openapi.ui.Messages.showPasswordDialog(
                        project,
                        "Enter password for PKCS#12 file:\n${file.name}",
                        "PKCS#12 Password",
                        null
                    )
                    if (pwd != null) {
                        val parsedWithPwd = runCatching {
                            CertificateParser.parsePKCS12WithPassword(bytes, file.name, pwd.toCharArray())
                        }
                        parsedWithPwd.onSuccess { withPwd ->
                            certPanel.showCertificates(withPwd)
                        }.onFailure {
                            certPanel.showError(
                                "Failed to open file as PKCS#12.\n" +
                                        "The password may be incorrect, or the file may be corrupted or not a PKCS#12 container.\n\n" +
                                        "Close this tab and reopen the file to enter the password again."
                            )
                        }
                    } else {
                        certPanel.showCertificates(emptyList())
                    }
                } else {
                    certPanel.showCertificates(certs)
                }
            }.onFailure {
                certPanel.showError(
                    "Failed to open file as PKCS#12.\n" +
                            "The file may be corrupted or not a valid PKCS#12 / PFX container."
                )
            }
            return CertificateDetailsFileEditor(file, certPanel)
        }

        if (ext == "der") {
            val result = CertificateParser.parse(ioFile)
            result.onSuccess { certs ->
                certPanel.showCertificates(certs)
            }.onFailure {
                certPanel.showCertificates(emptyList())
            }
            return CertificateDetailsFileEditor(file, certPanel)
        }

        // ── 文本类（PEM/CRT/CER/CSR）：文本 + 预览 ────────────────
        val textEditorProvider = TextEditorProvider.getInstance()
        val textEditor = textEditorProvider.createEditor(project, file) as TextEditor

        val result = CertificateParser.parse(ioFile)
        result.onSuccess { certs ->
            certPanel.showCertificates(certs)
        }.onFailure {
            certPanel.showCertificates(emptyList())
        }

        val previewEditor = CertificateDetailsFileEditor(file, certPanel)

        return TextEditorWithPreview(
            textEditor,
            previewEditor,
            TextEditorWithPreview.Layout.SHOW_EDITOR_AND_PREVIEW.toString()
        )
    }

    override fun getEditorTypeId(): String = "ssl-certificate-preview"

    override fun getPolicy(): FileEditorPolicy = FileEditorPolicy.HIDE_DEFAULT_EDITOR
}

private class CertificateDetailsFileEditor(
    private val file: VirtualFile,
    private val panel: CertificatePanel
) : UserDataHolderBase(), FileEditor {

    override fun getComponent(): JComponent = panel

    override fun getPreferredFocusedComponent(): JComponent? = null

    override fun getName(): String = "Certificate"

    override fun setState(state: FileEditorState) {}

    override fun isModified(): Boolean = false

    override fun isValid(): Boolean = true

    override fun addPropertyChangeListener(listener: PropertyChangeListener) {}

    override fun removePropertyChangeListener(listener: PropertyChangeListener) {}

    override fun getCurrentLocation(): FileEditorLocation? = null

    override fun getFile(): VirtualFile = file

    override fun deselectNotify() {}

    override fun selectNotify() {}

    override fun dispose() {}
}


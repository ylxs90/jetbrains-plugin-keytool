package rs.xio.plugins.sslviewer.editor

import com.intellij.openapi.fileEditor.*
import com.intellij.openapi.fileEditor.impl.text.TextEditorProvider
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.UserDataHolderBase
import com.intellij.openapi.vfs.VirtualFile
import rs.xio.plugins.sslviewer.parser.CertificateParser
import rs.xio.plugins.sslviewer.ui.CertificatePanel
import java.awt.Component
import java.beans.PropertyChangeListener
import javax.swing.JComponent

private val SUPPORTED_EXTENSIONS = setOf(
    "pem", "crt", "cer", "der", "pfx", "p12"
)

class CertificatePreviewEditorProvider : FileEditorProvider {

    override fun accept(project: Project, file: VirtualFile): Boolean {
        val ext = file.extension?.lowercase() ?: return false
        return ext in SUPPORTED_EXTENSIONS
    }

    override fun createEditor(project: Project, file: VirtualFile): FileEditor {
        val textEditorProvider = TextEditorProvider.getInstance()
        val textEditor = textEditorProvider.createEditor(project, file) as TextEditor

        val certPanel = CertificatePanel()
        val ioFile = java.io.File(file.path)
        val result = CertificateParser.parse(ioFile)
        result.onSuccess { certs ->
            certPanel.showCertificates(certs)
        }.onFailure {
            certPanel.showCertificates(emptyList())
        }

        val previewEditor = CertificateDetailsFileEditor(certPanel)

        // 像 Markdown 一样提供“文本 + 预览”的编辑器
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

    override fun deselectNotify() {}

    override fun selectNotify() {}

    override fun dispose() {}
}


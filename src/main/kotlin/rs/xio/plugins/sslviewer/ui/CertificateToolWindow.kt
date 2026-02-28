package rs.xio.plugins.sslviewer.ui

import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTabbedPane
import com.intellij.ui.table.JBTable
import com.intellij.util.ui.UIUtil
import rs.xio.plugins.sslviewer.parser.CertificateInfo
import java.awt.BorderLayout
import javax.swing.*
import javax.swing.table.DefaultTableModel

/**
 * 只作为编辑器预览面板使用，不再绑定 ToolWindow。
 */
class CertificatePanel : JPanel(BorderLayout()) {

    private val tabs = JBTabbedPane()

    init {
        tabs.background = UIUtil.getPanelBackground()
        add(tabs, BorderLayout.CENTER)
        showPlaceholder()
    }

    fun showError(message: String) {
        tabs.removeAll()
        val area = JTextArea(message).apply {
            isEditable = false
            lineWrap = true
            wrapStyleWord = true
        }
        val panel = JPanel(BorderLayout()).apply {
            add(JBScrollPane(area), BorderLayout.CENTER)
        }
        tabs.addTab("Error", panel)
        revalidate()
        repaint()
    }

    fun showCertificates(certs: List<CertificateInfo>) {
        tabs.removeAll()
        if (certs.isEmpty()) {
            showPlaceholder()
        } else {
            certs.forEachIndexed { index, cert ->
                val tabTitle = "Cert ${index + 1} (${cert.format.substringBefore(" ")})"
                tabs.addTab(tabTitle, buildCertPanel(cert))
            }
        }
        revalidate()
        repaint()
    }

    private fun buildCertPanel(cert: CertificateInfo): JComponent {
        val outer = JPanel(BorderLayout())

        val data = arrayOf(
            arrayOf("Format",             cert.format),
            arrayOf("Subject",            cert.subject),
            arrayOf("Issuer",             cert.issuer),
            arrayOf("Serial Number",      cert.serialNumber),
            arrayOf("Valid From",         cert.notBefore),
            arrayOf("Valid Until",        cert.notAfter),
            arrayOf("Signature Alg",      cert.signatureAlgorithm),
            arrayOf("Public Key Alg",     cert.publicKeyAlgorithm),
            arrayOf("SHA-256 Fingerprint",cert.fingerprint),
            arrayOf("SANs",               cert.subjectAltNames.joinToString("\n"))
        )
        val model = DefaultTableModel(data, arrayOf("Field", "Value"))
        val table = JBTable(model).apply {
            isEnabled = false
            setShowGrid(true)
            columnModel.getColumn(0).preferredWidth = 160
            columnModel.getColumn(1).preferredWidth = 500
        }

        val rawArea = JTextArea(cert.rawDetails).apply {
            isEditable = false
            font = java.awt.Font("Monospaced", java.awt.Font.PLAIN, 11)
        }

        val inner = JBTabbedPane()
        inner.addTab("Overview", JBScrollPane(table))
        inner.addTab("Raw Details", JBScrollPane(rawArea))

        outer.add(inner, BorderLayout.CENTER)
        return outer
    }

    private fun showPlaceholder() {
        val label = JLabel(
            "Open a certificate / key / CSR file to see details",
            SwingConstants.CENTER
        )
        val panel = JPanel(BorderLayout()).apply {
            add(label, BorderLayout.CENTER)
        }
        tabs.addTab("Info", panel)
    }
}
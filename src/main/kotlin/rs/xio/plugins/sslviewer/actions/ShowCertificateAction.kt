package rs.xio.plugins.sslviewer.actions

import com.intellij.openapi.actionSystem.ActionUpdateThread
import rs.xio.plugins.sslviewer.parser.CertificateParser
import rs.xio.plugins.sslviewer.ui.CertificateToolWindowFactory
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.wm.ToolWindowManager


class ShowCertificateAction : AnAction() {

    // ← 加这个方法，告诉平台 update() 在后台线程执行
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE)
        // 临时改成：只要有文件就显示，排查问题用
        e.presentation.isEnabledAndVisible = file != null && !file.isDirectory
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val virtualFile = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return
        val file = java.io.File(virtualFile.path)

        val tw = ToolWindowManager.getInstance(project).getToolWindow("Certificate Viewer")
            ?: return

        // 先 show 触发 createToolWindowContent，再解析更新内容
        tw.show {
            val result = CertificateParser.parse(file)
            result.onSuccess { certs ->
                CertificateToolWindowFactory.updateContent(project, certs)
            }.onFailure { ex ->
                Messages.showErrorDialog(project, "Failed to parse:\n${ex.message}", "SSL Viewer")
            }
        }
    }
}
package ai.pi.jetbrains.toolwindow

import ai.pi.jetbrains.session.PiSessionService
import ai.pi.jetbrains.settings.PiSettings
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindow
import com.intellij.openapi.wm.ToolWindowFactory
import com.intellij.ui.content.ContentFactory

internal class PiToolWindowFactory : ToolWindowFactory, DumbAware {

    override fun createToolWindowContent(project: Project, toolWindow: ToolWindow) {
        val panel = PiToolWindowPanel(project, toolWindow.disposable)
        val content = ContentFactory.getInstance().createContent(panel, null, false)
        content.isCloseable = false
        content.preferredFocusableComponent = panel.preferredFocusComponent()
        toolWindow.contentManager.addContent(content)

        val actionManager = ActionManager.getInstance()
        toolWindow.setTitleActions(
            listOfNotNull(
                actionManager.getAction("Pi.RestartSession"),
                actionManager.getAction("Pi.StopSession"),
                actionManager.getAction("Pi.OpenSettings"),
            ),
        )

        if (PiSettings.getInstance().autoStartSession) {
            PiSessionService.getInstance(project).startIfNeeded()
        }
    }
}

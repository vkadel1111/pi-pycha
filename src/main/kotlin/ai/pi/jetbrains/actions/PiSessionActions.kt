package ai.pi.jetbrains.actions

import ai.pi.jetbrains.PiBundle
import ai.pi.jetbrains.PiNotifier
import ai.pi.jetbrains.session.PiSessionService
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.DumbAware
import ai.pi.jetbrains.settings.PiSettingsConfigurable

internal abstract class PiProjectActionBase : AnAction(), DumbAware {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabled = event.project != null
    }
}

/** Opens the tool window and starts a session if none is running. */
internal class OpenPiAction : PiProjectActionBase() {

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        PiSessionService.getInstance(project).activateToolWindow {
            PiSessionService.getInstance(project).startIfNeeded()
        }
    }
}

internal class RestartPiSessionAction : PiProjectActionBase() {

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        PiSessionService.getInstance(project).restart()
    }
}

internal class StopPiSessionAction : PiProjectActionBase() {

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabled =
            event.project?.let { PiSessionService.getInstance(it).isRunning } == true
    }

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        PiSessionService.getInstance(project).stop()
        PiNotifier.info(project, PiBundle.message("session.stopped"))
    }
}

internal class OpenPiSettingsAction : AnAction(), DumbAware {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun actionPerformed(event: AnActionEvent) {
        ShowSettingsUtil.getInstance().showSettingsDialog(event.project, PiSettingsConfigurable::class.java)
    }
}

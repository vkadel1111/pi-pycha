package ai.pi.jetbrains.actions

import ai.pi.jetbrains.PiBundle
import ai.pi.jetbrains.ide.PiIdeContextService
import ai.pi.jetbrains.session.PiSessionService
import ai.pi.jetbrains.settings.PiSettings
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages

/**
 * Base class for the actions that talk about the code the user is looking at. They are disabled
 * unless there is an editor to describe.
 */
internal abstract class PiEditorActionBase : AnAction(), DumbAware {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.EDT

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabledAndVisible =
            event.project != null && event.getData(CommonDataKeys.EDITOR) != null
    }

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val reference = PiIdeContextService.getInstance(project).currentReference() ?: return
        perform(project, reference)
    }

    protected abstract fun perform(project: Project, reference: String)
}

/** Types `@file#L10-20` (or the selected code) into the prompt without submitting it. */
internal class SendSelectionToPiAction : PiEditorActionBase() {

    override fun perform(project: Project, reference: String) {
        val settings = PiSettings.getInstance()
        val payload = if (settings.sendSelectionSnippet) {
            val selection = PiIdeContextService.getInstance(project).snapshot().selection
            selection?.text?.takeIf { it.isNotBlank() } ?: reference
        } else {
            reference
        }
        PiSessionService.getInstance(project).send(payload, execute = false)
    }
}

/** Asks for a question and submits it together with the reference. */
internal class AskPiAction : PiEditorActionBase() {

    override fun perform(project: Project, reference: String) {
        val question = Messages.showInputDialog(
            project,
            PiBundle.message("ask.dialog.message", reference),
            PiBundle.message("ask.dialog.title"),
            null,
        )?.trim()
        if (question.isNullOrEmpty()) return
        PiSessionService.getInstance(project).send("$question $reference", execute = true)
    }
}

internal class ExplainWithPiAction : PiEditorActionBase() {

    override fun perform(project: Project, reference: String) {
        val prompt = PiSettings.getInstance().explainPrompt.replace(REFERENCE_PLACEHOLDER, reference)
        PiSessionService.getInstance(project).send(prompt, execute = true)
    }
}

internal class FixWithPiAction : PiEditorActionBase() {

    override fun perform(project: Project, reference: String) {
        val prompt = PiSettings.getInstance().fixPrompt.replace(REFERENCE_PLACEHOLDER, reference)
        PiSessionService.getInstance(project).send(prompt, execute = true)
    }
}

/** Adds the files selected in the project view (or an editor tab) to the prompt. */
internal class AddFilesToPiContextAction : AnAction(), DumbAware {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(event: AnActionEvent) {
        val files = event.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY)
        event.presentation.isEnabledAndVisible = event.project != null && !files.isNullOrEmpty()
    }

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val files = event.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY) ?: return
        val context = PiIdeContextService.getInstance(project)
        val references = files.filterNot { it.isDirectory }.joinToString(" ") { context.referenceFor(it) }
        if (references.isEmpty()) return
        PiSessionService.getInstance(project).send(references, execute = false)
    }
}

internal const val REFERENCE_PLACEHOLDER: String = "{reference}"

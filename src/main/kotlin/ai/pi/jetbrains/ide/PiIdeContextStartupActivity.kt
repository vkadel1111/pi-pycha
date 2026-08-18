package ai.pi.jetbrains.ide

import com.intellij.openapi.editor.event.SelectionEvent
import com.intellij.openapi.editor.event.SelectionListener
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.fileEditor.FileEditorManagerEvent
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity

/**
 * Republishes the IDE context whenever the user switches editors or changes the selection, so a
 * running Pi session always sees the current state without the IDE having to push anything.
 */
internal class PiIdeContextStartupActivity : ProjectActivity {

    override suspend fun execute(project: Project) {
        val service = PiIdeContextService.getInstance(project)

        val connection = project.messageBus.connect(PiIdeContextDisposable.getInstance(project))
        connection.subscribe(
            FileEditorManagerListener.FILE_EDITOR_MANAGER,
            object : FileEditorManagerListener {
                override fun selectionChanged(event: FileEditorManagerEvent) = service.publish()
            },
        )

        EditorFactory.getInstance().eventMulticaster.addSelectionListener(
            object : SelectionListener {
                override fun selectionChanged(event: SelectionEvent) {
                    if (event.editor.project == project) service.publish()
                }
            },
            PiIdeContextDisposable.getInstance(project),
        )

        service.publish()
    }
}

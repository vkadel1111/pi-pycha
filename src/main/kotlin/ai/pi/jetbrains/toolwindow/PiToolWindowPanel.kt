package ai.pi.jetbrains.toolwindow

import ai.pi.jetbrains.PiBundle
import ai.pi.jetbrains.session.PiRunner
import ai.pi.jetbrains.session.PiSessionService
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBPanel
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.components.BorderLayoutPanel
import java.awt.FlowLayout
import javax.swing.JButton
import javax.swing.JComponent

/**
 * Hosts the session UI and swaps it whenever the session is started, restarted or stopped.
 */
internal class PiToolWindowPanel(
    private val project: Project,
    parentDisposable: Disposable,
) : BorderLayoutPanel() {

    init {
        project.messageBus.connect(parentDisposable).subscribe(
            PiSessionService.SESSION_CHANGED,
            PiSessionService.PiSessionListener { runner -> showRunner(runner) },
        )
        showRunner(PiSessionService.getInstance(project).currentRunner)
    }

    fun preferredFocusComponent(): JComponent? =
        PiSessionService.getInstance(project).currentRunner?.preferredFocusComponent

    private var shownComponent: JComponent? = null

    private fun showRunner(runner: PiRunner?) {
        ApplicationManager.getApplication().invokeLater {
            val next = runner?.component
            // A terminated session keeps its component so the user can still read the last output.
            if (next != null && next === shownComponent) return@invokeLater
            removeAll()
            addToCenter(next ?: placeholder())
            shownComponent = next
            revalidate()
            repaint()
            runner?.preferredFocusComponent?.requestFocusInWindow()
        }
    }

    private fun placeholder(): JComponent {
        val startButton = JButton(PiBundle.message("action.Pi.OpenToolWindow.text")).apply {
            addActionListener { PiSessionService.getInstance(project).startIfNeeded() }
        }
        return JBPanel<JBPanel<*>>(FlowLayout(FlowLayout.CENTER)).apply {
            border = JBUI.Borders.empty(16)
            add(JBLabel(PiBundle.message("session.none.running")))
            add(startButton)
        }
    }
}

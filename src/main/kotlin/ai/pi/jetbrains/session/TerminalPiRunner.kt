package ai.pi.jetbrains.session

import com.intellij.openapi.project.Project
import com.intellij.terminal.ui.TerminalWidget
import com.intellij.ui.components.panels.Wrapper
import org.jetbrains.plugins.terminal.LocalTerminalDirectRunner
import org.jetbrains.plugins.terminal.ShellStartupOptions
import javax.swing.JComponent

/**
 * Runs Pi in the IDE's terminal emulator, which is what an interactive TUI agent needs: a real
 * PTY, ANSI rendering and a working keyboard.
 *
 * This class links against the bundled terminal plugin and is only loaded when that plugin is
 * present — see [PiRunnerFactory].
 */
internal class TerminalPiRunner(
    private val project: Project,
    private val spec: PiCommandLineSpec,
) : PiRunner {

    private val panel = Wrapper()
    private var widget: TerminalWidget? = null

    @Volatile
    private var terminated = false

    override var onTerminated: (() -> Unit)? = null

    override val component: JComponent get() = panel

    override val preferredFocusComponent: JComponent?
        get() = widget?.preferredFocusableComponent as? JComponent

    override val isAlive: Boolean get() = widget != null && !terminated

    override fun start() {
        val options = ShellStartupOptions.Builder()
            .shellCommand(spec.command)
            .workingDirectory(spec.workingDirectory)
            .envVariables(spec.environment)
            .build()

        val created = LocalTerminalDirectRunner(project).startShellTerminalWidget(this, options, true)
        created.addTerminationCallback({
            terminated = true
            onTerminated?.invoke()
        }, this)
        widget = created

        panel.setContent(created.component)
        panel.revalidate()
        panel.repaint()
    }

    override fun sendText(text: String, execute: Boolean) {
        val target = widget ?: return
        // Writing straight to the TTY types the text into Pi's prompt. Only appending the carriage
        // return submits it, which is what lets "send selection" leave the prompt editable.
        val payload = if (execute) text + "\r" else text
        target.ttyConnectorAccessor.executeWithTtyConnector { connector -> connector.write(payload) }
    }

    override fun dispose() {
        widget = null
    }
}

package ai.pi.jetbrains.session

import ai.pi.jetbrains.PiBundle
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.configurations.PtyCommandLine
import com.intellij.execution.filters.TextConsoleBuilderFactory
import com.intellij.execution.process.KillableColoredProcessHandler
import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.process.ProcessListener
import com.intellij.execution.ui.ConsoleView
import com.intellij.execution.ui.ConsoleViewContentType
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.ui.components.JBTextField
import com.intellij.ui.components.panels.Wrapper
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.nio.charset.StandardCharsets
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Fallback session used when the terminal plugin is unavailable: the CLI still runs under a PTY,
 * but its output is rendered in a console view and input is typed into a single-line field.
 * Full-screen TUI output degrades here, which is why the terminal runner is the default.
 */
internal class ConsolePiRunner(
    private val project: Project,
    private val spec: PiCommandLineSpec,
) : PiRunner {

    private val panel = Wrapper()
    private val input = JBTextField()
    private var console: ConsoleView? = null
    private var processHandler: ProcessHandler? = null

    override var onTerminated: (() -> Unit)? = null

    override val component: JComponent get() = panel

    override val preferredFocusComponent: JComponent get() = input

    override val isAlive: Boolean get() = processHandler?.isProcessTerminated == false

    override fun start() {
        // The PtyCommandLine-specific options come first: the inherited `with*` calls return
        // GeneralCommandLine and would hide them.
        val commandLine = PtyCommandLine(spec.command)
            .withConsoleMode(false)
        commandLine
            .withWorkDirectory(spec.workingDirectory)
            .withEnvironment(spec.environment)
            .withParentEnvironmentType(GeneralCommandLine.ParentEnvironmentType.CONSOLE)
            .withCharset(StandardCharsets.UTF_8)

        val handler = KillableColoredProcessHandler(commandLine)
        handler.setShouldDestroyProcessRecursively(true)
        handler.addProcessListener(
            object : ProcessListener {
                override fun processTerminated(event: ProcessEvent) {
                    onTerminated?.invoke()
                }
            },
        )

        val view = TextConsoleBuilderFactory.getInstance().createBuilder(project).console
        Disposer.register(this, view)
        view.attachToProcess(handler)
        handler.startNotify()

        console = view
        processHandler = handler

        input.emptyText.text = PiBundle.message("console.input.hint")
        input.border = JBUI.Borders.empty(4)
        input.addActionListener {
            val text = input.text
            input.text = ""
            write(text + "\n")
        }

        panel.setContent(
            JPanel(BorderLayout()).apply {
                add(view.component, BorderLayout.CENTER)
                add(input, BorderLayout.SOUTH)
            },
        )
        panel.revalidate()
        panel.repaint()
    }

    override fun sendText(text: String, execute: Boolean) {
        if (execute) {
            console?.print("> $text\n", ConsoleViewContentType.USER_INPUT)
            write(text + "\n")
        } else {
            input.text = if (input.text.isBlank()) text else "${input.text.trimEnd()} $text"
            input.requestFocusInWindow()
        }
    }

    private fun write(text: String) {
        val stream = processHandler?.processInput ?: return
        stream.write(text.toByteArray(StandardCharsets.UTF_8))
        stream.flush()
    }

    override fun dispose() {
        processHandler?.destroyProcess()
        processHandler = null
        console = null
    }
}

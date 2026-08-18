package ai.pi.jetbrains.session

import ai.pi.jetbrains.PiBundle
import ai.pi.jetbrains.PiNotifier
import ai.pi.jetbrains.ide.PiIdeContextService
import ai.pi.jetbrains.settings.PiSettings
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationInfo
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.util.messages.Topic

/** Owns the Pi CLI session for a project: one session at a time, restartable. */
@Service(Service.Level.PROJECT)
class PiSessionService(private val project: Project) : Disposable {

    @Volatile
    private var runner: PiRunner? = null

    val currentRunner: PiRunner? get() = runner

    val isRunning: Boolean get() = runner?.isAlive == true

    /**
     * Returns the running session, starting one if needed. `null` means the CLI could not be
     * launched; the user has already been told why.
     */
    fun startIfNeeded(): PiRunner? {
        runner?.let { if (it.isAlive) return it }
        // A dead session still holds its UI and process handle, so it is disposed before a new one
        // takes its place.
        stop()
        return start()
    }

    fun restart(): PiRunner? {
        stop()
        return start()
    }

    fun stop() {
        val current = runner ?: return
        runner = null
        Disposer.dispose(current)
        PiIdeContextService.getInstance(project).clear()
        publishSessionChanged()
    }

    /**
     * Sends [text] to Pi, starting a session and revealing the tool window first. With [execute]
     * the text is submitted, otherwise it is left in the prompt for the user to extend.
     */
    fun send(text: String, execute: Boolean) {
        if (text.isBlank()) return
        PiIdeContextService.getInstance(project).publish()
        activateToolWindow {
            val session = startIfNeeded() ?: return@activateToolWindow
            session.sendText(text, execute)
        }
    }

    fun activateToolWindow(onActivated: () -> Unit = {}) {
        val toolWindow = ToolWindowManager.getInstance(project).getToolWindow(TOOL_WINDOW_ID)
        if (toolWindow == null) {
            onActivated()
            return
        }
        toolWindow.activate({ onActivated() }, true, true)
    }

    private fun start(): PiRunner? {
        val settings = PiSettings.getInstance()
        if (!PiCommandLineBuilder.isExecutableResolvable(settings.executablePath)) {
            PiNotifier.error(
                project,
                PiBundle.message("session.not.found.title"),
                PiBundle.message("session.not.found.message", settings.executablePath),
            )
            return null
        }

        val contextService = PiIdeContextService.getInstance(project)
        contextService.publish()

        val spec = PiCommandLineBuilder.build(
            executable = settings.executablePath,
            arguments = settings.arguments,
            workingDirectory = settings.workingDirectory,
            projectRoot = project.basePath,
            environment = settings.environment,
            ideEnvironment = ideEnvironment(),
        )

        return try {
            val created = PiRunnerFactory.create(project, spec)
            Disposer.register(this, created)
            // The process can exit on its own (`/exit`, a crash); the toolbar has to notice.
            created.onTerminated = { if (runner === created) publishSessionChanged() }
            // Published before the process starts, so an immediate exit still finds it installed.
            runner = created
            created.start()
            publishSessionChanged()
            created
        } catch (e: Throwable) {
            stop()
            LOG.warn("Cannot start the Pi session", e)
            PiNotifier.error(
                project,
                PiBundle.message("session.start.failed.title"),
                PiBundle.message("session.start.failed.message", spec.executable, e.message ?: e.javaClass.simpleName),
            )
            null
        }
    }

    private fun ideEnvironment(): Map<String, String> {
        val settings = PiSettings.getInstance()
        val info = ApplicationInfo.getInstance()
        val env = mutableMapOf(
            "PI_IDE" to "jetbrains",
            "PI_IDE_NAME" to info.fullApplicationName,
            "PI_IDE_VERSION" to info.fullVersion,
        )
        project.basePath?.let { env["PI_IDE_PROJECT_ROOT"] = it }
        if (settings.shareIdeContext) {
            env["PI_IDE_CONTEXT_FILE"] = PiIdeContextService.getInstance(project).contextFile.toString()
        }
        return env
    }

    private fun publishSessionChanged() {
        if (project.isDisposed) return
        ApplicationManager.getApplication().invokeLater(
            { project.messageBus.syncPublisher(SESSION_CHANGED).sessionChanged(runner) },
            project.disposed,
        )
    }

    override fun dispose() {
        runner = null
    }

    fun interface PiSessionListener {
        fun sessionChanged(runner: PiRunner?)
    }

    companion object {
        private val LOG = logger<PiSessionService>()

        const val TOOL_WINDOW_ID: String = "Pi"

        @JvmField
        val SESSION_CHANGED: Topic<PiSessionListener> =
            Topic.create("Pi session changed", PiSessionListener::class.java)

        fun getInstance(project: Project): PiSessionService = project.service()
    }
}

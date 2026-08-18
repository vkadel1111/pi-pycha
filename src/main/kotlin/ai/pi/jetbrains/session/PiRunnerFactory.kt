package ai.pi.jetbrains.session

import ai.pi.jetbrains.settings.PiSettings
import com.intellij.ide.plugins.PluginManagerCore
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.extensions.PluginId
import com.intellij.openapi.project.Project

internal object PiRunnerFactory {

    private val LOG = logger<PiRunnerFactory>()
    private val TERMINAL_PLUGIN = PluginId.getId("org.jetbrains.plugins.terminal")

    fun create(project: Project, spec: PiCommandLineSpec): PiRunner {
        if (PiSettings.getInstance().useTerminalEmulator && isTerminalAvailable()) {
            try {
                return TerminalPiRunner(project, spec)
            } catch (e: Throwable) {
                // Never leave the user without a session because of a terminal API mismatch.
                LOG.warn("Falling back to the console runner, the terminal one is unavailable", e)
            }
        }
        return ConsolePiRunner(project, spec)
    }

    private fun isTerminalAvailable(): Boolean =
        PluginManagerCore.getPlugin(TERMINAL_PLUGIN)?.isEnabled == true
}

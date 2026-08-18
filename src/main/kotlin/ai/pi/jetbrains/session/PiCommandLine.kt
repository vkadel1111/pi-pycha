package ai.pi.jetbrains.session

import com.intellij.execution.configurations.PathEnvironmentVariableUtil
import com.intellij.openapi.util.io.FileUtil
import com.intellij.util.execution.ParametersListUtil
import java.io.File

/** Everything needed to launch the Pi CLI, resolved from settings and the current project. */
data class PiCommandLineSpec(
    val command: List<String>,
    val workingDirectory: String,
    val environment: Map<String, String>,
) {
    val executable: String get() = command.first()
}

object PiCommandLineBuilder {

    /**
     * @param executable name on PATH or a path to the binary, `~` allowed
     * @param arguments extra arguments, parsed like a shell command line
     * @param workingDirectory configured working directory; blank falls back to [projectRoot]
     * @param environment variables set by the user
     * @param ideEnvironment variables contributed by the plugin; wins on conflict with nothing,
     *        user values are applied last so they can override the defaults
     */
    fun build(
        executable: String,
        arguments: String,
        workingDirectory: String,
        projectRoot: String?,
        environment: Map<String, String>,
        ideEnvironment: Map<String, String>,
    ): PiCommandLineSpec {
        val exe = FileUtil.expandUserHome(executable.trim()).ifEmpty { "pi" }
        val workDir = workingDirectory.trim()
            .let { if (it.isEmpty()) null else FileUtil.expandUserHome(it) }
            ?: projectRoot
            ?: System.getProperty("user.home")
        return PiCommandLineSpec(
            command = listOf(exe) + ParametersListUtil.parse(arguments.trim()),
            workingDirectory = workDir,
            environment = ideEnvironment + environment,
        )
    }

    /**
     * Whether the executable can actually be launched. Bare names are looked up on PATH, anything
     * that looks like a path is checked on disk.
     */
    fun isExecutableResolvable(executable: String): Boolean {
        val exe = FileUtil.expandUserHome(executable.trim())
        if (exe.isEmpty()) return false
        val looksLikePath = exe.contains('/') || exe.contains('\\') || File(exe).isAbsolute
        return if (looksLikePath) File(exe).canExecute() else PathEnvironmentVariableUtil.findInPath(exe) != null
    }
}

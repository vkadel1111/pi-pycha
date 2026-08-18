package ai.pi.jetbrains.settings

import com.intellij.openapi.components.BaseState
import com.intellij.openapi.components.SimplePersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.util.xmlb.annotations.XMap

class PiSettingsState : BaseState() {
    /** Name on PATH, or an absolute path. `~` is expanded when the session is launched. */
    var executablePath: String? by string("pi")

    /** Extra CLI arguments, parsed like a shell command line. */
    var arguments: String? by string("")

    /** Empty means "use the project root". */
    var workingDirectory: String? by string("")

    @get:XMap
    val environment: MutableMap<String, String> by map()

    var autoStartSession: Boolean by property(true)
    var useTerminalEmulator: Boolean by property(true)
    var shareIdeContext: Boolean by property(true)

    /** When true the selected code is sent verbatim instead of an `@file#L1-2` reference. */
    var sendSelectionSnippet: Boolean by property(false)

    var explainPrompt: String? by string(DEFAULT_EXPLAIN_PROMPT)
    var fixPrompt: String? by string(DEFAULT_FIX_PROMPT)

    /**
     * Replaces the environment in one go. Callers outside the state cannot bump the modification
     * count themselves — it is protected on [BaseState] — so the mutation lives here.
     */
    fun replaceEnvironment(values: Map<String, String>) {
        if (environment == values) return
        environment.clear()
        environment.putAll(values)
        incrementModificationCount()
    }

    companion object {
        const val DEFAULT_EXPLAIN_PROMPT: String = "Explain {reference}"
        const val DEFAULT_FIX_PROMPT: String = "Review {reference} and fix any problems you find"
    }
}

@State(name = "PiSettings", storages = [Storage("pi.xml")])
class PiSettings : SimplePersistentStateComponent<PiSettingsState>(PiSettingsState()) {

    val executablePath: String get() = state.executablePath?.trim().orEmpty().ifEmpty { "pi" }
    val arguments: String get() = state.arguments.orEmpty()
    val workingDirectory: String get() = state.workingDirectory.orEmpty().trim()
    val environment: Map<String, String> get() = state.environment.toMap()
    val autoStartSession: Boolean get() = state.autoStartSession
    val useTerminalEmulator: Boolean get() = state.useTerminalEmulator
    val shareIdeContext: Boolean get() = state.shareIdeContext
    val sendSelectionSnippet: Boolean get() = state.sendSelectionSnippet

    val explainPrompt: String
        get() = state.explainPrompt?.takeIf { it.isNotBlank() } ?: PiSettingsState.DEFAULT_EXPLAIN_PROMPT

    val fixPrompt: String
        get() = state.fixPrompt?.takeIf { it.isNotBlank() } ?: PiSettingsState.DEFAULT_FIX_PROMPT

    companion object {
        fun getInstance(): PiSettings = service()
    }
}

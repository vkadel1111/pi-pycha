package ai.pi.jetbrains.settings

import ai.pi.jetbrains.PiBundle
import com.intellij.execution.configuration.EnvironmentVariablesTextFieldWithBrowseButton
import com.intellij.openapi.fileChooser.FileChooser
import com.intellij.openapi.fileChooser.FileChooserDescriptor
import com.intellij.openapi.options.BoundSearchableConfigurable
import com.intellij.openapi.ui.TextFieldWithBrowseButton
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.RowLayout
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.bindText
import com.intellij.ui.dsl.builder.panel

class PiSettingsConfigurable : BoundSearchableConfigurable(
    PiBundle.message("settings.display.name"),
    "ai.pi.jetbrains.settings",
    "ai.pi.jetbrains.settings",
) {

    private val settings get() = PiSettings.getInstance().state

    override fun createPanel() = panel {
        group(PiBundle.message("settings.group.cli")) {
            row(PiBundle.message("settings.executable.path")) {
                cell(fileField(chooseFiles = true))
                    .align(AlignX.FILL)
                    .bindText({ settings.executablePath.orEmpty() }, { settings.executablePath = it.trim() })
                    .comment(PiBundle.message("settings.executable.path.comment"))
            }.layout(RowLayout.LABEL_ALIGNED)

            row(PiBundle.message("settings.arguments")) {
                textField()
                    .align(AlignX.FILL)
                    .bindText({ settings.arguments.orEmpty() }, { settings.arguments = it })
                    .comment(PiBundle.message("settings.arguments.comment"))
            }.layout(RowLayout.LABEL_ALIGNED)

            row(PiBundle.message("settings.working.directory")) {
                cell(fileField(chooseFiles = false))
                    .align(AlignX.FILL)
                    .bindText({ settings.workingDirectory.orEmpty() }, { settings.workingDirectory = it.trim() })
                    .comment(PiBundle.message("settings.working.directory.comment"))
            }.layout(RowLayout.LABEL_ALIGNED)

            row(PiBundle.message("settings.environment")) {
                val field = EnvironmentVariablesTextFieldWithBrowseButton()
                cell(field)
                    .align(AlignX.FILL)
                    .onReset { field.envs = settings.environment }
                    .onIsModified { field.envs != settings.environment }
                    .onApply {
                        settings.environment.clear()
                        settings.environment.putAll(field.envs)
                        settings.incrementModificationCount()
                    }
            }.layout(RowLayout.LABEL_ALIGNED)
        }

        group(PiBundle.message("settings.group.session")) {
            row {
                checkBox(PiBundle.message("settings.auto.start"))
                    .bindSelected(settings::autoStartSession)
            }
            row {
                checkBox(PiBundle.message("settings.use.terminal"))
                    .bindSelected(settings::useTerminalEmulator)
                    .comment(PiBundle.message("settings.use.terminal.comment"))
            }
        }

        group(PiBundle.message("settings.group.context")) {
            row {
                checkBox(PiBundle.message("settings.share.context"))
                    .bindSelected(settings::shareIdeContext)
                    .comment(PiBundle.message("settings.share.context.comment"))
            }
            row {
                checkBox(PiBundle.message("settings.send.snippet"))
                    .bindSelected(settings::sendSelectionSnippet)
                    .comment(PiBundle.message("settings.send.snippet.comment"))
            }
            row(PiBundle.message("settings.explain.template")) {
                textField()
                    .align(AlignX.FILL)
                    .bindText(
                        { settings.explainPrompt ?: PiSettingsState.DEFAULT_EXPLAIN_PROMPT },
                        { settings.explainPrompt = it },
                    )
            }.layout(RowLayout.LABEL_ALIGNED)
            row(PiBundle.message("settings.fix.template")) {
                textField()
                    .align(AlignX.FILL)
                    .bindText(
                        { settings.fixPrompt ?: PiSettingsState.DEFAULT_FIX_PROMPT },
                        { settings.fixPrompt = it },
                    )
                    .comment(PiBundle.message("settings.template.comment", "{reference}"))
            }.layout(RowLayout.LABEL_ALIGNED)
        }
    }

    /**
     * A browse field wired by hand: the Kotlin UI DSL browse helpers keep getting deprecated and
     * replaced between platform versions, while [FileChooser.chooseFile] is stable.
     */
    private fun fileField(chooseFiles: Boolean): TextFieldWithBrowseButton {
        val field = TextFieldWithBrowseButton()
        val descriptor = FileChooserDescriptor(chooseFiles, !chooseFiles, false, false, false, false)
        val title =
            if (chooseFiles) PiBundle.message("settings.browse.executable.title")
            else PiBundle.message("settings.browse.working.directory.title")
        field.addActionListener {
            FileChooser.chooseFile(descriptor.withTitle(title), null, null)?.let {
                field.text = it.presentableUrl
            }
        }
        return field
    }
}

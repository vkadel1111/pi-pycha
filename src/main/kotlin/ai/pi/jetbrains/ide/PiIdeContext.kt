package ai.pi.jetbrains.ide

/**
 * A snapshot of what the user is looking at in the IDE. Kept free of platform types so it can be
 * built, formatted and tested without an IDE instance.
 */
data class PiIdeContext(
    val projectName: String,
    val projectRoot: String?,
    val activeFile: PiFileRef?,
    val selection: PiSelection?,
    val openFiles: List<String>,
) {

    /**
     * The `@path#L10-20` mention that gets typed into the prompt. `null` when no file is open.
     */
    fun reference(): String? = activeFile?.let { file -> reference(file.relativePath, selection) }

    fun toJson(): String = PiJson.obj(
        "project" to PiJson.obj(
            "name" to PiJson.str(projectName),
            "root" to PiJson.strOrNull(projectRoot),
        ),
        "activeFile" to (
            activeFile?.let {
                PiJson.obj(
                    "path" to PiJson.str(it.relativePath),
                    "absolutePath" to PiJson.str(it.absolutePath),
                    "language" to PiJson.strOrNull(it.language),
                )
            } ?: PiJson.NULL
            ),
        "selection" to (
            selection?.let {
                PiJson.obj(
                    "startLine" to PiJson.num(it.startLine),
                    "endLine" to PiJson.num(it.endLine),
                    "text" to PiJson.str(it.text),
                )
            } ?: PiJson.NULL
            ),
        "openFiles" to PiJson.arr(openFiles.map(PiJson::str)),
    )

    companion object {
        /** Builds the mention for an arbitrary file, with or without a line range. */
        fun reference(relativePath: String, selection: PiSelection?): String = when {
            selection == null -> "@$relativePath"
            selection.startLine == selection.endLine -> "@$relativePath#L${selection.startLine}"
            else -> "@$relativePath#L${selection.startLine}-${selection.endLine}"
        }
    }
}

data class PiFileRef(
    val relativePath: String,
    val absolutePath: String,
    val language: String?,
)

/** Line numbers are 1-based and inclusive, matching what the editor shows in the gutter. */
data class PiSelection(
    val startLine: Int,
    val endLine: Int,
    val text: String,
)

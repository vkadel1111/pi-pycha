package ai.pi.jetbrains.ide

import ai.pi.jetbrains.settings.PiSettings
import com.intellij.openapi.application.PathManager
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.guessProjectDir
import com.intellij.openapi.util.io.FileUtil
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.atomic.AtomicReference

/**
 * Keeps track of what the user is looking at and publishes it for the CLI to read.
 *
 * The snapshot is written to a JSON file under the IDE system directory (never inside the project,
 * so it cannot end up in a commit) and the path is handed to the CLI as `PI_IDE_CONTEXT_FILE`.
 */
@Service(Service.Level.PROJECT)
class PiIdeContextService(private val project: Project) {

    private val lastWritten = AtomicReference<String?>(null)

    /** Path of the JSON snapshot; stable for the lifetime of the project. */
    val contextFile: Path by lazy {
        val name = "${FileUtil.sanitizeFileName(project.name)}-${project.locationHash}.json"
        Path.of(PathManager.getSystemPath(), "pi-ide", name)
    }

    /** Builds a fresh snapshot. Safe to call from any thread. */
    fun snapshot(): PiIdeContext = ReadAction.compute<PiIdeContext, RuntimeException> {
        val editorManager = FileEditorManager.getInstance(project)
        val editor = editorManager.selectedTextEditor
        val activeFile = editorManager.selectedFiles.firstOrNull()
        PiIdeContext(
            projectName = project.name,
            projectRoot = project.basePath,
            activeFile = activeFile?.let { fileRef(it) },
            selection = editor?.let { selectionOf(it) },
            openFiles = editorManager.openFiles.map { relativePath(it) },
        )
    }

    /** The `@file#L1-2` mention for the current editor, or `null` when nothing is open. */
    fun currentReference(): String? = snapshot().reference()

    /** Builds the mention for an arbitrary file. */
    fun referenceFor(file: VirtualFile): String = PiIdeContext.reference(relativePath(file), null)

    /**
     * Rewrites the context file if anything changed. No-op when context sharing is turned off.
     */
    fun publish() {
        if (!PiSettings.getInstance().shareIdeContext) return
        val json = snapshot().toJson()
        if (lastWritten.getAndSet(json) == json) return
        try {
            Files.createDirectories(contextFile.parent)
            Files.writeString(contextFile, json)
        } catch (e: Exception) {
            LOG.warn("Cannot write the Pi IDE context file at $contextFile", e)
        }
    }

    /** Drops the published snapshot, e.g. when the session is stopped. */
    fun clear() {
        lastWritten.set(null)
        runCatching { Files.deleteIfExists(contextFile) }
    }

    private fun fileRef(file: VirtualFile) = PiFileRef(
        relativePath = relativePath(file),
        absolutePath = file.path,
        language = file.fileType.name.takeIf { it.isNotBlank() },
    )

    private fun relativePath(file: VirtualFile): String {
        val root = project.guessProjectDir() ?: return file.path
        return VfsUtilCore.getRelativePath(file, root) ?: file.path
    }

    private fun selectionOf(editor: Editor): PiSelection? {
        val model = editor.selectionModel
        if (!model.hasSelection()) return null
        val text = model.selectedText ?: return null
        val document = editor.document
        // A selection that ends at a line start (a full-line selection) should not claim the
        // following line, so the end offset is pulled back by one character.
        val endOffset = if (model.selectionEnd > model.selectionStart) model.selectionEnd - 1 else model.selectionEnd
        return PiSelection(
            startLine = document.getLineNumber(model.selectionStart) + 1,
            endLine = document.getLineNumber(endOffset) + 1,
            text = text,
        )
    }

    companion object {
        private val LOG = logger<PiIdeContextService>()

        fun getInstance(project: Project): PiIdeContextService = project.service()
    }
}

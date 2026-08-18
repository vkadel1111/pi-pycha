package ai.pi.jetbrains.ide

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project

/** Parent disposable for the project-scoped listeners installed by the context activity. */
@Service(Service.Level.PROJECT)
internal class PiIdeContextDisposable : Disposable {

    override fun dispose() = Unit

    companion object {
        fun getInstance(project: Project): PiIdeContextDisposable = project.service()
    }
}

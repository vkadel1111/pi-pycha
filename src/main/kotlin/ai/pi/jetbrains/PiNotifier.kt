package ai.pi.jetbrains

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.project.Project

object PiNotifier {

    fun error(project: Project?, title: String, content: String) =
        notify(project, title, content, NotificationType.ERROR)

    fun info(project: Project?, title: String, content: String = "") =
        notify(project, title, content, NotificationType.INFORMATION)

    private fun notify(project: Project?, title: String, content: String, type: NotificationType) {
        NotificationGroupManager.getInstance()
            .getNotificationGroup("Pi")
            .createNotification(title, content, type)
            .notify(project)
    }
}

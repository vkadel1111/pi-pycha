package ai.pi.jetbrains.session

import com.intellij.openapi.Disposable
import javax.swing.JComponent

/** A live Pi CLI session together with the UI that renders it. */
interface PiRunner : Disposable {

    /** The component shown in the Pi tool window. Valid once [start] has returned. */
    val component: JComponent

    val preferredFocusComponent: JComponent?

    val isAlive: Boolean

    /** Invoked when the CLI process exits, whatever the reason. */
    var onTerminated: (() -> Unit)?

    fun start()

    /**
     * Puts [text] in front of Pi. With [execute] set the text is submitted immediately, otherwise
     * it is only typed into the prompt so the user can keep writing.
     */
    fun sendText(text: String, execute: Boolean)
}

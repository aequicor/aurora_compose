package ru.aequicor.uikit.gallery.motion

import androidx.compose.ui.awt.ComposeDialog
import com.sun.jna.Callback
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent

/** AWT's floating level is below the Dock. Raise only the active storyboard NSWindow. */
internal object MacStoryboardLevel {
    private val objc = NativeLibrary.getInstance("objc")
    private val system = NativeLibrary.getInstance("System")
    private val mainQueue = system.getGlobalVariableAddress("_dispatch_main_q")
    private val enqueue = system.getFunction("dispatch_async_f")
    private val retain = objc.getFunction("objc_retain")
    private val release = objc.getFunction("objc_release")
    private val send = objc.getFunction("objc_msgSend")
    private val setLevel = objc.getFunction("sel_registerName").invokePointer(arrayOf("setLevel:"))
    private val windowLevel = NativeLibrary.getInstance("CoreGraphics").getFunction("CGWindowLevelForKey")

    private fun interface AppKitTask : Callback {
        fun invoke(window: Pointer)
    }

    // Keep both callbacks alive until AppKit runs them. The native peer may be disposed
    // on the AWT event thread while an earlier activation is still queued.
    private fun task(key: Int): AppKitTask {
        val level = windowLevel.invokeInt(arrayOf(key)).toLong()
        return AppKitTask { window ->
            try {
                send.invokeVoid(arrayOf(window, setLevel, level))
            } finally {
                release.invokeVoid(arrayOf(window))
            }
        }
    }

    private val raise = task(9) // kCGStatusWindowLevelKey, above Dock and menu bar
    private val lower = task(4) // kCGNormalWindowLevelKey

    private fun schedule(dialog: ComposeDialog, task: AppKitTask) {
        if (!dialog.isDisplayable) return
        val handle = dialog.windowHandle
        if (handle == 0L) return
        val window = retain.invokePointer(arrayOf(Pointer(handle)))
        enqueue.invokeVoid(arrayOf(mainQueue, window, task))
    }

    fun attach(dialog: ComposeDialog): WindowAdapter {
        val listener = object : WindowAdapter() {
            override fun windowOpened(e: WindowEvent) = schedule(dialog, raise)
            override fun windowActivated(e: WindowEvent) = schedule(dialog, raise)
            override fun windowDeactivated(e: WindowEvent) = schedule(dialog, lower)
        }
        dialog.addWindowListener(listener)
        schedule(dialog, raise)
        return listener
    }
}

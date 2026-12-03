package io.github.axiom_fn.facepass.app

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import io.github.axiom_fn.facepass.substance.FluidHint

/**
 * The Fluid Cloud preview: the face hint shown from the settings screen while its length is dragged. Each
 * step shows at once; when the drag rests, the padlock opens, as when a prompt is passed, and the preview
 * goes. Posted as the face hint is, under the same id, so it too stays compact. Without the right to
 * notify, [denied] is told instead.
 */
class FluidPreview(private val context: Context, private val denied: () -> Unit) {

    private val main = Handler(Looper.getMainLooper())

    /** Reached at first use: the preview is made with the activity, before the activity has its context. */
    private val notifications by lazy { context.getSystemService(NotificationManager::class.java) }
    private val end = Runnable { notifications.cancel(FluidHint.NOTIFICATION_ID) }

    /** The step on show while a drag lasts; null between drags. */
    private var dragged: Int? = null

    fun dragged(step: Int) {
        if (step == dragged) return
        dragged = step
        main.removeCallbacksAndMessages(null)
        // Pending while the drag lasts, so a drag that never rests still takes the preview away.
        main.postDelayed(end, DRAG_LIMIT_MS)
        show(step, FluidHint.State.LOOKING)
    }

    fun rested() {
        val step = dragged ?: return
        dragged = null
        main.removeCallbacks(end)
        main.postDelayed({ show(step, FluidHint.State.OPENED) }, OPEN_AFTER_MS)
        main.postDelayed(end, PREVIEW_MS)
    }

    fun close() {
        main.removeCallbacksAndMessages(null)
        end.run()
    }

    private fun show(step: Int, state: FluidHint.State) {
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            dragged = null
            main.removeCallbacksAndMessages(null)
            denied()
            return
        }
        notifications.notify(FluidHint.NOTIFICATION_ID, FluidHint.notification(context, state, step))
    }

    private companion object {
        /** After the drag rests: when the padlock opens, and when the preview goes. */
        const val OPEN_AFTER_MS = 800L
        const val PREVIEW_MS = 2_600L

        /** The longest a preview stays with no rest reported. */
        const val DRAG_LIMIT_MS = 10_000L
    }
}

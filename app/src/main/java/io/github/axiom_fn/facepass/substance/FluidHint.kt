package io.github.axiom_fn.facepass.substance

import android.app.Notification
import android.content.Context
import android.graphics.drawable.Icon
import android.service.notification.StatusBarNotification
import io.github.axiom_fn.facepass.R
import org.json.JSONObject

/**
 * The Fluid Cloud hint: the Live Update by which a face scan shows in ColorOS's Fluid Cloud, a padlock
 * at the left and a face at the right, as on the iPhone. The face is drawn in the green ColorOS gives face
 * unlock, and never changes. The padlock stays shut while the face is looked for, shakes when it is
 * refused, and opens when the prompt is passed.
 *
 * Drawn by the Fluid Cloud plugin from the layouts it reads in the extras. The compact one is "t_sym":
 * first and last icon, with an invisible title between them whose width is the span. The plugin takes it
 * only with a card, so a plain card is given, which is never shown: QuietHint keeps the notification from
 * peeking, UnlistedHint keeps it to the status bar, StillCloud keeps a tap or a long press from opening it.
 * Should the plugin refuse the layout, it draws the notification's own icon and short text instead.
 */
object FluidHint {

    /** Created by the module app; silent, default importance. */
    const val CHANNEL_ID = "face_hint_silent"
    const val NOTIFICATION_ID = 4096

    /**
     * Each state's padlock: the picture it rests on, and the animation played over it once. An opened
     * padlock is shown open at once, without animation: played, the opening ended on a shut padlock.
     */
    enum class State(val padlock: Int, val animation: Int?, val title: Int, val chip: Int) {
        LOOKING(R.drawable.ic_fluid_lock, null, R.string.fluid_title, R.string.fluid_chip),
        REFUSED(
            R.drawable.ic_fluid_lock,
            R.drawable.avd_fluid_lock_shake,
            R.string.fluid_failed_title,
            R.string.fluid_chip,
        ),
        OPENED(R.drawable.ic_fluid_lock_open, null, R.string.fluid_title, R.string.fluid_chip),
    }

    /** The extras the plugin reads its layouts from: the compact one, and the card. */
    private const val COMPACT = "oplus.livealert.capsule"
    private const val CARD = "oplus.livealert.card"

    /** Figure spaces have one fixed width; joiners at both ends keep them from being dropped as blank. */
    private const val STEP = " "
    private const val JOIN = "⁠"

    /** Whether [sbn] is the face hint, as posted by [owner], the module app. */
    fun isShownBy(sbn: StatusBarNotification?, owner: String): Boolean =
        sbn != null && sbn.id == NOTIFICATION_ID && sbn.packageName == owner

    /** [context] is the module app's own, or one made for it: the resources named are its own. */
    fun notification(context: Context, state: State, span: Int): Notification {
        val extras = android.os.Bundle().apply {
            putString(COMPACT, compact(context, state, span).toString())
            putString(CARD, card(context, state).toString())
        }
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(Icon.createWithResource(context.packageName, R.drawable.ic_stat_face))
            .setContentTitle(context.getString(state.title))
            .setShortCriticalText(context.getString(state.chip))
            .setOngoing(true)
            .setRequestPromotedOngoing(true)
            .setOnlyAlertOnce(true)
            .addExtras(extras)
            .build()
    }

    private fun compact(context: Context, state: State, span: Int): JSONObject {
        val layout = JSONObject()
            .put("type", "t_sym")
            .put("firstIcon", picture(context, state.padlock, state.animation))
            .put("lastIcon", picture(context, R.drawable.ic_fluid_face, null))
        if (span > 0) layout.put("firstTitle", JSONObject().put("text", JOIN + STEP.repeat(span) + JOIN))
        return JSONObject().put("capsuleData", layout)
    }

    /** The card: a title only, which the plugin requires; should it ever show, no padlock shows on it. */
    private fun card(context: Context, state: State): JSONObject = JSONObject().put(
        "primaryData",
        JSONObject()
            .put("type", "t_standard")
            .put("title", JSONObject().put("text", context.getString(state.title))),
    )

    /** A picture as the plugin names it: "drawable/<name>" of the posting package, its animation likewise. */
    private fun picture(context: Context, drawable: Int, animation: Int?): JSONObject {
        val icon = JSONObject().put("icon", "drawable/" + context.resources.getResourceEntryName(drawable))
        if (animation != null) {
            icon.put(
                "anim",
                JSONObject()
                    .put("animSrc", "animDrawable/" + context.resources.getResourceEntryName(animation))
                    .put("repeat", 1),
            )
        }
        return JSONObject().put("icon", icon)
    }
}

package io.github.axiom_fn.facepass.substance

import android.view.MotionEvent
import android.view.View
import io.github.axiom_fn.facepass.organon.call
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.axiom_fn.facepass.organon.read

/**
 * The shade: the window SystemUI draws the lock screen in, with its status bar, its notifications and the
 * bouncer over it, a NotificationShadeWindowView read through the controller behind it. What it is asked is
 * asked of the same parts ColorOS asks; a reading that cannot be had throws, and the asker decides what that
 * means.
 */
@JvmInline
value class Shade(val window: View) {

    private val controller: Any get() = window.read("mInteractionEventHandler")!!.read("this\$0")!!

    private val state: Any get() = controller.read("mStatusBarStateController")!!

    private val bouncer: Any get() = controller.read("mPrimaryBouncerInteractor")!!

    /** The keyguard shows, not dozing, with no bouncer over it. */
    val isLockScreen: Boolean
        get() {
            val state = state
            return state.call("getState") == KEYGUARD && state.call("isDozing") != true &&
                bouncer.call("isBouncerShowing") != true
        }

    /** Whether a view under the touch has asked to keep it from its parents, as ViewGroup lets it. */
    val isKept: Boolean get() = (window.read("mGroupFlags") as Int) and FLAG_DISALLOW_INTERCEPT != 0

    /**
     * Whether [event] lands on the keyguard's status bar, the span from its top to its bottom that the quick
     * settings take for a pull down.
     */
    fun isOnStatusBar(event: MotionEvent): Boolean {
        val bar = controller.read("mQuickSettingsController")!!.read("mKeyguardStatusBar") as View
        val at = IntArray(2).also { bar.getLocationInWindow(it) }
        return event.y >= at[1] && event.y <= at[1] + bar.height
    }

    /**
     * Whether the lock screen's notifications take a swipe down from [event], as they judge it: not while they
     * are their own centre, unless it is still being animated, nor while they are a capsule; in their immersive
     * state, around the card; otherwise, with a row of theirs shown, from their top to the shortcuts below them.
     */
    fun isOnNotifications(event: MotionEvent): Boolean {
        val controller = controller
        val helper = controller.read("mLockscreenNotificationDragHelperEx") ?: return false
        val states = helper.read("lockScreenExtStateController")!!.call("get")!!
        val transition = helper.read("oplusLockscreenShadeTransitionController")!!
        if (states.call("isLockScreenNtfCenterState") == true && transition.call("isAnimRunning") != true) {
            return false
        }
        if (states.call("isCapsuleState") == true) return false
        val area = helper.javaClass.onlyMethod("getHotAreaUtil").invoke(helper)!!
        val immersive = states.call("isImmersiveState") == true
        if (!immersive) {
            val loader = window.javaClass.classLoader!!
            val rows = ROWS.mapNotNull { runCatching { loader.load(it) }.getOrNull() }
            val shown = controller.read("mNotificationStackScrollLayoutController")!!.read("mView")!!
                .call("getVisibleChildren") as List<*>
            if (shown.none { row -> rows.any { it.isInstance(row) } }) return false
        }
        val judged = if (immersive) "isTouchInNsslHotAreaForImmersiveState" else "isInSlideDownHotArea"
        val float = Float::class.javaPrimitiveType
        return area.javaClass.getMethod(judged, float, float).invoke(area, event.rawX, event.rawY) == true
    }

    /** Whether [event] lands on the fingerprint sensor's area, as ColorOS draws it. */
    fun isOnFingerprint(event: MotionEvent): Boolean {
        val biometrics = keyguard().call("getOplusBiometricAuthController")!!
        val area = biometrics.javaClass.methods.single { it.name == "isInFingerViewArea" && it.parameterCount == 4 }
        return area.invoke(biometrics, window.context, event, false, state) == true
    }

    /** Asks for the bouncer, animated, for [reason] as SystemUI logs it. */
    fun showBouncer(reason: String) {
        val bouncer = bouncer
        bouncer.javaClass.getMethod("show", Boolean::class.javaPrimitiveType, String::class.java)
            .invoke(bouncer, true, reason)
    }

    /** OplusKeyguardDependencyEx, as DependencyEx holds it. */
    private fun keyguard(): Any {
        val loader = window.javaClass.classLoader!!
        val dependencies = loader.load(DEPENDENCY).getField("sDependency").get(null)!!
        return dependencies.javaClass.getMethod("getDependency", Class::class.java)
            .invoke(dependencies, loader.load(KEYGUARD_DEPENDENCY))!!
    }

    companion object {
        const val CLASS = "com.android.systemui.shade.NotificationShadeWindowView"

        private const val DEPENDENCY = "com.android.systemui.DependencyEx"
        private const val KEYGUARD_DEPENDENCY = "com.android.keyguard.OplusKeyguardDependencyEx"

        /** The rows the notifications count as theirs when they judge a swipe down. */
        private val ROWS = listOf(
            "com.oplus.systemui.statusbar.notification.customcard.OplusCustomRow",
            "com.android.systemui.statusbar.notification.row.ExpandableNotificationRow",
            "com.android.systemui.statusbar.notification.stack.MediaContainerView",
        )

        /** StatusBarState.KEYGUARD: the lock screen, not the shade over it. */
        private const val KEYGUARD = 1

        /** ViewGroup's mark of a child that has asked to keep the touch from its parents. */
        private const val FLAG_DISALLOW_INTERCEPT = 0x80000
    }
}

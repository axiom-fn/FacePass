package io.github.axiom_fn.facepass.intervention.act

import android.animation.ValueAnimator
import android.view.View
import android.widget.ImageView
import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.methodsNamed
import io.github.axiom_fn.facepass.organon.read
import io.github.libxposed.api.XposedInterface
import java.lang.ref.WeakReference

/**
 * The sensor mark: the act that lets the grey fingerprint ColorOS draws over the under-display sensor give
 * way while a chosen app's prompt shows an error, and brings it back after.
 *
 * Only the image is faded (ImageView.setImageAlpha), never the view: ColorOS sets the view's alpha itself on
 * every touch, and its own way to hide the mark also stops the touch panel from sensing. The sensor keeps
 * working throughout. The mark is reached through OnScreenFingerprintUiMech, seen when it shows the mark.
 */
object SensorMark : Act("sensor mark", Place.SYSTEM_UI) {

    private const val MECH = "com.oplus.systemui.biometrics.finger.udfps.OnScreenFingerprintUiMech"
    private const val OPAQUE = 255
    private const val YIELD_MS = 150L
    private const val RETURN_MS = 300L

    @Volatile private var mech: WeakReference<Any>? = null

    /** The mark this act has faded, and the animation running on it, which lives on the mark's own thread. */
    @Volatile private var faded: WeakReference<ImageView>? = null
    @Volatile private var running: ValueAnimator? = null

    override fun apply(loader: ClassLoader) {
        val mech = loader.load(MECH)
        val seen = listOf("fpIconShow", "fpIconHide").flatMap(mech::methodsNamed)
        check(seen.isNotEmpty()) { "no fpIconShow in $MECH" }
        seen.forEach { hook(it, sight) }
        mech.declaredConstructors.forEach { hook(it, sight) }
    }

    private val sight = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        chain.getThisObject()?.let { mech = WeakReference(it) }
        result
    }

    private fun mark(): ImageView? = runCatching { mech?.get()?.read("fpIcon") as? ImageView }.getOrNull()

    /** The mark fades out while [prompt], the prompt's icon, shows the error. */
    fun yieldTo(prompt: View) {
        val mark = mark() ?: return
        faded = WeakReference(mark)
        mark.post { fade(mark, 0, YIELD_MS) }
        prompt.removeOnAttachStateChangeListener(restoreOnDetach)
        prompt.addOnAttachStateChangeListener(restoreOnDetach)
    }

    /** The mark comes back, if this act had faded it. */
    fun restore(animated: Boolean = true) {
        val mark = faded?.get() ?: return
        faded = null
        mark.post { fade(mark, OPAQUE, if (animated) RETURN_MS else 0L) }
    }

    /** On the mark's thread: its window may be drawn by a thread of ColorOS's own, not the main one. */
    private fun fade(mark: ImageView, to: Int, durationMs: Long) {
        running?.cancel()
        running = null
        if (durationMs == 0L) {
            mark.imageAlpha = to
            return
        }
        running = ValueAnimator.ofInt(mark.imageAlpha, to).apply {
            duration = durationMs
            addUpdateListener { mark.imageAlpha = it.animatedValue as Int }
            start()
        }
    }

    /** A prompt that closes while the mark is faded must not leave it faded for the lock screen. */
    private val restoreOnDetach = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: View) = Unit

        override fun onViewDetachedFromWindow(view: View) {
            view.removeOnAttachStateChangeListener(this)
            runCatching { restore(animated = false) }.onFailure { Journal.error("$name: mark not restored", it) }
        }
    }
}

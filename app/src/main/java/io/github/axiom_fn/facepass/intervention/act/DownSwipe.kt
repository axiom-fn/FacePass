package io.github.axiom_fn.facepass.intervention.act

import android.content.Context
import android.content.res.Resources
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.judgment.CredentialBouncer
import io.github.axiom_fn.facepass.judgment.Warrant
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.axiom_fn.facepass.substance.Shade
import io.github.libxposed.api.XposedInterface
import kotlin.math.abs

/**
 * The down swipe: the act that opens the bouncer for the credential alone when the lock screen is swiped down,
 * while the strict warrant is required: the one unlock it admits, the credential, is then had without face
 * taking it first. A swipe up is left to face (DeferredFace). Under the loose warrant fingerprint is admitted,
 * and the lock screen is left as it is.
 *
 * Where a swipe down on the lock screen is ColorOS's own, it is judged as ColorOS judges it, by the same
 * questions asked of the same parts: the status bar, from its top to its bottom, which the quick settings take;
 * the notifications, which take a swipe down anywhere from their top to the shortcuts below them, or around the
 * card in their immersive state; and the fingerprint sensor. The drag down of the lock screen, which takes a
 * swipe down anywhere else and opens nothing there, is what this act stands in for. A touch that starts on none
 * of them, on the keyguard, neither dozing nor behind the bouncer, is followed. Once it has gone down past the
 * touch slop, and more down than across, as ColorOS starts its own swipes, the shade is told the touch was
 * cancelled, the bouncer is asked for, and the rest of the touch is kept from it; unless a view under it has
 * asked to keep the touch to itself. Should the notifications not be read, the touch is left to them. Not while
 * the screen is covered, as in a pocket: the proximity sensor is listened to from the touch's start to its end,
 * and a swipe is taken only once it has said the screen is clear.
 */
object DownSwipe : Act("down swipe", Place.SYSTEM_UI) {

    /** The reason the bouncer is shown for, as SystemUI logs it. */
    private const val REASON = "FacePass: swipe down for the credential"

    private var startX = 0f
    private var startY = 0f
    private var following = false
    private var taken = false

    /** What has once been unreadable, so the journal says each once. */
    private val unread = mutableSetOf<String>()

    /** What the proximity sensor last said in this touch: covered, clear, or nothing yet. */
    @Volatile private var covered: Boolean? = null
    private var sensors: SensorManager? = null

    private val proximity = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            covered = event.values.firstOrNull()?.let { it < event.sensor.maximumRange } ?: return
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    override fun apply(loader: ClassLoader) {
        val dispatch = loader.load(Shade.CLASS).onlyMethod("dispatchTouchEvent") {
            it.parameterTypes.contentEquals(arrayOf(MotionEvent::class.java))
        }
        hook(dispatch, touch)
    }

    /** dispatchTouchEvent(event), on the main thread. */
    private val touch = XposedInterface.Hooker { chain ->
        val event = chain.getArg(0) as? MotionEvent ?: return@Hooker chain.proceed()
        val shade = (chain.getThisObject() as? View)?.let(::Shade) ?: return@Hooker chain.proceed()
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                taken = false
                val onLockScreen = Warrant.level() == Warrant.Level.STRICT &&
                    runCatching { shade.isLockScreen }.getOrDefault(false)
                if (onLockScreen) CredentialBouncer.close()
                following = onLockScreen && !isColorOsSwipe(shade, event)
                if (following) listen(shade.window.context)
                startX = event.rawX
                startY = event.rawY
                chain.proceed()
            }
            MotionEvent.ACTION_MOVE -> when {
                taken -> true
                !following -> chain.proceed()
                covered == true || isKept(shade) -> {
                    stopFollowing()
                    chain.proceed()
                }
                covered == false && isDownSwipe(event, shade.window) -> take(chain, event, shade)
                else -> chain.proceed()
            }
            else -> {
                val wasTaken = taken
                stopFollowing()
                taken = false
                if (wasTaken) true else chain.proceed()
            }
        }
    }

    /** From the touch's start; with no proximity sensor, the screen is taken as clear. */
    private fun listen(context: Context) {
        val manager = sensors ?: context.getSystemService(SensorManager::class.java).also { sensors = it }
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        covered = if (sensor == null) false else null
        if (sensor != null) manager.registerListener(proximity, sensor, SensorManager.SENSOR_DELAY_FASTEST)
    }

    private fun stopFollowing() {
        following = false
        covered = null
        sensors?.unregisterListener(proximity)
    }

    /**
     * Past the touch slop, and more down than across, as ColorOS starts its own swipes: the slop widened for an
     * ambiguous gesture. Past it upwards, the touch is no longer followed.
     */
    private fun isDownSwipe(event: MotionEvent, window: View): Boolean {
        val configuration = ViewConfiguration.get(window.context)
        var slop = configuration.scaledTouchSlop.toFloat()
        if (event.classification == MotionEvent.CLASSIFICATION_AMBIGUOUS_GESTURE) {
            slop *= configuration.scaledAmbiguousGestureMultiplier
        }
        val down = event.rawY - startY
        if (down < -slop) stopFollowing()
        return down > slop && down > abs(event.rawX - startX)
    }

    private fun take(chain: XposedInterface.Chain, event: MotionEvent, shade: Shade): Boolean {
        stopFollowing()
        taken = true
        val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
        runCatching { chain.proceed(arrayOf(cancel)) }
        cancel.recycle()
        CredentialBouncer.open()
        runCatching { shade.showBouncer(REASON) }.onFailure { Journal.error("$name: bouncer not opened", it) }
        return true
    }

    /**
     * Whether a swipe down from the touch's start is ColorOS's own: the status bar's, the notifications', or the
     * fingerprint sensor's.
     */
    private fun isColorOsSwipe(shade: Shade, event: MotionEvent): Boolean =
        onStatusBar(shade, event) || onNotifications(shade, event) || onFingerprint(shade, event)

    /** Unreadable, the status bar's height is taken for its span. */
    private fun onStatusBar(shade: Shade, event: MotionEvent): Boolean = runCatching {
        shade.isOnStatusBar(event)
    }.getOrElse {
        once("status bar's area unreadable", it)
        event.rawY <= statusBarHeight()
    }

    /** Unreadable, the touch is the notifications'. */
    private fun onNotifications(shade: Shade, event: MotionEvent): Boolean = runCatching {
        shade.isOnNotifications(event)
    }.getOrElse {
        once("notifications unreadable", it)
        true
    }

    /** Unreadable, it is taken as not: the swipe down is kept, and a press there seldom travels far enough. */
    private fun onFingerprint(shade: Shade, event: MotionEvent): Boolean = runCatching {
        shade.isOnFingerprint(event)
    }.getOrElse {
        once("fingerprint area unreadable", it)
        false
    }

    /** Unreadable, the touch is taken as not kept. */
    private fun isKept(shade: Shade): Boolean = runCatching { shade.isKept }.getOrElse {
        once("view's keeping unreadable", it)
        false
    }

    private fun once(what: String, cause: Throwable) {
        if (unread.add(what)) Journal.error("$name: $what", cause)
    }

    private fun statusBarHeight(): Int {
        val resources = Resources.getSystem()
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id != 0) resources.getDimensionPixelSize(id) else 0
    }
}

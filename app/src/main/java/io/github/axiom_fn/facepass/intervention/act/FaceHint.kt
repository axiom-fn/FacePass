package io.github.axiom_fn.facepass.intervention.act

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.Process
import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.judgment.FluidSpan
import io.github.axiom_fn.facepass.judgment.Whitelist
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.methodsNamed
import io.github.axiom_fn.facepass.substance.Device
import io.github.axiom_fn.facepass.substance.FluidHint
import io.github.axiom_fn.facepass.substance.Session
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap

/**
 * The face hint: the act that shows the Fluid Cloud hint (FluidHint) while face runs: shut while the
 * face is looked for, shaking for a moment when face is refused or gives up, opening when the prompt is
 * passed. A Live Update notification, posted as the module app through NotificationManagerInternal;
 * QuietHint keeps it compact, without a heads-up, UnlistedHint keeps it to the status bar,
 * and StillCloud keeps a tap or a long press from opening it.
 */
object FaceHint : Act("face hint", Place.SYSTEM_SERVER) {

    /** How long a refusal stays in Fluid Cloud, the shake included, before the hint goes. */
    private const val REFUSED_MS = 1_200L

    /** How long the padlock takes to open and then stays open, before the hint goes with the prompt. */
    private const val OPENED_MS = 1_100L

    /** BIOMETRIC_ERROR_CANCELED: another sensor won. */
    private const val CANCELED = 5

    private const val NOTIFICATIONS = "com.android.server.notification.NotificationManagerInternal"

    /** A hint on screen: the face sensors it stands for, and the user it was posted to. */
    private class Shown(val faceIds: Set<Int>, val userId: Int)

    private val showing: MutableMap<Any, Shown> = Collections.synchronizedMap(WeakHashMap())

    /** Sessions whose hint has gone, or shows a refusal; it does not come back. */
    private val done: MutableMap<Any, Boolean> = Collections.synchronizedMap(WeakHashMap())

    /** Sessions whose hint shows the padlock opening; the end of the session leaves it to finish. */
    private val opening: MutableMap<Any, Boolean> = Collections.synchronizedMap(WeakHashMap())

    private val main by lazy { Handler(Looper.getMainLooper()) }

    /** Reached lazily: notification service and package manager start after the hooks. */
    private class Poster(val service: Any, val enqueue: Method, val cancel: Method, val context: Context, val uid: Int)

    @Volatile private var loader: ClassLoader? = null
    @Volatile private var poster: Poster? = null

    override fun apply(loader: ClassLoader) {
        check(loader.load(NOTIFICATIONS).methods.any { it.name == "enqueueNotification" && it.parameterCount == 8 }) {
            "no enqueueNotification(8)"
        }
        this.loader = loader
        val session = loader.load(Session.CLASS)
        fun on(name: String, hooker: XposedInterface.Hooker) = session.methodsNamed(name).forEach { hook(it, hooker) }
        on("startAllPreparedSensorsExceptFingerprint", started)
        on("startAllPreparedSensors", started)
        on("onAuthenticationSucceeded", succeeded)
        on("onAuthenticationRejected", rejected)
        on("onAuthenticationTimedOut", faceStopped)
        on("onErrorReceived", faceStopped)
        on("onDialogDismissed", ended)
        on("onCancelAuthSession", ended)
        on("onClientDied", ended)
    }

    private val started = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        chain.getThisObject()?.let {
            runCatching { show(Session(it)) }.onFailure { e -> Journal.error("$name: not shown", e) }
        }
        result
    }

    /** onAuthenticationSucceeded: by face or by fingerprint, the padlock opens. */
    private val succeeded = XposedInterface.Hooker { chain ->
        chain.getThisObject()?.let { runCatching { open(it) }.onFailure { e -> Journal.error("$name: not opened", e) } }
        chain.proceed()
    }

    /** onAuthenticationRejected(sensorId): the face was seen and not matched. */
    private val rejected = XposedInterface.Hooker { chain ->
        val raw = chain.getThisObject()
        val sensorId = chain.getArgs().getOrNull(0) as? Int
        if (raw != null && showing[raw]?.faceIds?.contains(sensorId) == true) fail(raw)
        chain.proceed()
    }

    /** onAuthenticationTimedOut / onErrorReceived (sensorId, cookie, error, vendorCode): no face, or face gave up. */
    private val faceStopped = XposedInterface.Hooker { chain ->
        val raw = chain.getThisObject()
        val sensorId = chain.getArgs().getOrNull(0) as? Int
        val error = chain.getArgs().getOrNull(2)
        if (raw != null && showing[raw]?.faceIds?.contains(sensorId) == true) {
            // Cancelled: another sensor won, which is no failure of face.
            if (error == CANCELED) hide(raw) else fail(raw)
        }
        chain.proceed()
    }

    private val ended = XposedInterface.Hooker { chain ->
        chain.getThisObject()?.let(::hide)
        chain.proceed()
    }

    private fun show(session: Session) {
        val raw = session.raw
        if (raw in showing || raw in done || session.packageName !in Whitelist) return
        val faceIds = session.faceSensorIds.ifEmpty { return }
        val poster = poster() ?: return
        // An app clone (user 999) asks from beside the foreground user; the module app and Fluid Cloud live in it.
        val userId = Device.foregroundUser() ?: session.userId
        post(poster, userId, FluidHint.State.LOOKING)
        showing[raw] = Shown(faceIds, userId)
    }

    /**
     * The padlock shakes, the same notification updated, and the hint goes after [REFUSED_MS].
     * A session that ends sooner takes it with it.
     */
    private fun fail(raw: Any) {
        val shown = showing[raw] ?: return
        if (done.put(raw, true) == true) return
        val poster = poster() ?: return
        runCatching { post(poster, shown.userId, FluidHint.State.REFUSED) }
            .onFailure { Journal.error("$name: refusal not shown", it) }
        main.postDelayed({ remove(raw) }, REFUSED_MS)
    }

    /** The padlock opens, even after a refusal still showing, and the hint goes after [OPENED_MS]. */
    private fun open(raw: Any) {
        val shown = showing[raw] ?: run {
            Journal.info("$name: passed with no hint showing")
            return
        }
        if (opening.put(raw, true) == true) return
        done[raw] = true
        main.postDelayed({ remove(raw) }, OPENED_MS)
        val poster = poster() ?: return
        post(poster, shown.userId, FluidHint.State.OPENED)
        Journal.info("$name: padlock opened")
    }

    private fun post(poster: Poster, userId: Int, state: FluidHint.State) {
        val notification = FluidHint.notification(poster.context, state, FluidSpan.current())
        poster.enqueue.invoke(poster.service, *poster.caller(), null, FluidHint.NOTIFICATION_ID, notification, userId)
    }

    /** The session ends: the hint goes with it, unless the padlock is opening, which ends by itself. */
    private fun hide(raw: Any) {
        if (opening[raw] == true) return
        remove(raw)
    }

    private fun remove(raw: Any) {
        done[raw] = true
        val shown = showing.remove(raw) ?: return
        val poster = poster() ?: return
        runCatching {
            poster.cancel.invoke(poster.service, *poster.caller(), null, FluidHint.NOTIFICATION_ID, shown.userId)
        }
            .onFailure { Journal.error("$name: not removed", it) }
    }

    /** (pkg, opPkg, callingUid, callingPid): as the module app itself would post. */
    private fun Poster.caller(): Array<Any> = arrayOf(context.packageName, context.packageName, uid, Process.myPid())

    @Synchronized
    private fun poster(): Poster? {
        poster?.let { return it }
        val loader = loader ?: return null
        return runCatching {
            val internal = loader.load(NOTIFICATIONS)
            val context = Device.systemContext()!!
                .createPackageContext(moduleInfo.packageName, Context.CONTEXT_IGNORE_SECURITY)
            Poster(
                service = loader.load("com.android.server.LocalServices")
                    .getMethod("getService", Class::class.java).invoke(null, internal)!!,
                enqueue = internal.methods.first { it.name == "enqueueNotification" && it.parameterCount == 8 },
                cancel = internal.methods.first { it.name == "cancelNotification" && it.parameterCount == 7 },
                context = context,
                // LSPosed's ApplicationInfo for the module carries no uid; the installed package does.
                uid = context.applicationInfo.uid.also { check(it > 0) { "module uid unknown" } },
            )
        }.onFailure { Journal.error("$name: notification service not ready", it) }
            .getOrNull()
            ?.also { poster = it }
    }
}

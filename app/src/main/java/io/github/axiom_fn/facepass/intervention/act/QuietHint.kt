package io.github.axiom_fn.facepass.intervention.act

import android.service.notification.StatusBarNotification
import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.axiom_fn.facepass.substance.FluidHint
import io.github.libxposed.api.XposedInterface

/**
 * The quiet hint: the act that keeps the face hint from a heads-up, so Fluid Cloud shows it compact,
 * without the large card it draws for a heads-up.
 *
 * Every heads-up decision, ColorOS's for Live Updates included, asks the peek filters; the one for
 * importance below HIGH is made to answer "suppress" for the face hint, and for nothing else.
 */
object QuietHint : Act("quiet hint", Place.SYSTEM_UI) {

    private const val NOT_IMPORTANT =
        "com.android.systemui.statusbar.notification.interruption.PeekNotImportantSuppressor"
    private const val ENTRY = "com.android.systemui.statusbar.notification.collection.NotificationEntry"

    override fun apply(loader: ClassLoader) {
        val entry = loader.load(ENTRY)
        val suppress = loader.load(NOT_IMPORTANT).onlyMethod("shouldSuppress") {
            it.parameterTypes.contentEquals(arrayOf(entry))
        }
        hook(suppress, peek)
    }

    /** shouldSuppress(entry) */
    private val peek = XposedInterface.Hooker { chain ->
        val sbn = runCatching { chain.getArg(0)?.let { it.javaClass.getMethod("getSbn").invoke(it) } }.getOrNull()
        if (FluidHint.isShownBy(sbn as? StatusBarNotification, moduleInfo.packageName)) true else chain.proceed()
    }
}

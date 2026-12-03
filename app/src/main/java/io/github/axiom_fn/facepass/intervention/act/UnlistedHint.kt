package io.github.axiom_fn.facepass.intervention.act

import android.service.notification.StatusBarNotification
import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.axiom_fn.facepass.substance.FluidHint
import io.github.libxposed.api.XposedInterface

/**
 * The unlisted hint: the act that leaves the face hint to Fluid Cloud in the status bar alone, without the
 * card Fluid Cloud draws for it among the notifications, on the lock screen and in the shade, or on the
 * always-on display.
 *
 * Fluid Cloud takes a Live Update where its flags say: 1 the status bar, 2 a card among the notifications,
 * in place of the notification itself, 4 the always-on display. For the face hint the flags keep 1 only;
 * the notification, no longer taken into a card, is then kept out of the list by ColorOS's own filter for
 * what Fluid Cloud shows, "LiveAlert", made to take the face hint as well.
 */
object UnlistedHint : Act("unlisted hint", Place.SYSTEM_UI) {

    private const val PACKAGE = "com.oplus.systemui.statusbar.notification.livealert.data"
    private const val FLAGS = "$PACKAGE.repository.OplusLiveAlertFilters"
    private const val LIVE_ALERT_FILTER = "$PACKAGE.interactor.OplusLiveAlertNotificationsInteractor\$preGroupFilter\$1"
    private const val ENTRY = "com.android.systemui.statusbar.notification.collection.NotificationEntry"

    /** The flag for the status bar; the card (2) and the always-on display (4) are left out. */
    private const val STATUS_BAR = 1

    @Volatile private var lastFlags = -1

    override fun apply(loader: ClassLoader) {
        val entry = loader.load(ENTRY)
        hook(loader.load(FLAGS).onlyMethod("filterEntry") { it.parameterTypes.contentEquals(arrayOf(entry)) }, flags)
        val filter = loader.load(LIVE_ALERT_FILTER).onlyMethod("shouldFilterOut") {
            it.parameterTypes.contentEquals(arrayOf(entry, Long::class.javaPrimitiveType))
        }
        hook(filter, out)
    }

    /** filterEntry(entry): Int, the places Fluid Cloud takes the notification to. */
    private val flags = XposedInterface.Hooker { chain ->
        val given = chain.proceed()
        if (!isFaceHint(chain.getArg(0)) || given !is Int) return@Hooker given
        val kept = given and STATUS_BAR
        if (given != lastFlags) {
            lastFlags = given
            Journal.info("$name: Fluid Cloud flags $given, kept $kept")
        }
        kept
    }

    /** shouldFilterOut(entry, now) */
    private val out = XposedInterface.Hooker { chain ->
        if (isFaceHint(chain.getArg(0))) true else chain.proceed()
    }

    private fun isFaceHint(entry: Any?): Boolean {
        val sbn = runCatching { entry?.let { it.javaClass.getMethod("getSbn").invoke(it) } }.getOrNull()
        return FluidHint.isShownBy(sbn as? StatusBarNotification, moduleInfo.packageName)
    }
}

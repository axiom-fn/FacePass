package io.github.axiom_fn.facepass.intervention.act

import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.judgment.CredentialBouncer
import io.github.axiom_fn.facepass.judgment.Warrant
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.call
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.axiom_fn.facepass.organon.read
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Method

/**
 * The deferred face: the act that keeps face unlock on the keyguard from starting until the bouncer is fully
 * shown, while a warrant is required. The lock screen is then left to fingerprint, and the unlock the warrant
 * judges is the one the user chose, not a face seen as the screen woke.
 *
 * ColorOS asks one question before every face unlock on the keyguard, whatever set it off: waking, lifting,
 * a touch on the panel or the sensor, the bouncer. It is answered "no" unless the bouncer is fully shown; the
 * moment it is, ColorOS asks again, and face starts as it always has. A bouncer opened by a swipe down for
 * the credential (DownSwipe) is refused face throughout, and so is the lock screen it leaves behind. When the
 * bouncer goes, a face still being looked for is cancelled: ColorOS, which scans on the lock screen as well,
 * would leave it running. With no warrant, nothing is changed; nor is anything while the bouncer's state
 * cannot be read, as after a ColorOS update might be: face unlock is not to be lost to a misreading.
 */
object DeferredFace : Act("deferred face", Place.SYSTEM_UI) {

    private const val CONTROLLER = "com.oplus.systemui.biometrics.OplusBiometricAuthController"
    private const val CAUSE = "com.android.systemui.deviceentry.shared.FaceAuthUiEvent"
    private const val BOUNCER_CALLBACK =
        "com.android.systemui.deviceentry.domain.interactor.SystemUIDeviceEntryFaceAuthInteractor\$keyguardCallback\$1"

    private lateinit var faceUnlockHelper: Method

    /** Whether the bouncer's state has once been unreadable, so the journal says it once. */
    @Volatile private var unread = false

    override fun apply(loader: ClassLoader) {
        val cause = loader.load(CAUSE)
        val controller = loader.load(CONTROLLER)
        val listen = controller.onlyMethod("shouldListenForFace") {
            it.parameterTypes.contentEquals(arrayOf(Int::class.javaPrimitiveType, cause))
        }
        faceUnlockHelper = controller.onlyMethod("getMFaceUnlockHelper") { it.parameterCount == 0 }
        hook(listen, listening)
        val fullyShowing = loader.load(BOUNCER_CALLBACK).onlyMethod("onKeyguardBouncerFullyShowingChanged") {
            it.parameterTypes.contentEquals(arrayOf(Boolean::class.javaPrimitiveType))
        }
        hook(fullyShowing, bouncerChanged)
    }

    /** shouldListenForFace(type, cause) */
    private val listening = XposedInterface.Hooker { chain ->
        if (Warrant.level() == Warrant.Level.OFF) return@Hooker chain.proceed()
        val shown = runCatching { isBouncerFullyShown(chain.getThisObject()) }.getOrNull()
        if (shown == null) {
            if (!unread) Journal.info("$name: bouncer state unreadable, face left to ColorOS")
            unread = true
            return@Hooker chain.proceed()
        }
        val forCredential = CredentialBouncer.holds(shown)
        if (shown && !forCredential) chain.proceed() else false
    }

    /** onKeyguardBouncerFullyShowingChanged(fullyShowing), on the face auth interactor's callback. */
    private val bouncerChanged = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        if (chain.getArg(0) == false && Warrant.level() != Warrant.Level.OFF) {
            runCatching {
                val interactor = chain.getThisObject()?.read("this\$0") ?: return@runCatching
                if (interactor.call("isFaceAuthRunning") == true) interactor.call("cancelFaceAuth")
            }.onFailure { Journal.error("$name: face not cancelled", it) }
        }
        result
    }

    /**
     * KeyguardUpdateMonitor's own word, set before it tells anyone that the bouncer is fully shown or gone;
     * null when it cannot be read as one.
     */
    private fun isBouncerFullyShown(controller: Any?): Boolean? {
        val monitor = faceUnlockHelper.invoke(controller)?.read("mUpdateMonitor") ?: return null
        return monitor.read("mPrimaryBouncerFullyShown") as? Boolean
    }
}

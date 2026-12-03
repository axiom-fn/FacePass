package io.github.axiom_fn.facepass.intervention.act

import android.os.Binder
import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.judgment.KeyTrial
import io.github.axiom_fn.facepass.judgment.Whitelist
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.axiom_fn.facepass.substance.Device
import io.github.libxposed.api.XposedInterface

/**
 * The bound face: the act that, while the user tries it (KeyTrial), counts face among the sensors a chosen
 * app's new key is bound to.
 *
 * A key opened by a strong biometric is bound, when made, to the sensors BiometricService names as strong, and
 * Keystore takes a token only from one of them. ColorOS face is not named, so its token is refused even when
 * handed on (KeyedFace). While a chosen app asks for the names, the strength comparison is passed, and face is
 * named with fingerprint. Keys made before keep the sensors they were bound to; an app that compares the names
 * to see whether the biometrics changed sees them change.
 */
object BoundFace : Act("bound face", Place.SYSTEM_SERVER) {

    private const val AUTH_SERVICE = "com.android.server.biometrics.AuthService\$AuthServiceImpl"

    private val naming = ThreadLocal<Boolean>()

    override fun apply(loader: ClassLoader) {
        val names = loader.load(AUTH_SERVICE).onlyMethod("getAuthenticatorIds") { it.parameterCount == 1 }
        val int = Int::class.javaPrimitiveType
        val atLeast = loader.load("com.android.server.biometrics.Utils")
            .onlyMethod("isAtLeastStrength") { it.parameterTypes.contentEquals(arrayOf(int, int)) }
        hook(names, named)
        hook(atLeast, strength)
    }

    /** getAuthenticatorIds(userId): asked in the app, by Keystore as a key is made and by the app itself. */
    private val named = XposedInterface.Hooker { chain ->
        if (!KeyTrial.on) return@Hooker chain.proceed()
        val caller = Device.packagesOf(Binder.getCallingUid()).firstOrNull { it in Whitelist }
            ?: return@Hooker chain.proceed()
        naming.set(true)
        try {
            chain.proceed().also { Journal.info("$caller: strong sensors named with face ${show(it)} (trial)") }
        } finally {
            naming.remove()
        }
    }

    private val strength = XposedInterface.Hooker { chain ->
        if (naming.get() == true) true else chain.proceed()
    }

    private fun show(ids: Any?): String = (ids as? LongArray)?.contentToString() ?: ids.toString()
}

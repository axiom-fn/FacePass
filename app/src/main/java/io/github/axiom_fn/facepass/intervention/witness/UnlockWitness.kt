package io.github.axiom_fn.facepass.intervention.witness

import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.intervention.Witness
import io.github.axiom_fn.facepass.judgment.Standing
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.binderOf
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.axiom_fn.facepass.substance.Unlock
import io.github.libxposed.api.XposedInterface

/**
 * The unlock witness: records for the standing how the keyguard is passed, and when it shows and goes.
 *
 * SystemUI reports each unlock to the trust service: the lock screen credential as a successful attempt, a
 * fingerprint or a face by its source. It tells the activity task manager when the keyguard shows and when it
 * is gone. Only what the services took is recorded: a call they refuse leaves the standing as it was.
 */
object UnlockWitness : Witness("unlock witness", Place.SYSTEM_SERVER) {

    private const val TRUST = "com.android.server.trust.TrustManagerService"
    private const val TRUST_STUB = "android.app.trust.ITrustManager\$Stub"
    private const val TASKS = "com.android.server.wm.ActivityTaskManagerService"

    override fun apply(loader: ClassLoader) {
        val boolean = Boolean::class.javaPrimitiveType
        val int = Int::class.javaPrimitiveType
        val source = loader.load(Unlock.SOURCE)
        val trust = loader.binderOf(TRUST, TRUST_STUB)
        val attempted = trust.onlyMethod("reportUnlockAttempt") {
            it.parameterTypes.contentEquals(arrayOf(boolean, int))
        }
        val biometricUnlocked = trust.onlyMethod("unlockedByBiometricForUser") {
            it.parameterTypes.contentEquals(arrayOf(int, source))
        }
        val lockScreenShown = loader.load(TASKS).onlyMethod("setLockScreenShown") {
            it.parameterTypes.firstOrNull() == boolean
        }
        hook(attempted, attempt)
        hook(biometricUnlocked, biometric)
        hook(lockScreenShown, shown)
    }

    /** reportUnlockAttempt(authenticated, userId): the credential, when authenticated. */
    private val attempt = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        if (chain.getArg(0) == true) record(Unlock.CREDENTIAL, chain.getArg(1))
        result
    }

    /** unlockedByBiometricForUser(userId, source) */
    private val biometric = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        Unlock.of(chain.getArg(1))?.let { record(it, chain.getArg(0)) }
        result
    }

    /** setLockScreenShown(keyguardShowing, aodShowing) */
    private val shown = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        val showing = chain.getArg(0) as? Boolean
        if (showing != null && Standing.keyguard(showing)) {
            Journal.info(if (showing) "$name: keyguard shown" else "$name: keyguard gone, ${Standing.describe()}")
        }
        result
    }

    private fun record(proof: Unlock, user: Any?) {
        val taken = Standing.report(proof)
        Journal.info("$name: ${proof.name.lowercase()} reported (user $user)${if (taken) "" else ", not taken"}")
    }
}

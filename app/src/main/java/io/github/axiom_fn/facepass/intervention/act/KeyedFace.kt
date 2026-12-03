package io.github.axiom_fn.facepass.intervention.act

import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.judgment.KeyTrial
import io.github.axiom_fn.facepass.judgment.Whitelist
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.methodsNamed
import io.github.axiom_fn.facepass.substance.Session
import io.github.libxposed.api.XposedInterface

/**
 * The keyed face: the act that, while the user tries it (KeyTrial), hands a chosen app's face success to
 * Keystore as a strong biometric's.
 *
 * AuthSession keeps a success's token for Keystore only when the sensor is strong, and ColorOS face is not.
 * Every face success is handed on, not only one bound to an operation: a key that stays open for a time
 * after the user is verified asks for no operation, yet waits for the token all the same. The token is passed
 * on as it is; Keystore checks its signature and the key's sensors itself, and refuses what it does not
 * accept. An app refused its key usually asks again, and RetryRule then gives it fingerprint.
 */
object KeyedFace : Act("keyed face", Place.SYSTEM_SERVER) {

    override fun apply(loader: ClassLoader) {
        val success = loader.load(Session.CLASS).methodsNamed("onAuthenticationSucceeded")
            .filter { it.parameterTypes.count { type -> type == Boolean::class.javaPrimitiveType } == 1 }
        check(success.isNotEmpty()) { "no onAuthenticationSucceeded(sensorId, strong, token)" }
        success.forEach { hook(it, succeeded) }
    }

    /** onAuthenticationSucceeded(sensorId, strong, token) */
    private val succeeded = XposedInterface.Hooker { chain ->
        val raw = chain.getThisObject()
        val args = chain.getArgs().toTypedArray()
        val strong = chain.executable.parameterTypes.indexOf(Boolean::class.javaPrimitiveType)
        val sensorId = args.getOrNull(0) as? Int
        if (!KeyTrial.on || raw == null || sensorId == null || args[strong] == true) return@Hooker chain.proceed()
        val session = Session(raw)
        if (sensorId !in session.faceSensorIds || session.packageName !in Whitelist) return@Hooker chain.proceed()
        Journal.info("${session.packageName}: face success to Keystore, operation ${session.operationId} (trial)")
        args[strong] = true
        chain.proceed(args)
    }
}

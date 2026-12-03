package io.github.axiom_fn.facepass.intervention.act

import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.judgment.Whitelist
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.methodsNamed
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.axiom_fn.facepass.substance.Session
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Method

/**
 * The fingerprint fallback: the act that makes sure fingerprint listens once face has failed in a chosen
 * app's prompt.
 *
 * Face and fingerprint are meant to start together (PromptPanel). Should fingerprint still be only prepared
 * when face is refused, times out or gives up, it is started then, by the session's own onStartFingerprint,
 * as when SystemUI asks for fingerprint after face. A sensor already started is left alone: started twice,
 * it would throw on the biometric thread. A face cancelled by another sensor's success is no failure.
 */
object FingerprintFallback : Act("fingerprint fallback", Place.SYSTEM_SERVER) {

    /** BIOMETRIC_ERROR_CANCELED */
    private const val CANCELED = 5

    @Volatile private var startFingerprint: Method? = null

    override fun apply(loader: ClassLoader) {
        val session = loader.load(Session.CLASS)
        startFingerprint = session.onlyMethod("onStartFingerprint") { it.parameterCount == 0 }
        session.methodsNamed("onAuthenticationRejected").forEach { hook(it, refused) }
        session.methodsNamed("onAuthenticationTimedOut").forEach { hook(it, stopped) }
        session.methodsNamed("onErrorReceived").forEach { hook(it, stopped) }
    }

    /** onAuthenticationRejected(sensorId) */
    private val refused = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        afterFace(chain.getThisObject(), chain.getArgs().getOrNull(0) as? Int)
        result
    }

    /** onAuthenticationTimedOut / onErrorReceived (sensorId, cookie, error, vendorCode) */
    private val stopped = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        val args = chain.getArgs()
        if (args.getOrNull(2) != CANCELED) afterFace(chain.getThisObject(), args.getOrNull(0) as? Int)
        result
    }

    private fun afterFace(raw: Any?, sensorId: Int?) {
        raw ?: return
        runCatching {
            val session = Session(raw)
            if (sensorId == null || sensorId !in session.faceSensorIds || session.packageName !in Whitelist) return
            if (session.state != Session.SHOWING && session.state != Session.PAUSED) return
            val fingerprints = session.fingerprintSensors.ifEmpty { return }
            val prepared = fingerprints.map { it.isPrepared }
            if (null in prepared) {
                Journal.info("${session.packageName}: face failed, fingerprint state unknown; left as it is")
                return
            }
            if (false in prepared) {
                Journal.info("${session.packageName}: face failed, fingerprint already listening")
                return
            }
            startFingerprint?.invoke(raw)
            Journal.info("${session.packageName}: face failed, fingerprint started")
        }.onFailure { Journal.error("$name: fingerprint not started", it) }
    }
}

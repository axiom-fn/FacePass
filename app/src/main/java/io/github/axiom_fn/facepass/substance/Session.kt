package io.github.axiom_fn.facepass.substance

import io.github.axiom_fn.facepass.organon.read
import io.github.axiom_fn.facepass.organon.readInt

/** A session: one verification in progress, an AuthSession of system_server. */
@JvmInline
value class Session(val raw: Any) {

    val packageName: String? get() = runCatching { raw.read("mOpPackageName") as? String }.getOrNull()

    val userId: Int get() = runCatching { raw.readInt("mUserId") }.getOrDefault(0)

    /** The Keystore operation the session would authorise; 0 when it binds no key. */
    val operationId: Long get() = runCatching { raw.read("mOperationId") as Long }.getOrDefault(0L)

    val state: Int? get() = runCatching { raw.readInt("mState") }.getOrNull()

    /** Face sensors PreAuthInfo admitted to this session. */
    val faceSensorIds: Set<Int> get() = eligible.filter { it.isFace }.mapNotNull { it.id }.toSet()

    /** Fingerprint sensors PreAuthInfo admitted to this session. */
    val fingerprintSensors: List<Sensor> get() = eligible.filter { it.isFingerprint }

    /** Every sensor PreAuthInfo admitted to this session. */
    private val eligible: List<Sensor>
        get() {
            val sensors = raw.read("mPreAuthInfo")?.read("eligibleSensors") as? List<*> ?: return emptyList()
            return sensors.filterNotNull().map(::Sensor)
        }

    companion object {
        const val CLASS = "com.android.server.biometrics.AuthSession"

        /** STATE_AUTH_STARTED: sensors running, prompt not yet shown. */
        const val STARTED = 2

        /** STATE_AUTH_STARTED_UI_SHOWING */
        const val SHOWING = 3

        /** STATE_AUTH_PAUSED: face refused, the prompt still shown. */
        const val PAUSED = 4
    }
}

package io.github.axiom_fn.facepass.substance

/**
 * An unlock: what last passed the keyguard, as SystemUI reports it to the trust service. UNREPORTED when the
 * keyguard went with no report: a trust agent such as Smart Lock let it go, or it asked for nothing.
 */
enum class Unlock {
    CREDENTIAL,
    FINGERPRINT,
    FACE,
    UNREPORTED,
    ;

    companion object {
        /** BiometricSourceType, hidden from apps, and so known by its name. */
        const val SOURCE = "android.hardware.biometrics.BiometricSourceType"

        /** The unlock a BiometricSourceType names; null for a biometric FacePass does not weigh. */
        fun of(source: Any?): Unlock? = when ((source as? Enum<*>)?.name) {
            "FINGERPRINT" -> FINGERPRINT
            "FACE" -> FACE
            else -> null
        }
    }
}

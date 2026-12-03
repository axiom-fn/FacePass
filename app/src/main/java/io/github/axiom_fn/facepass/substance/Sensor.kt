package io.github.axiom_fn.facepass.substance

import io.github.axiom_fn.facepass.organon.field
import io.github.axiom_fn.facepass.organon.readInt

/** A sensor: one BiometricSensor of BiometricService, known by its id and its kind. */
@JvmInline
value class Sensor(val raw: Any) {

    val id: Int? get() = runCatching { raw.readInt("id") }.getOrNull()

    val modality: Modality? get() = Modality.of(runCatching { raw.readInt("modality") }.getOrNull())

    val isFace: Boolean get() = modality == Modality.FACE

    val isFingerprint: Boolean get() = modality == Modality.FINGERPRINT

    /**
     * Whether the sensor is prepared and not yet started: its cookie returned, nothing running. Read against
     * BiometricSensor's own constant; null when either cannot be read.
     */
    val isPrepared: Boolean?
        get() = runCatching {
            val prepared = raw.javaClass.field("STATE_COOKIE_RETURNED").getInt(null)
            raw.javaClass.getMethod("getSensorState").invoke(raw) as Int == prepared
        }.getOrNull()
}

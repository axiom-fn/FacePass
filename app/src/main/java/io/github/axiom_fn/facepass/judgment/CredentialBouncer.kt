package io.github.axiom_fn.facepass.judgment

import android.os.SystemClock

/**
 * The credential bouncer: the bouncer opened by a swipe down on the lock screen, where the credential alone is
 * taken. While it is held, face on the keyguard is refused, whatever asks for it (DeferredFace).
 *
 * Held from the swipe until the bouncer is gone. The bouncer reports itself showing a moment after it is asked
 * for, so for that moment it is held whether it shows or not.
 */
object CredentialBouncer {

    /** How long the bouncer may take to show after the swipe. */
    private const val OPENING_MS = 1_000L

    @Volatile private var openedAt = 0L

    fun open() {
        openedAt = SystemClock.elapsedRealtime()
    }

    /** A new touch on the lock screen, with no bouncer over it: whatever was opened is gone. */
    fun close() {
        openedAt = 0L
    }

    /** Whether the bouncer, showing or not as [showing] says, is the one opened for the credential. */
    fun holds(showing: Boolean): Boolean {
        val since = openedAt
        if (since == 0L) return false
        if (showing || SystemClock.elapsedRealtime() - since < OPENING_MS) return true
        openedAt = 0L
        return false
    }
}

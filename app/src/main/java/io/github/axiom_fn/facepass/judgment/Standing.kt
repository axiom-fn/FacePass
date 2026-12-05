package io.github.axiom_fn.facepass.judgment

import android.os.Bundle
import android.os.SystemClock
import io.github.axiom_fn.facepass.substance.Unlock

/**
 * The standing: how the present unlocked span began, the span running from the keyguard's dismissal to its
 * next showing. While the keyguard shows, each unlock reported replaces the last; the one held at the
 * dismissal stands until the keyguard shows again, whatever is proved after it inside an app.
 *
 * A report a moment late, after a dismissal that came with none, is still taken: the trust service may hear
 * of an unlock after the window manager hears of the dismissal. Not known, as while the keyguard shows, or
 * after a hot reload from an instance that kept none: null. A hot reload carries it in plain values, since
 * the next instance's classes are not this one's.
 */
object Standing {

    /** How late a report may come after a dismissal that had none. */
    private const val LATE_MS = 2_000L

    private const val KEY_SHOWN = "keyguard_shown"
    private const val KEY_REPORTED = "reported"
    private const val KEY_UNLOCK = "unlock"
    private const val KEY_DISMISSED_AT = "dismissed_at"

    private var keyguardShown: Boolean? = null
    private var reported = Unlock.UNREPORTED
    private var dismissedAt = 0L

    @Volatile var unlock: Unlock? = null
        private set

    /** The standing in words, for the journal. */
    fun describe(): String = unlock?.let { "unlocked by ${it.name.lowercase()}" } ?: "no unlock known"

    @Synchronized
    fun save(): Bundle = Bundle().apply {
        keyguardShown?.let { putBoolean(KEY_SHOWN, it) }
        putString(KEY_REPORTED, reported.name)
        unlock?.let { putString(KEY_UNLOCK, it.name) }
        putLong(KEY_DISMISSED_AT, dismissedAt)
    }

    @Synchronized
    fun restore(saved: Bundle?) {
        if (saved == null) return
        keyguardShown = if (saved.containsKey(KEY_SHOWN)) saved.getBoolean(KEY_SHOWN) else null
        reported = unlockNamed(saved.getString(KEY_REPORTED)) ?: Unlock.UNREPORTED
        unlock = unlockNamed(saved.getString(KEY_UNLOCK))
        dismissedAt = saved.getLong(KEY_DISMISSED_AT)
    }

    private fun unlockNamed(name: String?): Unlock? = Unlock.entries.firstOrNull { it.name == name }

    /** The keyguard shown or dismissed; true when this changes the standing. */
    @Synchronized
    fun keyguard(shown: Boolean): Boolean {
        val before = keyguardShown
        keyguardShown = shown
        if (shown) {
            if (before == true) return false
            reported = Unlock.UNREPORTED
            unlock = null
            return true
        }
        if (before != true) return false
        unlock = reported
        dismissedAt = SystemClock.elapsedRealtime()
        return true
    }

    /** An unlock reported to the trust service; true when it is taken. */
    @Synchronized
    fun report(proof: Unlock): Boolean = when {
        keyguardShown == true -> {
            reported = proof
            true
        }
        unlock == Unlock.UNREPORTED && SystemClock.elapsedRealtime() - dismissedAt < LATE_MS -> {
            unlock = proof
            true
        }
        else -> false
    }
}

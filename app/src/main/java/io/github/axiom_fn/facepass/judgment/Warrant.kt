package io.github.axiom_fn.facepass.judgment

import android.content.SharedPreferences
import io.github.axiom_fn.facepass.substance.Unlock
import io.github.libxposed.api.XposedModule

/**
 * The warrant: the unlock the user requires of the present unlocked span before an app may use face, judged
 * by WarrantRule. LOOSE takes the lock screen credential or a fingerprint, STRICT the credential alone; OFF
 * requires nothing, as FacePass had it before. A chosen app may be waived, and keeps face however the screen
 * was unlocked. While one is required, face on the keyguard waits for the bouncer (DeferredFace), so the
 * lock screen is left to fingerprint; under STRICT, a swipe down opens the bouncer for the credential alone
 * (DownSwipe). Kept beside the whitelist, in the same remote preferences; unreadable means off.
 */
object Warrant {

    /** A level, stored as its step on the settings slider. */
    enum class Level(val step: Int, val admitted: Set<Unlock>) {
        OFF(0, Unlock.entries.toSet()),
        LOOSE(1, setOf(Unlock.CREDENTIAL, Unlock.FINGERPRINT)),
        STRICT(2, setOf(Unlock.CREDENTIAL)),
        ;

        companion object {
            fun of(step: Int): Level = entries.firstOrNull { it.step == step } ?: OFF
        }
    }

    const val KEY_LEVEL = "warrant_level"
    const val KEY_WAIVED = "warrant_waived_packages"

    @Volatile private var prefs: SharedPreferences? = null

    fun bind(module: XposedModule) {
        prefs = runCatching { module.getRemotePreferences(Whitelist.PREFS_GROUP) }.getOrNull()
    }

    fun level(): Level = Level.of(prefs?.getInt(KEY_LEVEL, Level.OFF.step) ?: Level.OFF.step)

    fun waived(packageName: String?): Boolean =
        packageName != null && prefs?.getStringSet(KEY_WAIVED, null)?.contains(packageName) == true
}

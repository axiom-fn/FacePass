package io.github.axiom_fn.facepass.judgment

import android.content.SharedPreferences
import io.github.libxposed.api.XposedModule

/**
 * Assent: the chosen apps whose face prompt waits for the user's own Continue, whether or not the app
 * asked for it (ContinueStep). Every other chosen app takes the face success itself as assent. Kept beside
 * the whitelist, in the same remote preferences; unreadable means none listed, so face continues by itself.
 */
object Assent {

    const val KEY_PACKAGES = "continue_packages"

    @Volatile private var prefs: SharedPreferences? = null

    fun bind(module: XposedModule) {
        prefs = runCatching { module.getRemotePreferences(Whitelist.PREFS_GROUP) }.getOrNull()
    }

    /** Whether [packageName]'s face prompt waits for Continue. */
    fun awaited(packageName: String?): Boolean =
        packageName != null && prefs?.getStringSet(KEY_PACKAGES, null)?.contains(packageName) == true
}

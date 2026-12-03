package io.github.axiom_fn.facepass.judgment

import android.content.SharedPreferences
import io.github.libxposed.api.XposedModule

/**
 * The Fluid Cloud span: how far, beyond its shortest, the user lets the face hint stretch, in steps from
 * 0 to [MAX]. Kept beside the whitelist, in the same remote preferences; unreadable means the shortest.
 * Fluid Cloud bounds the hint itself, so no step reaches the clock.
 */
object FluidSpan {

    const val KEY = "fluid_span"
    const val MAX = 16

    @Volatile private var prefs: SharedPreferences? = null

    fun bind(module: XposedModule) {
        prefs = runCatching { module.getRemotePreferences(Whitelist.PREFS_GROUP) }.getOrNull()
    }

    fun current(): Int = (prefs?.getInt(KEY, 0) ?: 0).coerceIn(0, MAX)
}

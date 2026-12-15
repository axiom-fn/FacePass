package io.github.axiom_fn.facepass.judgment

import android.content.SharedPreferences
import io.github.libxposed.api.XposedModule

/**
 * The Fluid Cloud span: how far the user lets the face hint stretch, in steps from [MIN] to [MAX]. Kept beside
 * the whitelist, in the same remote preferences; unreadable means the shortest. Below [MIN] the padlock and the
 * face crowd each other, and none would choose it. Fluid Cloud bounds the hint itself, so no step reaches the
 * clock; at the default font size the bound is met at [MAX], and steps beyond it would change nothing. A step
 * kept outside the two, as an older version kept it, is read as the nearer.
 */
object FluidSpan {

    const val KEY = "fluid_span"
    const val MIN = 1
    const val MAX = 6

    @Volatile private var prefs: SharedPreferences? = null

    fun bind(module: XposedModule) {
        prefs = runCatching { module.getRemotePreferences(Whitelist.PREFS_GROUP) }.getOrNull()
    }

    fun current(): Int = (prefs?.getInt(KEY, MIN) ?: MIN).coerceIn(MIN, MAX)
}

package io.github.axiom_fn.facepass.judgment

import android.content.SharedPreferences
import io.github.libxposed.api.XposedModule

/**
 * The key trial: whether the user lets face try requests that bind a Keystore key, an experiment.
 *
 * Off, as FacePass has it, such a request is judged fingerprint only: ColorOS face is a weak biometric, and
 * Keystore accepts only a strong one's token. On, face is offered for it, named with fingerprint when a chosen
 * app makes a key (BoundFace), and its token handed to Keystore as a strong one's (KeyedFace); whether the key
 * opens is for Keystore and the face hardware to decide.
 * Kept beside the whitelist, in the same remote preferences; unreadable means off.
 */
object KeyTrial {

    const val KEY = "key_trial"

    @Volatile private var prefs: SharedPreferences? = null

    fun bind(module: XposedModule) {
        prefs = runCatching { module.getRemotePreferences(Whitelist.PREFS_GROUP) }.getOrNull()
    }

    val on: Boolean get() = prefs?.getBoolean(KEY, false) == true
}

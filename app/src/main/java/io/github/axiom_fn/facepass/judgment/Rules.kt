package io.github.axiom_fn.facepass.judgment

import android.os.SystemClock
import io.github.axiom_fn.facepass.substance.Request
import java.util.concurrent.ConcurrentHashMap

/** Apps the user has not chosen are left alone. */
object WhitelistRule : Rule {
    override fun judge(request: Request): Verdict? =
        if (request.packageName in Whitelist) null else Verdict.Stock
}

/**
 * Face waits on the warrant: when the user requires one, only an unlocked span begun by a warranted unlock
 * lets face in, waived apps aside. On the lock screen, before any unlock, there is no such span: fingerprint.
 */
object WarrantRule : Rule {
    override fun judge(request: Request): Verdict? {
        val level = Warrant.level()
        if (level == Warrant.Level.OFF || Warrant.waived(request.packageName)) return null
        if (Standing.unlock in level.admitted) return null
        return Verdict.FingerprintOnly("${level.name.lowercase()} warrant, ${Standing.describe()}")
    }
}

/** A key-bound request needs a strong biometric, and ColorOS face is not one; unless the user tries it (KeyTrial). */
object KeyBindingRule : Rule {
    override fun judge(request: Request): Verdict? =
        if (request.bindsKey && !KeyTrial.on) Verdict.FingerprintOnly("key-bound") else null
}

/**
 * An app asking again within seconds of a face success could not use it; a time-bound key, usually.
 * Each record serves one judgment. The power key or a screen-off clears them all.
 */
object RetryRule : Rule {

    private const val WINDOW_MS = 5_000L

    private val faceSuccessAt = ConcurrentHashMap<String, Long>()

    fun faceSucceeded(packageName: String) {
        faceSuccessAt[packageName] = SystemClock.elapsedRealtime()
    }

    fun forget() = faceSuccessAt.clear()

    override fun judge(request: Request): Verdict? {
        val at = request.packageName?.let(faceSuccessAt::remove) ?: return null
        val elapsed = SystemClock.elapsedRealtime() - at
        return if (elapsed < WINDOW_MS) Verdict.FingerprintOnly("asked again after ${elapsed} ms") else null
    }
}

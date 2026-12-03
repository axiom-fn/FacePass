package io.github.axiom_fn.facepass.intervention.act

import android.view.WindowManager
import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.field
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Field

/**
 * The clear backdrop: the act that shows every biometric prompt over what lies behind it only lightly
 * dimmed, and never under a black status bar.
 *
 * ColorOS opens the prompt's window with the dim of a dialog, at 60 %; its own way is kept, at [DIM]:
 * the amount is set where ColorOS reads it, for the window and for the animations that bring the dim in
 * and out. The window does not draw behind the status bar, so the system gives the bar an opaque black;
 * it declares that it draws the bars' backgrounds, which, being transparent, leaves the status bar as
 * clear as the screen behind it. All prompts, not only those of chosen apps.
 */
object ClearBackdrop : Act("clear backdrop", Place.SYSTEM_UI) {

    private const val CONTAINER = "com.android.systemui.biometrics.AuthContainerView"

    /** Enough for the prompt to stand out; ColorOS's own is 0.6. */
    private const val DIM = 0.2f

    @Volatile private var dimAmount: Field? = null

    override fun apply(loader: ClassLoader) {
        val container = loader.load(CONTAINER)
        dimAmount = container.field("mBackgroundDimAcount")
        container.declaredConstructors.forEach { hook(it, constructed) }
        val layout = container.onlyMethod("getLayoutParams") { it.returnType == WindowManager.LayoutParams::class.java }
        hook(layout, params)
    }

    private val constructed = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        chain.getThisObject()?.let { container ->
            runCatching { dimAmount?.setFloat(container, DIM) }.onFailure { Journal.error("$name: dim kept", it) }
        }
        result
    }

    private val params = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        (result as? WindowManager.LayoutParams)?.apply {
            dimAmount = DIM
            flags = flags or WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
        }
        result
    }
}

package io.github.axiom_fn.facepass.intervention.act

import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.view.View
import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Constructor
import java.lang.reflect.Method

/**
 * The bare icon: the act that leaves, of the fingerprint icon in a chosen app's prompt, only the red of an
 * error; the grey mark ColorOS draws over the sensor stands for the fingerprint instead.
 *
 * ColorOS's fingerprint animations are drawn in layers: a disc of the theme colour (".primary"), lines meant
 * for it (".onPrimary": the fingerprint, the padlock), green for success and red for error. All but the red
 * are made transparent, so no padlock waits under Continue and no checkmark follows it. While the red shows,
 * the grey mark gives way (SensorMark) and comes back with the fingerprint. Colours are set as ColorOS sets
 * them, by colour filter on the layer's key path, after its own; prompts of other apps are left as drawn.
 */
object BareIcon : Act("bare icon", Place.SYSTEM_UI) {

    private const val BINDER = "com.android.systemui.biometrics.ui.binder.PromptIconViewBinderKt"
    private const val FINGERPRINT_ASSET = "fingerprint_dialogue_"
    private const val TO_ERROR = "_to_error_"  // fingerprint_to_error_lottie, not error_to_*
    private val CLEARED = listOf(".primary", ".onPrimary", ".green200")

    private class Lottie(
        val keyPath: Constructor<*>,
        val callback: Constructor<*>,
        val colorFilter: Any,
        val add: Method,
    )

    @Volatile private var lottie: Lottie? = null

    override fun apply(loader: ClassLoader) {
        val keyPath = loader.load("com.airbnb.lottie.model.KeyPath")
        val callback = loader.load("com.airbnb.lottie.value.LottieValueCallback")
        lottie = Lottie(
            keyPath = keyPath.getConstructor(Array<String>::class.java),
            callback = callback.getConstructor(Any::class.java),
            colorFilter = loader.load("com.airbnb.lottie.LottieProperty").getField("COLOR_FILTER").get(null)!!,
            add = loader.load("com.airbnb.lottie.LottieAnimationView")
                .getMethod("addValueCallback", keyPath, Any::class.java, callback),
        )
        val int = Int::class.javaPrimitiveType
        hook(loader.load(BINDER).onlyMethod("updateAsset") { it.parameterTypes.getOrNull(2) == int }, asset)
    }

    /** updateAsset(iconView, type, asset, animate, loop, modalities): ColorOS has coloured it by now. */
    private val asset = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        val view = chain.getArg(0) as? View
        val asset = chain.getArg(2) as? Int
        if (PromptPanel.ofChosenApp && view != null && asset != null) {
            runCatching { bare(view, asset, animated = chain.getArg(3) == true) }
                .onFailure { Journal.error("$name: icon left as drawn", it) }
        }
        result
    }

    private fun bare(view: View, asset: Int, animated: Boolean) {
        val at = lottie ?: return
        val name = view.resources.getResourceEntryName(asset)
        if (!name.startsWith(FINGERPRINT_ASSET)) return
        // CLEAR turns a layer's colour to nothing: what it fills or strokes is not drawn.
        val nothing = PorterDuffColorFilter(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        CLEARED.forEach { layer ->
            val path = at.keyPath.newInstance(arrayOf("**", layer, "**"))
            at.add.invoke(view, path, at.colorFilter, at.callback.newInstance(nothing))
        }
        // fingerprint_to_error / error_to_* : the red comes in, or goes as something else comes.
        if (animated && TO_ERROR in name) SensorMark.yieldTo(view) else SensorMark.restore()
    }
}

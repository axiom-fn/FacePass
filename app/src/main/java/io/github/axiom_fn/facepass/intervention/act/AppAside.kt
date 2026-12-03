package io.github.axiom_fn.facepass.intervention.act

import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.organon.field
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.libxposed.api.XposedInterface

/**
 * The app aside: the act that keeps the FacePass app out of what Fluid Cloud is told of the app in front.
 *
 * Fluid Cloud hides a Live Update while the app that posted it is in front, and unfolds it into its card
 * when that app is left. The face hint is posted as the FacePass app, but it is the system's hint, not the
 * app's: so the app is never reported as entering or leaving the front, under a name of no app. The hint
 * then shows over the settings screen while its length is dragged, and no card unfolds after.
 */
object AppAside : Act("app aside", Place.SYSTEM_UI) {

    /** The task SystemUI posts to tell the plugin of an app switch; its captured names are Kotlin's. */
    private const val SWITCH =
        "com.oplus.systemui.statusbar.seeding.SeedlingPluginManager\$appSwitchObserver\$1\$onAppSwitch\$1"

    private val FIELDS = listOf("\$exitPkg", "\$resumePkg")

    override fun apply(loader: ClassLoader) {
        val switch = loader.load(SWITCH)
        FIELDS.forEach(switch::field)
        hook(switch.onlyMethod("run"), reported)
    }

    private val reported = XposedInterface.Hooker { chain ->
        chain.getThisObject()?.let { task ->
            val own = moduleInfo.packageName
            FIELDS.forEach { name ->
                val field = task.javaClass.field(name)
                if (field.get(task) == own) field.set(task, "$own.aside")
            }
        }
        chain.proceed()
    }
}

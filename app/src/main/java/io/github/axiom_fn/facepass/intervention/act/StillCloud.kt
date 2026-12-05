package io.github.axiom_fn.facepass.intervention.act

import android.content.pm.ApplicationInfo
import android.service.notification.StatusBarNotification
import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.defines
import io.github.axiom_fn.facepass.organon.field
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.axiom_fn.facepass.organon.read
import io.github.axiom_fn.facepass.substance.FluidHint
import io.github.libxposed.api.XposedInterface
import java.util.Collections
import java.util.WeakHashMap

/**
 * The still cloud: the act that lets a tap or a long press on the face hint in Fluid Cloud do nothing,
 * neither open an app nor unfold the card Fluid Cloud keeps behind it.
 *
 * Fluid Cloud is a plugin SystemUI loads from its own package, with a class loader of its own, so its
 * classes are reached when SystemUI makes that loader. Every action on a capsule comes to the capsules'
 * view model first; a tap or a long press on the face hint goes no further. Swipes, which pass between
 * capsules, are left to it. A tap let through, as when the view model was not reached, asks the
 * notification's view to perform the click, and what it answers decides: false unfolds the card. For the
 * face hint the click is answered as taken, and nothing is done. After a reinstall, which reloads the module
 * while SystemUI runs on, Fluid Cloud is found again in the loaders the last instance had reached.
 */
object StillCloud : Act("still cloud", Place.SYSTEM_UI) {

    private const val FACTORY = "com.android.systemui.shared.plugins.PluginInstance\$PluginFactory"
    private const val PLUGIN_PACKAGE = "com.oplus.systemui.plugins"

    /** The notification's view in Fluid Cloud (ColorOS 17 plugin 17.000.002; the names here are R8's). */
    private const val NOTIFICATION_VIEW = "com.oplus.systemui.livealert.notification.origin.e"

    /** The capsules' view model, whose k(action) takes every action on a capsule. */
    private const val CAPSULES = "com.oplus.systemui.plugins.seedling.capsule.ui.viewmodel.A"

    /** Where the actions on a capsule are defined. */
    private const val CAPSULE_MODEL = "com.oplus.systemui.plugins.seedling.capsule.ui.model"

    /** The tap (a) and the long press (b), each with the key of its capsule in f. */
    private val PRESSES = setOf("$CAPSULE_MODEL.a", "$CAPSULE_MODEL.b")

    private val reached: MutableSet<ClassLoader> =
        Collections.synchronizedSet(Collections.newSetFromMap(WeakHashMap()))

    override fun apply(loader: ClassLoader) {
        val factory = loader.load(FACTORY)
        factory.field("pluginAppInfo")
        hook(factory.onlyMethod("createClassLoader"), loaded)
    }

    private val loaded = XposedInterface.Hooker { chain ->
        val result = chain.proceed()
        val plugin = result as? ClassLoader
        val factory = chain.getThisObject()
        val info = runCatching { factory?.let { it.javaClass.field("pluginAppInfo").get(it) } }.getOrNull()
        if (plugin != null && (info as? ApplicationInfo)?.packageName == PLUGIN_PACKAGE) reach(plugin)
        result
    }

    /** Fluid Cloud was made before this instance, which a reinstall brings in without a restart of SystemUI. */
    override fun resume(loaders: Collection<ClassLoader>) {
        loaders.filter { it.defines(CAPSULES) || it.defines(NOTIFICATION_VIEW) }.forEach(::reach)
    }

    private fun reach(plugin: ClassLoader) {
        if (!reached.add(plugin)) return
        runCatching { actionOf(plugin) }
            .onSuccess { if (hookLate(it, press)) Journal.info("$name: Fluid Cloud capsules reached") }
            .onFailure { Journal.error("$name: Fluid Cloud capsules not reached", it) }
        runCatching { clickOf(plugin) }
            .onSuccess { if (hookLate(it, tap)) Journal.info("$name: Fluid Cloud reached") }
            .onFailure { Journal.error("$name: Fluid Cloud not reached", it) }
    }

    private fun actionOf(plugin: ClassLoader) = plugin.load(CAPSULES).onlyMethod("k") {
        it.parameterTypes.size == 1 && it.parameterTypes[0].isAssignableFrom(plugin.load("$CAPSULE_MODEL.a"))
    }

    /** k(action): a tap or a long press on the face hint is let go. */
    private val press = XposedInterface.Hooker { chain ->
        val action = chain.getArg(0)
        val key = action?.takeIf { it.javaClass.name in PRESSES }?.let { runCatching { it.read("f") }.getOrNull() }
        if (key is String && isFaceHint(chain.getThisObject(), key)) null else chain.proceed()
    }

    /**
     * Whether the capsule under [key] is the face hint: the capsule model so keyed, among those the view model
     * holds in l, names its package in b. Not found there, the key is read as a notification's key.
     */
    private fun isFaceHint(capsules: Any?, key: String): Boolean {
        val owner = moduleInfo.packageName
        val models = runCatching { capsules?.read("l") as? List<*> }.getOrNull().orEmpty()
        val model = models.firstOrNull { runCatching { it?.read("a") }.getOrNull() == key }
        val pkg = model?.let { runCatching { it.read("b") }.getOrNull() }
        return if (pkg is String) pkg == owner else "|$owner|${FluidHint.NOTIFICATION_ID}|" in key
    }

    private fun clickOf(plugin: ClassLoader) = plugin.load(NOTIFICATION_VIEW).onlyMethod("performClick") {
        it.parameterTypes.contentEquals(arrayOf(Map::class.java))
    }

    /** performClick(map): Boolean, true when the click was taken. */
    private val tap = XposedInterface.Hooker { chain ->
        val view = chain.getThisObject()
        val ours = view != null && FluidHint.isShownBy(notificationOf(view), moduleInfo.packageName)
        if (ours) java.lang.Boolean.TRUE else chain.proceed()
    }

    /** The view keeps its notification in a data model of its own; both names are R8's, so it is looked for. */
    private fun notificationOf(view: Any): StatusBarNotification? = runCatching {
        fields(view).forEach { value ->
            if (value is StatusBarNotification) return@runCatching value
            fields(value).filterIsInstance<StatusBarNotification>().firstOrNull()?.let { return@runCatching it }
        }
        null
    }.getOrNull()

    private fun fields(of: Any): Sequence<Any> = of.javaClass.declaredFields.asSequence()
        .filter { !java.lang.reflect.Modifier.isStatic(it.modifiers) && !it.type.isPrimitive }
        .mapNotNull { runCatching { it.isAccessible = true; it.get(of) }.getOrNull() }
}

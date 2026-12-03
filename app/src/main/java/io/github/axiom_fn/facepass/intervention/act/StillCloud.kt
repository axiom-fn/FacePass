package io.github.axiom_fn.facepass.intervention.act

import android.content.pm.ApplicationInfo
import android.service.notification.StatusBarNotification
import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.field
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.axiom_fn.facepass.substance.FluidHint
import io.github.libxposed.api.XposedInterface
import java.util.Collections
import java.util.WeakHashMap

/**
 * The still cloud: the act that lets a tap on the face hint in Fluid Cloud do nothing, neither open an app
 * nor unfold the card Fluid Cloud keeps behind it.
 *
 * Fluid Cloud is a plugin SystemUI loads from its own package, with a class loader of its own, so its
 * classes are reached when SystemUI makes that loader. A tap on a notification in Fluid Cloud asks the
 * notification's view to perform the click; what it answers decides: false unfolds the card. For the face
 * hint the click is answered as taken, and nothing is done.
 */
object StillCloud : Act("still cloud", Place.SYSTEM_UI) {

    private const val FACTORY = "com.android.systemui.shared.plugins.PluginInstance\$PluginFactory"
    private const val PLUGIN_PACKAGE = "com.oplus.systemui.plugins"

    /** The notification's view in Fluid Cloud (ColorOS 17 plugin 17.000.002; the name is R8's). */
    private const val NOTIFICATION_VIEW = "com.oplus.systemui.livealert.notification.origin.e"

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
        if (plugin != null && (info as? ApplicationInfo)?.packageName == PLUGIN_PACKAGE && reached.add(plugin)) {
            runCatching { clickOf(plugin) }
                .onSuccess { if (hookLate(it, tap)) Journal.info("$name: Fluid Cloud reached") }
                .onFailure { Journal.error("$name: Fluid Cloud not reached", it) }
        }
        result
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

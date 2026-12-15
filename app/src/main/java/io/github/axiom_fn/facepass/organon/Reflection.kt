package io.github.axiom_fn.facepass.organon

import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

/* Reflection on classes the module does not own. Fields are looked up the hierarchy: ROMs subclass freely. */

private val fieldCache = ConcurrentHashMap<Pair<Class<*>, String>, Field>()

fun ClassLoader.load(name: String): Class<*> = Class.forName(name, false, this)

/** Whether this loader defines [name] itself, rather than handing it to a parent. */
fun ClassLoader.defines(name: String): Boolean = runCatching { load(name).classLoader === this }.getOrDefault(false)

/** How far the anonymous classes of a service are counted, $1 onwards, in looking for its binder. */
private const val ANONYMOUS_LIMIT = 16

/**
 * The binder of a system service: the class within [service] that implements [stub]. AOSP makes it an
 * anonymous class more often than a nested one; either is found.
 */
fun ClassLoader.binderOf(service: String, stub: String): Class<*> {
    val stubType = load(stub)
    val anonymous = (1..ANONYMOUS_LIMIT).mapNotNull { runCatching { load("$service\$$it") }.getOrNull() }
    return (load(service).declaredClasses.asList() + anonymous).firstOrNull { stubType.isAssignableFrom(it) }
        ?: error("no ${stubType.simpleName} in $service")
}

fun Class<*>.field(name: String): Field = fieldCache.getOrPut(this to name) {
    var type: Class<*>? = this
    while (type != null) {
        type.declaredFields.firstOrNull { it.name == name }?.let {
            it.isAccessible = true
            return@getOrPut it
        }
        type = type.superclass
    }
    throw NoSuchFieldException("$name in $this or its superclasses")
}

fun Class<*>.fieldOrNull(name: String): Field? = runCatching { field(name) }.getOrNull()

/** Declared methods so named, synthetic ones aside. */
fun Class<*>.methodsNamed(name: String): List<Method> =
    declaredMethods.filter { it.name == name && !it.isSynthetic }.onEach { it.isAccessible = true }

/** The one declared method so named that meets [predicate]; none or several is an error. */
fun Class<*>.onlyMethod(name: String, predicate: (Method) -> Boolean = { true }): Method {
    val found = methodsNamed(name).filter(predicate)
    check(found.size == 1) { "expected one $name in $this, found ${found.size}" }
    return found.single()
}

fun Any.read(name: String): Any? = javaClass.field(name).get(this)

fun Any.readInt(name: String): Int = javaClass.field(name).getInt(this)

/** A public method taking nothing, called by name; its class may be hidden, as a lambda's or a Lazy's is. */
fun Any.call(name: String): Any? = javaClass.getMethod(name).apply { isAccessible = true }.invoke(this)

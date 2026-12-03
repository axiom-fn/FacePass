package io.github.axiom_fn.facepass.intervention.act

import io.github.axiom_fn.facepass.intervention.Act
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.judgment.Assent
import io.github.axiom_fn.facepass.judgment.Whitelist
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.load
import io.github.axiom_fn.facepass.organon.onlyMethod
import io.github.libxposed.api.XposedInterface
import java.lang.reflect.Method

/**
 * The continue step: the act that keeps Continue in a chosen app's prompt whenever the user keeps that
 * step for it (Assent), whether or not the app itself asked.
 *
 * The request is marked as asking for confirmation where it enters BiometricService, on system_server's
 * own copy of its PromptInfo, before its eligibility is reckoned; from there on it is the request of an
 * app that asked. Only face is confirmed: fingerprint never asks for it.
 */
object ContinueStep : Act("continue step", Place.SYSTEM_SERVER) {

    private class Layout(val promptInfo: Int, val packageName: Int, val ask: Method)

    @Volatile private var layout: Layout? = null

    override fun apply(loader: ClassLoader) {
        val promptInfo = loader.load("android.hardware.biometrics.PromptInfo")
        val long = Long::class.javaPrimitiveType
        val authenticate = loader.load("com.android.server.biometrics.BiometricService\$BiometricServiceWrapper")
            .onlyMethod("authenticate") { promptInfo in it.parameterTypes && long in it.parameterTypes }
        val types = authenticate.parameterTypes
        layout = Layout(
            promptInfo = types.indexOf(promptInfo),
            packageName = types.indexOf(String::class.java).also { check(it >= 0) { "no package in $authenticate" } },
            ask = promptInfo.getMethod("setConfirmationRequested", Boolean::class.javaPrimitiveType),
        )
        hook(authenticate, admission)
    }

    private val admission = XposedInterface.Hooker { chain ->
        layout?.let { at ->
            val packageName = chain.getArg(at.packageName) as? String
            if (packageName in Whitelist && Assent.awaited(packageName)) {
                runCatching { chain.getArg(at.promptInfo)?.let { at.ask.invoke(it, true) } }
                    .onSuccess { Journal.info("$packageName: Continue asked") }
                    .onFailure { Journal.error("$name: Continue not asked for $packageName", it) }
            }
        }
        chain.proceed()
    }
}

package io.github.axiom_fn.facepass

import android.app.Application
import android.os.Bundle
import io.github.axiom_fn.facepass.intervention.Intervention
import io.github.axiom_fn.facepass.intervention.Place
import io.github.axiom_fn.facepass.intervention.act.AppAside
import io.github.axiom_fn.facepass.intervention.act.BareIcon
import io.github.axiom_fn.facepass.intervention.act.BoundFace
import io.github.axiom_fn.facepass.intervention.act.CameraTakeover
import io.github.axiom_fn.facepass.intervention.act.ClearBackdrop
import io.github.axiom_fn.facepass.intervention.act.ContinueStep
import io.github.axiom_fn.facepass.intervention.act.DeferredFace
import io.github.axiom_fn.facepass.intervention.act.DownSwipe
import io.github.axiom_fn.facepass.intervention.act.EarlySuccess
import io.github.axiom_fn.facepass.intervention.act.FaceGate
import io.github.axiom_fn.facepass.intervention.act.FaceHint
import io.github.axiom_fn.facepass.intervention.act.FingerprintFallback
import io.github.axiom_fn.facepass.intervention.act.ForegroundRecognition
import io.github.axiom_fn.facepass.intervention.act.KeyedFace
import io.github.axiom_fn.facepass.intervention.act.LegacyBridge
import io.github.axiom_fn.facepass.intervention.act.PromptPanel
import io.github.axiom_fn.facepass.intervention.act.QuietHint
import io.github.axiom_fn.facepass.intervention.act.SensorMark
import io.github.axiom_fn.facepass.intervention.act.StillCloud
import io.github.axiom_fn.facepass.intervention.act.UnlistedHint
import io.github.axiom_fn.facepass.intervention.witness.OutcomeWitness
import io.github.axiom_fn.facepass.intervention.witness.PowerKeyWitness
import io.github.axiom_fn.facepass.intervention.witness.QueryWitness
import io.github.axiom_fn.facepass.intervention.witness.RequestIntake
import io.github.axiom_fn.facepass.intervention.witness.UnlockWitness
import io.github.axiom_fn.facepass.judgment.Assent
import io.github.axiom_fn.facepass.judgment.FluidSpan
import io.github.axiom_fn.facepass.judgment.KeyTrial
import io.github.axiom_fn.facepass.judgment.Standing
import io.github.axiom_fn.facepass.judgment.Warrant
import io.github.axiom_fn.facepass.judgment.Whitelist
import io.github.axiom_fn.facepass.organon.Journal
import io.github.axiom_fn.facepass.organon.defines
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface

/** FacePass: ColorOS face for chosen apps through BiometricPrompt. It works in system processes only. */
class FacePassModule : XposedModule() {

    private val interventions: List<Intervention> = listOf(
        RequestIntake, OutcomeWitness, PowerKeyWitness, QueryWitness, UnlockWitness,
        ForegroundRecognition, FaceGate, CameraTakeover, FaceHint, EarlySuccess, LegacyBridge,
        FingerprintFallback, KeyedFace, BoundFace, ContinueStep,
        PromptPanel, BareIcon, SensorMark, QuietHint, UnlistedHint, StillCloud, AppAside, ClearBackdrop,
        DeferredFace, DownSwipe,
    )

    override fun onSystemServerStarting(param: XposedModuleInterface.SystemServerStartingParam) {
        install(Place.SYSTEM_SERVER, param.classLoader)
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        if (param.packageName == Place.SYSTEM_UI.process && param.isFirstPackage) {
            install(Place.SYSTEM_UI, param.classLoader)
        }
    }

    /** What this instance knows and the next cannot learn again goes with the reload: the standing. */
    override fun onHotReloading(param: XposedModuleInterface.HotReloadingParam): Boolean {
        param.setSavedInstanceState(Standing.save())
        return true
    }

    /**
     * All old hooks go, then everything is installed again from this instance, in the loader that defines
     * the process's own classes. The loaders the old hooks lay in are handed on, for what was reached late.
     */
    override fun onHotReloaded(param: XposedModuleInterface.HotReloadedParam) {
        Standing.restore(param.savedInstanceState as? Bundle)
        val loaders = param.oldHookHandles
            .mapNotNull { runCatching { it.executable.declaringClass.classLoader }.getOrNull() }
            .distinct()
        param.oldHookHandles.forEach { runCatching { it.unhook() } }
        val inSystemUi = Application.getProcessName() == Place.SYSTEM_UI.process
        val place = if (inSystemUi) Place.SYSTEM_UI else Place.SYSTEM_SERVER
        val loader = loaders.firstOrNull { it.defines(place.anchor) }
            ?: loaders.firstOrNull()
            ?: Thread.currentThread().contextClassLoader
            ?: return
        install(place, loader)
        interventions.filter { it.place == place }.forEach { it.resume(loaders) }
    }

    private fun install(place: Place, loader: ClassLoader) {
        Journal.bind(this)
        Whitelist.bind(this)
        Assent.bind(this)
        FluidSpan.bind(this)
        KeyTrial.bind(this)
        Warrant.bind(this)
        interventions.filter { it.place == place }.forEach { it.install(this, loader) }
    }
}

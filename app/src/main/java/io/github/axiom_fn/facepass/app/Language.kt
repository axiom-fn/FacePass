package io.github.axiom_fn.facepass.app

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList

/**
 * The language: the one the settings screen speaks, kept by Android as the app's own and applied by it,
 * the screen being made again. None chosen, the app follows the system.
 */
object Language {

    /** The languages offered, each under its own name; the resources hold the same three. */
    val OFFERED = listOf("zh-Hans" to "简体中文", "zh-Hant" to "繁體中文", "en" to "English")

    /** 0 for the system's, else 1 + the place of the app's own language in [OFFERED]. */
    fun chosen(context: Context): Int {
        val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
        if (locales.isEmpty) return 0
        val tag = locales[0].toLanguageTag()
        val place = OFFERED.indexOfFirst { tag.startsWith(it.first) }
        return if (place < 0) 0 else place + 1
    }

    fun choose(context: Context, index: Int) {
        context.getSystemService(LocaleManager::class.java).applicationLocales =
            if (index == 0) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(OFFERED[index - 1].first)
    }
}

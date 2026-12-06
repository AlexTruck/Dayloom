package com.alextruck.dayloom.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LanguageManager {
    private const val PREF_NAME = "dayloom_lang_prefs"
    private const val KEY_LAST_ROUTE = "last_route"
    const val HOME_ROUTE = "home"

    /**
     * Switches the app language. AppCompat recreates running activities itself;
     * we remember [returnRoute] so navigation lands back on the same screen.
     */
    fun setLanguage(context: Context, languageTag: String, returnRoute: String) {
        saveLastRoute(context, returnRoute)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageTag))
    }

    fun saveLastRoute(context: Context, route: String) {
        prefs(context).edit().putString(KEY_LAST_ROUTE, route).apply()
    }

    fun consumeLastRoute(context: Context): String {
        val prefs = prefs(context)
        val route = prefs.getString(KEY_LAST_ROUTE, HOME_ROUTE) ?: HOME_ROUTE
        prefs.edit().remove(KEY_LAST_ROUTE).apply()
        return route
    }

    /**
     * Resources in the language selected in the app. Needed for non-UI code (e.g. ViewModels)
     * because on API < 33 the application context does not follow the per-app locale.
     */
    fun localizedResources(context: Context): Resources {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (appLocales.isEmpty) return context.resources
        val config = Configuration(context.resources.configuration)
        config.setLocales(LocaleList.forLanguageTags(appLocales.toLanguageTags()))
        return context.createConfigurationContext(config).resources
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
}

/** Resolves localized strings outside of Compose; abstracted for unit testing. */
fun interface StringProvider {
    fun get(@StringRes id: Int, vararg args: Any): String
}

class AndroidStringProvider(private val context: Context) : StringProvider {
    override fun get(id: Int, vararg args: Any): String =
        LanguageManager.localizedResources(context).getString(id, *args)
}

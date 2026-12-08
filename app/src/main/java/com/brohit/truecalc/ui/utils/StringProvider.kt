package com.brohit.truecalc.ui.utils

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves string resources for ViewModels, which build result labels and share text outside
 * composition. Always uses the language chosen in the app (see [AppLanguage]), whatever
 * context the ViewModel was created with.
 */
@Singleton
class StringProvider @Inject constructor(
    @ApplicationContext private val appContext: Context,
) {
    fun get(@StringRes id: Int, vararg args: Any): String = localized().let { if (args.isEmpty()) it.getString(id) else it.getString(id, *args) }

    fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String =
        localized().resources.getQuantityString(id, count, *args)

    /** The app's current locale, for formatting dates and names. */
    fun locale(): Locale = AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault()

    private fun localized(): Context {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return appContext
        val locale: Locale = locales[0] ?: return appContext
        val config = Configuration(appContext.resources.configuration)
        config.setLocales(LocaleList(locale))
        return appContext.createConfigurationContext(config)
    }
}

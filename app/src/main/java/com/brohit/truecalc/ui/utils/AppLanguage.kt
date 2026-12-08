package com.brohit.truecalc.ui.utils

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * The app's language: follow the system, or force English or Hindi.
 *
 * Applied with [AppCompatDelegate.setApplicationLocales], which hands the choice to the system on
 * Android 13+ (so it also shows in system Settings > Languages > App languages) and persists it
 * itself on older versions via `AppLocalesMetadataHolderService` (see the manifest). Nothing is
 * stored in DataStore, so the two can never disagree.
 */
enum class AppLanguage(val tag: String) {
    System(""),
    English("en"),
    Hindi("hi");

    companion object {
        /** The language currently in effect for the app. */
        fun current(): AppLanguage {
            val locales = AppCompatDelegate.getApplicationLocales()
            if (locales.isEmpty) return System
            val language = locales[0]?.language
            return entries.firstOrNull { it != System && it.tag == language } ?: System
        }

        /** Switches the app language; the activity is recreated to apply it. */
        fun apply(language: AppLanguage) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        }
    }
}

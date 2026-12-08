package com.brohit.truecalc.domain

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Remembers in DataStore that the first-open language picker has been offered. */
@Singleton
class LanguagePromptTracker @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val shownKey = booleanPreferencesKey("language_prompt_shown")

    suspend fun shouldShow(launchedViaLink: Boolean): Boolean =
        LanguagePromptPolicy.shouldShow(
            alreadyShown = dataStore.data.first()[shownKey] == true,
            launchedViaLink = launchedViaLink,
        )

    /** Call before applying a language: that recreates the activity, and it must not ask again. */
    suspend fun markShown() {
        dataStore.edit { it[shownKey] = true }
    }
}

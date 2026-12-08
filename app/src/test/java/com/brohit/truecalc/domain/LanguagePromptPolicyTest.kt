package com.brohit.truecalc.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguagePromptPolicyTest {
    @Test
    fun firstNormalLaunch_shows() {
        assertTrue(LanguagePromptPolicy.shouldShow(alreadyShown = false, launchedViaLink = false))
    }

    @Test
    fun afterShown_neverShowsAgain() {
        assertFalse(LanguagePromptPolicy.shouldShow(alreadyShown = true, launchedViaLink = false))
        assertFalse(LanguagePromptPolicy.shouldShow(alreadyShown = true, launchedViaLink = true))
    }

    @Test
    fun linkLaunch_skipsWithoutUsingTheChance() {
        assertFalse(LanguagePromptPolicy.shouldShow(alreadyShown = false, launchedViaLink = true))
        // The next normal launch still shows it.
        assertTrue(LanguagePromptPolicy.shouldShow(alreadyShown = false, launchedViaLink = false))
    }
}

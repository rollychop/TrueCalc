package com.brohit.truecalc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class ReviewPromptPolicyTest {
    private val day = 24L * 60 * 60 * 1000
    private val t0 = 20_000L * day + 3_600_000
    private val utc = ZoneOffset.UTC

    private fun calc(s: ReviewPromptState, at: Long) = ReviewPromptPolicy.onCalculationCompleted(s, at, utc)

    private fun eligible(): ReviewPromptState {
        var s = ReviewPromptState(sessions = 2)
        s = calc(s, t0)
        s = calc(s, t0 + 1000)
        s = calc(s, t0 + day)
        return s
    }

    @Test
    fun `eligible after three calculations on two days in second session`() {
        assertTrue(ReviewPromptPolicy.shouldPrompt(eligible(), t0 + day))
    }

    @Test
    fun `never in first session`() {
        assertFalse(ReviewPromptPolicy.shouldPrompt(eligible().copy(sessions = 1), t0 + day))
    }

    @Test
    fun `needs three calculations`() {
        var s = ReviewPromptState(sessions = 2)
        s = calc(s, t0)
        s = calc(s, t0 + day)
        assertFalse(ReviewPromptPolicy.shouldPrompt(s, t0 + day))
    }

    @Test
    fun `needs two separate days`() {
        var s = ReviewPromptState(sessions = 2)
        repeat(5) { s = calc(s, t0 + it * 1000L) }
        assertEquals(1, s.activeDays)
        assertFalse(ReviewPromptPolicy.shouldPrompt(s, t0 + 10_000))
    }

    @Test
    fun `at most once per 30 days`() {
        val shown = ReviewPromptPolicy.onPromptShown(eligible(), t0 + day)
        assertFalse(ReviewPromptPolicy.shouldPrompt(shown, t0 + day + 29 * day))
        assertTrue(ReviewPromptPolicy.shouldPrompt(shown, t0 + day + 30 * day))
    }

    @Test
    fun `session counter increments`() {
        assertEquals(1, ReviewPromptPolicy.onSessionStart(ReviewPromptState()).sessions)
    }
}

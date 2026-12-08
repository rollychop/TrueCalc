package com.brohit.truecalc.domain

import java.time.Instant
import java.time.ZoneId

/** Persisted counters behind the in-app review prompt. */
data class ReviewPromptState(
    val sessions: Int = 0,
    val completedCalculations: Int = 0,
    /** Distinct local calendar days on which a calculation completed. */
    val activeDays: Int = 0,
    val lastActiveEpochDay: Long = -1,
    /** Millis of the last time the review flow was launched; 0 = never. */
    val lastPromptMillis: Long = 0,
)

/**
 * Decides when to ask for a Play review: after [MIN_CALCULATIONS] completed calculations on at
 * least [MIN_ACTIVE_DAYS] separate days, never in the first session, and at most once per
 * [MIN_PROMPT_GAP_MILLIS]. Pure, so it is unit-testable without Android.
 */
object ReviewPromptPolicy {
    const val MIN_CALCULATIONS = 3
    const val MIN_ACTIVE_DAYS = 2
    const val MIN_SESSIONS = 2
    const val MIN_PROMPT_GAP_MILLIS = 30L * 24 * 60 * 60 * 1000

    fun onSessionStart(s: ReviewPromptState) = s.copy(sessions = s.sessions + 1)

    fun onCalculationCompleted(
        s: ReviewPromptState,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): ReviewPromptState {
        val day = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().toEpochDay()
        return s.copy(
            completedCalculations = s.completedCalculations + 1,
            activeDays = if (day != s.lastActiveEpochDay) s.activeDays + 1 else s.activeDays,
            lastActiveEpochDay = day,
        )
    }

    fun onPromptShown(s: ReviewPromptState, nowMillis: Long) = s.copy(lastPromptMillis = nowMillis)

    fun shouldPrompt(s: ReviewPromptState, nowMillis: Long): Boolean =
        s.sessions >= MIN_SESSIONS &&
            s.completedCalculations >= MIN_CALCULATIONS &&
            s.activeDays >= MIN_ACTIVE_DAYS &&
            (s.lastPromptMillis == 0L || nowMillis - s.lastPromptMillis >= MIN_PROMPT_GAP_MILLIS)
}

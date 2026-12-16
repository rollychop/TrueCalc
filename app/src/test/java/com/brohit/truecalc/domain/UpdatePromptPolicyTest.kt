package com.brohit.truecalc.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePromptPolicyTest {

    private val declinedAt = 1_700_000_000_000L

    @Test
    fun neverDeclined_isNotSnoozed() {
        assertFalse(UpdatePromptPolicy.isSnoozed(0L, declinedAt))
    }

    @Test
    fun withinAWeekOfDeclining_isSnoozed() {
        assertTrue(UpdatePromptPolicy.isSnoozed(declinedAt, declinedAt))
        assertTrue(UpdatePromptPolicy.isSnoozed(declinedAt, declinedAt + UpdatePromptPolicy.SNOOZE_MS - 1))
    }

    @Test
    fun afterAWeek_asksAgain() {
        assertFalse(UpdatePromptPolicy.isSnoozed(declinedAt, declinedAt + UpdatePromptPolicy.SNOOZE_MS))
    }

    @Test
    fun clockSetBack_isNotSnoozed() {
        assertFalse(UpdatePromptPolicy.isSnoozed(declinedAt, declinedAt - 1))
    }
}

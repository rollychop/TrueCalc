package com.brohit.truecalc.domain

/** When the Play update prompt may be shown again (#19). Pure, so it can be unit tested. */
object UpdatePromptPolicy {

    /** After "No thanks" on the update prompt, wait this long before asking again. */
    const val SNOOZE_MS = 7L * 24 * 60 * 60 * 1000

    /**
     * True within [SNOOZE_MS] of [declinedAt] (0 = never declined). A clock set back before the
     * decline doesn't snooze, so a wrong clock can't hide updates for good.
     */
    fun isSnoozed(declinedAt: Long, now: Long): Boolean {
        if (declinedAt <= 0L) return false
        val elapsed = now - declinedAt
        return elapsed in 0 until SNOOZE_MS
    }
}

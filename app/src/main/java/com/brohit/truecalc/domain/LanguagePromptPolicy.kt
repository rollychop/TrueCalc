package com.brohit.truecalc.domain

/** When the first-open language picker is offered. Pure, so it can be unit tested. */
object LanguagePromptPolicy {
    /**
     * Show the picker once. A launch through a shared link or the Search shortcut skips it
     * without using up the one chance, so it appears on the next normal launch.
     */
    fun shouldShow(alreadyShown: Boolean, launchedViaLink: Boolean): Boolean =
        !alreadyShown && !launchedViaLink
}

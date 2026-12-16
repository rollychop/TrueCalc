package com.brohit.truecalc.domain

interface AppAnalytics {

    fun logAppOpen()
    fun logScreenView(screenName: String)

    /**
     * An "Ask" search was submitted or answered. Logs only whether it was understood and which
     * tool answered it, never the query text.
     */
    fun logAsk(answered: Boolean, toolId: String?)

    /** Turns usage statistics on or off; Firebase remembers the choice across launches. */
    fun setCollectionEnabled(enabled: Boolean)
}

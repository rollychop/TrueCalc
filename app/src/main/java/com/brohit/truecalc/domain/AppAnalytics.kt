package com.brohit.truecalc.domain

interface AppAnalytics {

    fun logAppOpen()
    fun logScreenView(screenName: String)

    /**
     * An "Ask" search was submitted or answered. Logs only whether it was understood and which
     * tool answered it, never the query text.
     */
    fun logAsk(answered: Boolean, toolId: String?)
}
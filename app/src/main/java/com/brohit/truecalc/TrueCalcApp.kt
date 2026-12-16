package com.brohit.truecalc

import android.app.Application
import com.brohit.truecalc.domain.UsageStatsSync
import com.brohit.truecalc.ui.utils.NotificationHelper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TrueCalcApp : Application() {

    @Inject lateinit var usageStatsSync: UsageStatsSync

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createOfferNotificationChannel(this)
        // Apply the saved "Share usage stats" choice to Firebase at every launch (#18).
        usageStatsSync.start()
    }


}
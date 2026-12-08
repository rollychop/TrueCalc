package com.brohit.truecalc.ui.utils

import com.brohit.truecalc.R
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.net.toUri
import com.brohit.truecalc.BuildConfig

enum class MoreIcon(@StringRes val labelRes: Int) {
    Rate(R.string.more_icon_rate),
    Share(R.string.more_icon_share),
    Update(R.string.more_icon_update)
}


fun MoreIcon.toIntent(context: Context): Intent {
    // The GitHub build has its own package id, so store links always use the Play package.
    val packageName = BuildConfig.PLAY_PACKAGE
    return when (this) {
        MoreIcon.Rate -> Intent(Intent.ACTION_VIEW).apply {
            data = "market://details?id=$packageName".toUri()
        }

        MoreIcon.Share -> Intent(Intent.ACTION_SEND).run {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                context.getString(R.string.share_app_text, "https://play.google.com/store/apps/details?id=$packageName")
            )
            return@run Intent.createChooser(this, context.getString(R.string.share_via))
        }

        MoreIcon.Update -> Intent(Intent.ACTION_VIEW).apply {
            data = if (BuildConfig.IS_PLAY_BUILD) "market://details?id=$packageName".toUri()
            else BuildConfig.RELEASES_URL.toUri()
        }
    }
}

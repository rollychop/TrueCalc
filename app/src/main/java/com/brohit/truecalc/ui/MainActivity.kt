package com.brohit.truecalc.ui

import com.brohit.truecalc.R
import android.app.Activity
import android.content.Intent
import android.content.IntentSender
import android.os.Bundle
import com.brohit.truecalc.ui.navigation.toRoute
import com.brohit.truecalc.ui.navigation.ExternalRoutes
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.core.ToolLink
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatDelegate
import kotlinx.coroutines.flow.filterNotNull
import com.brohit.truecalc.ui.utils.NightMode
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.brohit.truecalc.BuildConfig
import com.brohit.truecalc.ui.utils.showSnackBar
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.common.IntentSenderForResultStarter
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.brohit.truecalc.domain.ReviewPromptTracker
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"
        const val UPDATE_REQUEST_CODE = 101

        /** After "No thanks" on the update prompt, wait this long before asking again (#19). */
        private const val UPDATE_PROMPT_SNOOZE_MS = 7L * 24 * 60 * 60 * 1000
        private const val UPDATE_PREFS = "app_update"
        private const val KEY_DECLINED_AT = "declined_at"
    }

    private lateinit var appUpdateManager: AppUpdateManager
    private val mainViewModel: MainViewModel by viewModels()

    @Inject
    lateinit var reviewPromptTracker: ReviewPromptTracker

    /** Root view for Material snackbars; always available once the activity has a window. */
    private val rootView: View
        get() = findViewById(android.R.id.content)

    private val updateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            Toast.makeText(this, R.string.update_downloading, Toast.LENGTH_SHORT).show()
        } else {
            // Declined (or dismissed): don't ask again for a while.
            getSharedPreferences(UPDATE_PREFS, MODE_PRIVATE).edit()
                .putLong(KEY_DECLINED_AT, System.currentTimeMillis())
                .apply()
        }
    }


    private val updateResultStarter =
        IntentSenderForResultStarter { intent, _, fillInIntent, flagsMask, flagsValues, _, _ ->
            val request = IntentSenderRequest.Builder(intent)
                .setFillInIntent(fillInIntent)
                .setFlags(flagsValues, flagsMask)
                .build()

            updateLauncher.launch(request)
        }

    private val appUpdateListener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) {
            notifyUpdateDownloaded()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply the saved theme to the window before it is created, so no wrong-theme frame shows.
        AppCompatDelegate.setDefaultNightMode(NightMode.cached(this))
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Hold the splash until the theme setting is known (no flash of the wrong theme).
        splash.setKeepOnScreenCondition { mainViewModel.themeMode.value == null }
        lifecycleScope.launch {
            mainViewModel.themeMode.filterNotNull().collect { mode ->
                NightMode.save(this@MainActivity, mode)
                // No-op when it already matches, so this never causes a recreate loop.
                AppCompatDelegate.setDefaultNightMode(NightMode.toDelegate(mode))
            }
        }
        // TrueCalcTheme re-applies the bar style once the app theme setting is known.
        enableEdgeToEdge()

        appUpdateManager = AppUpdateManagerFactory.create(this)
        appUpdateManager.registerListener(appUpdateListener)
        // Shared links and the Search shortcut skip the one-time language picker.
        val launchedViaLink = intent?.action == Intent.ACTION_VIEW || intent?.action == ACTION_SEARCH
        if (savedInstanceState == null) handleViewIntent(intent)
        setContent {
            MainAppScreen(launchedViaLink = launchedViaLink)
        }
        // Only on a fresh launch: not again on rotation, language or theme changes (#19).
        if (savedInstanceState == null) checkForAppUpdate()
        setUpReviewPrompt(isNewSession = savedInstanceState == null)
        // No notification prompt at launch: users allow notifications from Settings.
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleViewIntent(intent)
    }

    /** Launcher "Search" shortcut (res/xml/shortcuts.xml, per flavor). */
    private val ACTION_SEARCH = "com.brohit.truecalc.action.SEARCH"

    /** Opens a shared tool link (https://truecalc.klabs.in/t/...) on its tool with the inputs filled. */
    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action == ACTION_SEARCH) {
            ExternalRoutes.open(Route.SearchScreen)
            return
        }
        if (intent?.action != Intent.ACTION_VIEW) return
        val link = intent.dataString ?: return
        val route = ToolLink.parse(link)?.toRoute() ?: return
        ExternalRoutes.open(route)
    }

    override fun onResume() {
        super.onResume()
        if (!BuildConfig.IS_PLAY_BUILD) return
        appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                notifyUpdateDownloaded()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        appUpdateManager.unregisterListener(appUpdateListener)
    }

    private fun checkForAppUpdate() {
        // Play in-app updates only work for installs from Google Play.
        if (!BuildConfig.IS_PLAY_BUILD) return
        val appUpdateInfoTask = appUpdateManager.appUpdateInfo
        appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                && !isUpdatePromptSnoozed()
            ) {
                try {
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        updateResultStarter,
                        AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build(),
                        UPDATE_REQUEST_CODE
                    )
                } catch (exception: IntentSender.SendIntentException) {
                    Log.d(TAG, "checkForAppUpdate: ", exception)
                }
            } else if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                notifyUpdateDownloaded()
            }
        }
    }

    /** True within [UPDATE_PROMPT_SNOOZE_MS] of the user declining the update prompt. */
    private fun isUpdatePromptSnoozed(): Boolean {
        val declinedAt = getSharedPreferences(UPDATE_PREFS, MODE_PRIVATE).getLong(KEY_DECLINED_AT, 0L)
        val elapsed = System.currentTimeMillis() - declinedAt
        return declinedAt > 0L && elapsed in 0 until UPDATE_PROMPT_SNOOZE_MS
    }

    /** Counts sessions and launches the Play review flow when [ReviewPromptTracker] says it is due. */
    private fun setUpReviewPrompt(isNewSession: Boolean) {
        if (!BuildConfig.IS_PLAY_BUILD) return // the flow only exists for Google Play installs
        if (isNewSession) lifecycleScope.launch { reviewPromptTracker.sessionStarted() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                reviewPromptTracker.requests.collect {
                    runCatching {
                        val manager = ReviewManagerFactory.create(this@MainActivity)
                        val info = manager.requestReview()
                        reviewPromptTracker.promptLaunched()
                        manager.launchReview(this@MainActivity, info)
                    }.onFailure { Log.d(TAG, "review flow unavailable", it) }
                }
            }
        }
    }

    private fun notifyUpdateDownloaded() {
        if (isFinishing || isDestroyed) return
        rootView.showSnackBar(
            message = getString(R.string.update_downloaded),
            actionLabel = getString(R.string.update_restart),
            onAction = {
                appUpdateManager.completeUpdate()
            }
        )
    }


}



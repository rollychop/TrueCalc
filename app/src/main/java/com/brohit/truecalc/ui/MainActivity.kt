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
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"
        const val UPDATE_REQUEST_CODE = 101
    }

    private lateinit var appUpdateManager: AppUpdateManager

    /** Root view for Material snackbars; always available once the activity has a window. */
    private val rootView: View
        get() = findViewById(android.R.id.content)

    private val updateLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            Toast.makeText(this, R.string.update_downloading, Toast.LENGTH_SHORT).show()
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
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // TrueCalcTheme re-applies the bar style once the app theme setting is known.
        enableEdgeToEdge()

        appUpdateManager = AppUpdateManagerFactory.create(this)
        appUpdateManager.registerListener(appUpdateListener)
        if (savedInstanceState == null) handleViewIntent(intent)
        setContent {
            MainAppScreen()
        }
        checkForAppUpdate()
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



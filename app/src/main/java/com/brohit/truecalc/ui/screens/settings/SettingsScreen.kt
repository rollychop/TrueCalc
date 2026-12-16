package com.brohit.truecalc.ui.screens.settings

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.BuildConfig
import com.brohit.truecalc.common.Constant
import com.brohit.truecalc.domain.ThemeMode
import com.brohit.truecalc.ui.components.ConfirmationDialog
import com.brohit.truecalc.ui.components.SettingsClickableItem
import com.brohit.truecalc.ui.components.SettingsGroup
import com.brohit.truecalc.ui.components.SettingsInfoItem
import com.brohit.truecalc.ui.components.SettingsSegmentedItem
import com.brohit.truecalc.ui.components.SettingsSwitchItem
import com.brohit.truecalc.ui.components.kit.TcDivider
import com.brohit.truecalc.ui.components.kit.TcTopBar
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.utils.AppLanguage
import com.brohit.truecalc.ui.utils.NotificationHelper
import com.brohit.truecalc.ui.utils.openUrl
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val isDynamicColorEnabled by viewModel.isDynamicColorEnabled.collectAsStateWithLifecycle()
    val isUsageStatsEnabled by viewModel.isUsageStatsEnabled.collectAsStateWithLifecycle()

    var language by remember { mutableStateOf(AppLanguage.current()) }
    var showClearFavoritesDialog by rememberSaveable { mutableStateOf(false) }
    var showClearHistoryDialog by rememberSaveable { mutableStateOf(false) }
    var notificationsAllowed by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // The user may change notification access in system settings and come back.
    LifecycleResumeEffect(Unit) {
        notificationsAllowed = NotificationHelper.hasNotificationPermission(context)
        onPauseOrDispose { }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = granted
        if (!granted) {
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = resources.getString(R.string.notifications_off_snack),
                    actionLabel = resources.getString(R.string.nav_settings),
                )
                if (result == SnackbarResult.ActionPerformed) context.openNotificationSettings()
            }
        }
    }

    LaunchedEffect(viewModel.events) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is SettingsEvent.DataCleared -> snackbarHostState.showSnackbar(resources.getString(event.messageRes))
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = { TcTopBar(title = stringResource(R.string.settings_title)) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            SettingsGroup(title = stringResource(R.string.settings_appearance)) {
                SettingsSegmentedItem(
                    title = stringResource(R.string.settings_theme),
                    options = ThemeMode.entries,
                    selected = themeMode,
                    onSelect = { viewModel.setThemeMode(it) },
                    label = { it.label(context) },
                )
                TcDivider()
                SettingsSegmentedItem(
                    title = stringResource(R.string.settings_language),
                    options = AppLanguage.entries,
                    selected = language,
                    onSelect = {
                        language = it
                        AppLanguage.apply(it)
                    },
                    label = { it.label(context) },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    TcDivider()
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_wallpaper_colours),
                        subtitle = stringResource(R.string.settings_wallpaper_colours_sub),
                        checked = isDynamicColorEnabled,
                        onCheckedChange = { viewModel.setDynamicColorEnabled(it) }
                    )
                }
            }

            SettingsGroup(title = stringResource(R.string.settings_notifications)) {
                SettingsClickableItem(
                    title = stringResource(R.string.settings_notifications),
                    subtitle = if (notificationsAllowed) stringResource(R.string.notifications_on) else stringResource(R.string.notifications_off_tap),
                    onClickLabel = if (notificationsAllowed) stringResource(R.string.notifications_open_settings) else stringResource(R.string.notifications_allow),
                    onClick = {
                        if (!notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.openNotificationSettings()
                        }
                    },
                )
            }

            SettingsGroup(title = stringResource(R.string.settings_data)) {
                SettingsSwitchItem(
                    title = stringResource(R.string.settings_usage_stats),
                    subtitle = stringResource(R.string.settings_usage_stats_sub),
                    checked = isUsageStatsEnabled,
                    onCheckedChange = { viewModel.setUsageStatsEnabled(it) }
                )
                TcDivider()
                SettingsClickableItem(
                    title = stringResource(R.string.settings_clear_pinned),
                    subtitle = stringResource(R.string.settings_clear_pinned_sub),
                    onClick = { showClearFavoritesDialog = true }
                )
                TcDivider()
                SettingsClickableItem(
                    title = stringResource(R.string.settings_clear_history),
                    subtitle = stringResource(R.string.settings_clear_history_sub),
                    onClick = { showClearHistoryDialog = true }
                )
            }

            SettingsGroup(title = stringResource(R.string.settings_about)) {
                SettingsInfoItem(
                    title = stringResource(R.string.settings_version),
                    value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                )
                TcDivider()
                SettingsClickableItem(
                    title = stringResource(R.string.settings_privacy),
                    subtitle = stringResource(R.string.settings_privacy_sub),
                    onClick = { context.openUrl(Constant.PRIVACY_POLICY_URL) }
                )
                TcDivider()
                SettingsClickableItem(
                    title = stringResource(R.string.settings_source),
                    subtitle = stringResource(R.string.settings_source_sub),
                    onClick = { context.openUrl(Constant.SOURCE_CODE_URL) }
                )
                TcDivider()
                SettingsClickableItem(
                    title = stringResource(R.string.settings_developer),
                    subtitle = stringResource(R.string.settings_developer_sub),
                    onClick = { context.openUrl(Constant.DEVELOPER_URL) }
                )
            }

            Text(
                text = stringResource(R.string.settings_local_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.xs, vertical = Spacing.s),
            )
        }
    }

    ConfirmationDialog(
        show = showClearFavoritesDialog,
        onDismissRequest = { showClearFavoritesDialog = false },
        onConfirm = {
            viewModel.clearFavorites()
            showClearFavoritesDialog = false
        },
        title = stringResource(R.string.settings_clear_pinned_q),
        text = stringResource(R.string.settings_clear_pinned_msg),
        confirmText = stringResource(R.string.action_clear)
    )

    ConfirmationDialog(
        show = showClearHistoryDialog,
        onDismissRequest = { showClearHistoryDialog = false },
        onConfirm = {
            viewModel.clearHistory()
            showClearHistoryDialog = false
        },
        title = stringResource(R.string.settings_clear_history_q),
        text = stringResource(R.string.settings_clear_history_msg),
        confirmText = stringResource(R.string.action_clear)
    )
}

private fun Context.openNotificationSettings() {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        startActivity(intent)
    } catch (_: Exception) {
        // No settings screen available; nothing else to do.
    }
}

private fun ThemeMode.label(context: Context): String = context.getString(
    when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
    }
)

private fun AppLanguage.label(context: Context): String = context.getString(
    when (this) {
        AppLanguage.System -> R.string.language_system
        AppLanguage.English -> R.string.language_english
        AppLanguage.Hindi -> R.string.language_hindi
    }
)

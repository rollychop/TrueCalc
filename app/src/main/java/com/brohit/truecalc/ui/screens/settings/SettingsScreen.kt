package com.brohit.truecalc.ui.screens.settings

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
import com.brohit.truecalc.ui.utils.NotificationHelper
import com.brohit.truecalc.ui.utils.openUrl
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val isDynamicColorEnabled by viewModel.isDynamicColorEnabled.collectAsStateWithLifecycle()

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
                    message = "Notifications are off",
                    actionLabel = "Settings",
                )
                if (result == SnackbarResult.ActionPerformed) context.openNotificationSettings()
            }
        }
    }

    LaunchedEffect(viewModel.events) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is SettingsEvent.DataCleared -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = { TcTopBar(title = "Settings") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.s)
        ) {
            SettingsGroup(title = "Appearance") {
                SettingsSegmentedItem(
                    title = "Theme",
                    options = ThemeMode.entries,
                    selected = themeMode,
                    onSelect = { viewModel.setThemeMode(it) },
                    label = { it.label() },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    TcDivider()
                    SettingsSwitchItem(
                        title = "Use wallpaper colours",
                        subtitle = "Replaces the TrueCalc palette",
                        checked = isDynamicColorEnabled,
                        onCheckedChange = { viewModel.setDynamicColorEnabled(it) }
                    )
                }
            }

            SettingsGroup(title = "Notifications") {
                SettingsClickableItem(
                    title = "Notifications",
                    subtitle = if (notificationsAllowed) "On" else "Off. Tap to allow",
                    onClickLabel = if (notificationsAllowed) "Open notification settings" else "Allow notifications",
                    onClick = {
                        if (!notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            context.openNotificationSettings()
                        }
                    },
                )
            }

            SettingsGroup(title = "Data") {
                SettingsClickableItem(
                    title = "Clear pinned tools",
                    subtitle = "Unpin every tool on Home",
                    onClick = { showClearFavoritesDialog = true }
                )
                TcDivider()
                SettingsClickableItem(
                    title = "Clear history",
                    subtitle = "Delete past calculations and recent tools",
                    onClick = { showClearHistoryDialog = true }
                )
            }

            SettingsGroup(title = "About") {
                SettingsInfoItem(
                    title = "Version",
                    value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                )
                TcDivider()
                SettingsClickableItem(
                    title = "Privacy policy",
                    subtitle = "What TrueCalc stores and sends",
                    onClick = { context.openUrl(Constant.PRIVACY_POLICY_URL) }
                )
                TcDivider()
                SettingsClickableItem(
                    title = "Source code",
                    subtitle = "View the project on GitHub",
                    onClick = { context.openUrl(Constant.SOURCE_CODE_URL) }
                )
                TcDivider()
                SettingsClickableItem(
                    title = "Developer",
                    subtitle = "Made by Rohit",
                    onClick = { context.openUrl(Constant.DEVELOPER_URL) }
                )
            }

            Text(
                text = "Calculations stay on this device.",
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
        title = "Clear pinned tools?",
        text = "All your tools will be unpinned. This can't be undone.",
        confirmText = "Clear"
    )

    ConfirmationDialog(
        show = showClearHistoryDialog,
        onDismissRequest = { showClearHistoryDialog = false },
        onConfirm = {
            viewModel.clearHistory()
            showClearHistoryDialog = false
        },
        title = "Clear history?",
        text = "All past calculations and your recent tools will be deleted. This can't be undone.",
        confirmText = "Clear"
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

private fun ThemeMode.label(): String = when (this) {
    ThemeMode.SYSTEM -> "System"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

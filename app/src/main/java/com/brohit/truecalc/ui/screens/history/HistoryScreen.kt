package com.brohit.truecalc.ui.screens.history

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.data.data_source.local.room.entity.CalculationHistory
import com.brohit.truecalc.ui.components.ConfirmationDialog
import com.brohit.truecalc.ui.components.ToolIcon
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.components.kit.TcDivider
import com.brohit.truecalc.ui.components.kit.TcIconButton
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.components.kit.TcRow
import com.brohit.truecalc.ui.components.kit.TcSectionLabel
import com.brohit.truecalc.ui.components.kit.TcTopBar
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.navigation.withRestorationJson
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.numberMedium
import com.brohit.truecalc.ui.theme.numberSmall
import com.brohit.truecalc.ui.tools.ToolRegistry
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One day's entries, newest first. */
private data class HistoryDay(val key: String, val label: String, val entries: List<CalculationHistory>)

@Composable
fun HistoryScreen(
    navigator: AppNavigator,
    toolRouteFilter: String? = null,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val history by viewModel.history.collectAsStateWithLifecycle()
    var showClearAllDialog by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val filterTool = remember(toolRouteFilter) { toolRouteFilter?.let { ToolRegistry.forRouteKey(it) } }
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    val todayLabel = stringResource(R.string.history_today)
    val yesterdayLabel = stringResource(R.string.history_yesterday)
    val days = remember(history, toolRouteFilter, is24Hour, todayLabel) {
        val entries = if (toolRouteFilter == null) history else history.filter { it.toolRoute == toolRouteFilter }
        groupByDay(entries, todayLabel, yesterdayLabel)
    }
    val timeFormatter = remember(is24Hour) {
        DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
    }

    LaunchedEffect(viewModel.events) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is HistoryEvent.Cleared -> snackbarHostState.showSnackbar(resources.getString(event.messageRes))
                is HistoryEvent.EntryDeleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = resources.getString(R.string.history_deleted),
                        actionLabel = resources.getString(R.string.action_undo),
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoDelete(event.entry)
                }
            }
        }
    }

    val title = when {
        toolRouteFilter == null -> stringResource(R.string.toolbar_history)
        filterTool != null -> stringResource(R.string.history_title_tool, stringResource(filterTool.nameRes))
        else -> stringResource(R.string.history_title_calc)
    }
    val onBack: (() -> Unit)? = if (toolRouteFilter != null) {
        { navigator.navigateUp(); Unit }
    } else {
        null
    }
    val clearLabel = if (toolRouteFilter != null) stringResource(R.string.history_clear_tool) else stringResource(R.string.history_clear_all)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TcTopBar(
                title = title,
                onBack = onBack,
                actions = {
                    if (days.isNotEmpty()) {
                        TcIconButton(
                            icon = Icons.Rounded.DeleteSweep,
                            contentDescription = clearLabel,
                            onClick = { showClearAllDialog = true },
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (days.isEmpty()) {
            HistoryEmptyState(
                filtered = toolRouteFilter != null,
                onAction = {
                    if (toolRouteFilter != null) {
                        navigator.navigateUp()
                    } else {
                        navigator.navigate(Route.MainScreen) {
                            popUpTo<Route.MainScreen> { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                },
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Spacing.l,
                    end = Spacing.l,
                    top = Spacing.xs,
                    bottom = Spacing.xl,
                ),
            ) {
                days.forEach { day ->
                    item(key = "label_${day.key}") {
                        TcSectionLabel(text = day.label)
                    }
                    item(key = "panel_${day.key}") {
                        TcPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = Spacing.m)
                        ) {
                            day.entries.forEachIndexed { index, entry ->
                                if (index > 0) TcDivider()
                                HistoryEntryRow(
                                    entry = entry,
                                    time = timeFormatter.format(
                                        Instant.ofEpochMilli(entry.timestamp).atZone(ZoneId.systemDefault())
                                    ),
                                    isExpanded = viewModel.expandedIds.contains(entry.id),
                                    onToggle = { viewModel.toggleExpansion(entry.id) },
                                    onDelete = { viewModel.deleteHistory(entry) },
                                    onRestore = {
                                        val route = try {
                                            Json.decodeFromString<Route>(entry.toolRoute)
                                        } catch (_: Exception) {
                                            null
                                        }
                                        if (route != null) {
                                            navigator.navigate(route.withRestorationJson(entry.restorationJson)) {
                                                popUpTo<Route.HistoryScreen> { inclusive = true }
                                            }
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(resources.getString(R.string.history_cannot_open))
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    ConfirmationDialog(
        show = showClearAllDialog,
        onDismissRequest = { showClearAllDialog = false },
        onConfirm = {
            if (toolRouteFilter != null) viewModel.clearToolHistory(toolRouteFilter)
            else viewModel.clearAllHistory()
            showClearAllDialog = false
        },
        title = if (toolRouteFilter != null) stringResource(R.string.history_clear_tool_q) else stringResource(R.string.history_clear_all_q),
        text = if (toolRouteFilter != null) {
            stringResource(R.string.history_clear_tool_msg)
        } else {
            stringResource(R.string.history_clear_all_msg)
        },
        confirmText = stringResource(R.string.action_clear),
    )
}

@Composable
private fun HistoryEntryRow(
    entry: CalculationHistory,
    time: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
) {
    val tool = remember(entry.toolRoute) { ToolRegistry.forRouteKey(entry.toolRoute) }
    val inputs = remember(entry.inputsJson) { decodeMap(entry.inputsJson) }
    val results = remember(entry.resultsJson) { decodeMap(entry.resultsJson) }
    val keyResult = results.values.firstOrNull()
    val stateText = if (isExpanded) stringResource(R.string.state_expanded) else stringResource(R.string.state_collapsed)

    Column(Modifier.fillMaxWidth()) {
        TcRow(
            title = tool?.let { stringResource(it.nameRes) } ?: entry.toolName,
            subtitle = time,
            onClick = onToggle,
            onClickLabel = if (isExpanded) stringResource(R.string.history_hide_details) else stringResource(R.string.history_show_details),
            modifier = Modifier.semantics {
                stateDescription = stateText
            },
            leading = {
                if (tool != null) {
                    ToolIcon(tool = tool, size = Sizes.glyph, shape = MaterialTheme.shapes.small)
                } else {
                    FallbackGlyph()
                }
            },
            trailing = {
                if (keyResult != null) {
                    Text(
                        text = keyResult,
                        style = MaterialTheme.typography.numberMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = Sizes.row * 3),
                    )
                }
            },
        )

        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.m, end = Spacing.xs, bottom = Spacing.s),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                inputs.forEach { (key, value) -> DetailLine(label = key, value = value, emphasised = false) }
                results.entries.drop(1).forEach { (key, value) ->
                    DetailLine(label = key, value = value, emphasised = true)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.End),
                ) {
                    TcButton(
                        text = stringResource(R.string.action_open),
                        onClick = onRestore,
                        style = TcButtonStyle.Quiet,
                        icon = Icons.Rounded.Restore,
                    )
                    TcIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.history_delete_cd),
                        onClick = onDelete,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String, emphasised: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = if (emphasised) MaterialTheme.typography.numberMedium else MaterialTheme.typography.numberSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun FallbackGlyph() {
    Box(
        modifier = Modifier
            .size(Sizes.glyph)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Sizes.icon),
        )
    }
}

@Composable
private fun HistoryEmptyState(
    filtered: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = if (filtered) stringResource(R.string.history_empty_tool) else stringResource(R.string.history_empty_all),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.l))
        TcButton(
            text = if (filtered) stringResource(R.string.history_back_to_tool) else stringResource(R.string.history_open_tool),
            onClick = onAction,
            modifier = Modifier.heightIn(min = Sizes.row),
        )
    }
}

private fun decodeMap(json: String): Map<String, String> =
    try {
        Json.decodeFromString<Map<String, String>>(json)
    } catch (_: Exception) {
        emptyMap()
    }

private fun groupByDay(entries: List<CalculationHistory>, todayLabel: String, yesterdayLabel: String): List<HistoryDay> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val sameYear = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())
    val otherYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())
    return entries
        .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
        .map { (date, dayEntries) ->
            val label = when {
                date == today -> todayLabel
                date == today.minusDays(1) -> yesterdayLabel
                date.year == today.year -> sameYear.format(date)
                else -> otherYear.format(date)
            }
            HistoryDay(key = date.toString(), label = label, entries = dayEntries)
        }
}

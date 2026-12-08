package com.brohit.truecalc.ui.screens.home

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.ui.components.CategorySectionHeader
import com.brohit.truecalc.ui.components.CompactToolCard
import com.brohit.truecalc.ui.components.PersistentSearchBar
import com.brohit.truecalc.ui.components.ToolChip
import com.brohit.truecalc.ui.components.kit.TcIconButton
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.components.kit.TcSectionLabel
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.screens.favorites.FavoritesViewModel
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TrueCalcTheme
import com.brohit.truecalc.ui.tools.ToolCategory
import com.brohit.truecalc.ui.tools.ToolRegistry
import com.brohit.truecalc.ui.tools.ToolSpec
import com.brohit.truecalc.ui.utils.MoreIcon
import com.brohit.truecalc.ui.utils.toIntent

private const val APP_NAME = "TrueCalc"

/** Narrowest a tool key may get before the grid drops a column. */
private val KeyMinWidth = 80.dp
private const val MIN_COLUMNS = 3
private const val MAX_COLUMNS = 6

@Composable
fun HomeScreen(
    navigator: AppNavigator,
    favoritesViewModel: FavoritesViewModel = hiltViewModel()
) {
    val pinned by favoritesViewModel.pinnedTools.collectAsStateWithLifecycle()
    val recent by favoritesViewModel.recentTools.collectAsStateWithLifecycle()

    HomeContent(
        pinned = pinned,
        recent = recent,
        onSearch = { navigator.navigate(Route.SearchScreen) },
        onOpenTool = { tool ->
            favoritesViewModel.logUsage(tool)
            navigator.navigate(tool.route)
        },
        onTogglePin = favoritesViewModel::togglePin,
        onOpenCategory = { category -> navigator.navigate(Route.CategoryDetail(category.name)) },
        actions = { MoreMenuIconButton() },
    )
}

/**
 * Stateless Home: wordmark header, search field, Pinned and Recent pill rows, then every
 * category as a quiet label plus one panel of evenly spaced tool keys.
 */
@Composable
fun HomeContent(
    pinned: List<ToolSpec>,
    recent: List<ToolSpec>,
    onSearch: () -> Unit,
    onOpenTool: (ToolSpec) -> Unit,
    onTogglePin: (ToolSpec) -> Unit,
    onOpenCategory: (ToolCategory) -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    val pinnedIds = remember(pinned) { pinned.mapTo(HashSet()) { it.id } }
    val recentUnpinned = remember(recent, pinnedIds) { recent.filter { it.id !in pinnedIds } }
    val categories = remember { ToolRegistry.byCategory() }
    val gutter = Modifier.padding(horizontal = Spacing.l)
    val pinnedTitle = stringResource(R.string.home_pinned)
    val recentTitle = stringResource(R.string.home_recent)

    // Search sits at the bottom, in thumb reach, and stays there while the tools scroll.
    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = DockedSearchClearance),
    ) {
        item(key = "header") { HomeHeader(actions = actions) }

        if (pinned.isNotEmpty()) {
            pillRow(key = "pinned", title = pinnedTitle, tools = pinned, onOpenTool = onOpenTool)
        } else {
            item(key = "pin_hint") {
                Text(
                    text = stringResource(R.string.home_pin_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = gutter.padding(top = Spacing.s, bottom = Spacing.xs),
                )
            }
        }

        if (recentUnpinned.isNotEmpty()) {
            pillRow(key = "recent", title = recentTitle, tools = recentUnpinned, onOpenTool = onOpenTool)
        }

        categories.forEach { (category, tools) ->
            item(key = "category_${category.name}") {
                CategorySectionHeader(
                    category = category,
                    toolCount = tools.size,
                    onClick = { onOpenCategory(category) },
                    modifier = gutter.padding(top = Spacing.s),
                )
            }
            item(key = "keys_${category.name}") {
                ToolKeyPanel(
                    tools = tools,
                    pinnedIds = pinnedIds,
                    onOpenTool = onOpenTool,
                    onTogglePin = onTogglePin,
                    modifier = gutter,
                )
            }
        }
    }
        DockedSearch(onSearch = onSearch, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

/** Space the list leaves at the bottom so its last row can scroll clear of [DockedSearch]. */
private val DockedSearchClearance = 88.dp

/** The search bar docked above the bottom navigation, over a short fade of the background. */
@Composable
private fun DockedSearch(onSearch: () -> Unit, modifier: Modifier = Modifier) {
    val background = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    0f to background.copy(alpha = 0f),
                    0.35f to background,
                )
            )
            .padding(start = Spacing.l, end = Spacing.l, top = Spacing.xl, bottom = Spacing.m),
    ) {
        PersistentSearchBar(
            onClick = onSearch,
            placeholder = stringResource(R.string.home_search_placeholder),
            badge = stringResource(R.string.home_ask_badge),
        )
    }
}

private fun LazyListScope.pillRow(
    key: String,
    title: String,
    tools: List<ToolSpec>,
    onOpenTool: (ToolSpec) -> Unit,
) {
    item(key = "${key}_label") {
        TcSectionLabel(text = title, modifier = Modifier.padding(horizontal = Spacing.l))
    }
    item(key = "${key}_row") {
        LazyRow(
            contentPadding = PaddingValues(horizontal = Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            items(tools, key = { it.id }) { tool ->
                ToolChip(tool = tool, onClick = { onOpenTool(tool) })
            }
        }
    }
}

/** One flat panel of tool keys; the column count follows the width and font scale. */
@Composable
private fun ToolKeyPanel(
    tools: List<ToolSpec>,
    pinnedIds: Set<String>,
    onOpenTool: (ToolSpec) -> Unit,
    onTogglePin: (ToolSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = (maxWidth / (KeyMinWidth * fontScale)).toInt().coerceIn(MIN_COLUMNS, MAX_COLUMNS)
        TcPanel(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(Spacing.xs),
        ) {
            tools.chunked(columns).forEach { rowTools ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    rowTools.forEach { tool ->
                        CompactToolCard(
                            tool = tool,
                            isPinned = tool.id in pinnedIds,
                            onClick = { onOpenTool(tool) },
                            onTogglePin = { onTogglePin(tool) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - rowTools.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Compact header: wordmark and overflow. No greeting, no display title. */
@Composable
private fun HomeHeader(actions: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(Sizes.topBar)
            .padding(start = Spacing.l, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = APP_NAME,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

/** Overflow menu with feedback, share and update links. */
@Composable
private fun MoreMenuIconButton() {
    var isShown by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Box(contentAlignment = Alignment.Center) {
        TcIconButton(
            icon = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.more_options),
            onClick = { isShown = true },
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DropdownMenu(
            expanded = isShown,
            onDismissRequest = { isShown = false }
        ) {
            MoreIcon.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(stringResource(type.labelRes)) },
                    onClick = {
                        context.startActivity(type.toIntent(context))
                        isShown = false
                    },
                )
            }
        }
    }
}

@ToolPreviews
@Composable
private fun HomeContentPreview() {
    TrueCalcTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeContent(
                pinned = ToolRegistry.all.take(2),
                recent = ToolRegistry.all.drop(4).take(3),
                onSearch = {},
                onOpenTool = {},
                onTogglePin = {},
                onOpenCategory = {},
            )
        }
    }
}

@ToolPreviews
@Composable
private fun HomeContentEmptyPreview() {
    TrueCalcTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            HomeContent(
                pinned = emptyList(),
                recent = emptyList(),
                onSearch = {},
                onOpenTool = {},
                onTogglePin = {},
                onOpenCategory = {},
            )
        }
    }
}

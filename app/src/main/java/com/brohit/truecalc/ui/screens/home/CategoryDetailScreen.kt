package com.brohit.truecalc.ui.screens.home

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.ui.components.PinIconButton
import com.brohit.truecalc.ui.components.ToolIcon
import com.brohit.truecalc.ui.components.kit.TcDivider
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.components.kit.TcRow
import com.brohit.truecalc.ui.components.kit.TcTopBar
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.screens.favorites.FavoritesViewModel
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TrueCalcTheme
import com.brohit.truecalc.ui.tools.ToolCategory
import com.brohit.truecalc.ui.tools.ToolRegistry
import com.brohit.truecalc.ui.tools.ToolSpec

/**
 * All tools in one category.
 *
 * @param categoryKey the stable [ToolCategory] enum name (e.g. "Finance").
 */
@Composable
fun CategoryDetailScreen(
    categoryKey: String,
    navigator: AppNavigator,
    favoritesViewModel: FavoritesViewModel = hiltViewModel()
) {
    val category = remember(categoryKey) { ToolRegistry.categoryForKey(categoryKey) }
    val tools = remember(category) { category?.let(ToolRegistry::inCategory).orEmpty() }
    val pinned by favoritesViewModel.pinnedTools.collectAsStateWithLifecycle()
    val pinnedIds = remember(pinned) { pinned.mapTo(HashSet()) { it.id } }

    CategoryDetailContent(
        title = category?.let { stringResource(it.titleRes) } ?: stringResource(R.string.tools_title),
        tools = tools,
        pinnedIds = pinnedIds,
        onBack = { navigator.navigateUp() },
        onOpenTool = { tool ->
            favoritesViewModel.logUsage(tool)
            navigator.navigate(tool.route)
        },
        onTogglePin = favoritesViewModel::togglePin,
    )
}

/** Compact top bar and one panel listing the category's tools, separated by hairlines. */
@Composable
fun CategoryDetailContent(
    title: String,
    tools: List<ToolSpec>,
    pinnedIds: Set<String>,
    onBack: () -> Unit,
    onOpenTool: (ToolSpec) -> Unit,
    onTogglePin: (ToolSpec) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TcTopBar(title = title, onBack = onBack)
        if (tools.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Spacing.xl),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.home_no_tools),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Spacing.l,
                    end = Spacing.l,
                    top = Spacing.xs,
                    bottom = Spacing.l,
                ),
            ) {
                item(key = "tools") {
                    TcPanel(modifier = Modifier.fillMaxWidth()) {
                        tools.forEachIndexed { index, tool ->
                            if (index > 0) TcDivider(inset = Spacing.m + Sizes.glyph + Spacing.m)
                            TcRow(
                                title = stringResource(tool.nameRes),
                                subtitle = stringResource(tool.descriptionRes),
                                onClick = { onOpenTool(tool) },
                                onClickLabel = stringResource(R.string.action_open),
                                leading = {
                                    ToolIcon(
                                        tool = tool,
                                        size = Sizes.glyph,
                                        shape = MaterialTheme.shapes.small,
                                    )
                                },
                                trailing = {
                                    PinIconButton(
                                        isPinned = tool.id in pinnedIds,
                                        toolName = stringResource(tool.nameRes),
                                        onClick = { onTogglePin(tool) },
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@ToolPreviews
@Composable
private fun CategoryDetailContentPreview() {
    TrueCalcTheme {
        CategoryDetailContent(
            title = ToolCategory.Finance.title,
            tools = ToolRegistry.inCategory(ToolCategory.Finance),
            pinnedIds = setOf("emi"),
            onBack = {},
            onOpenTool = {},
            onTogglePin = {},
        )
    }
}

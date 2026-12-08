package com.brohit.truecalc.ui.screens.search

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.data.data_source.local.room.entity.CalculationHistory
import com.brohit.truecalc.ui.components.ToolIcon
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.components.kit.TcDivider
import com.brohit.truecalc.ui.components.kit.TcIconButton
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.components.kit.TcRow
import com.brohit.truecalc.ui.components.kit.TcSectionLabel
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.navigation.withRestorationJson
import com.brohit.truecalc.ui.screens.favorites.FavoritesViewModel
import com.brohit.truecalc.domain.calc.QuickAnswer
import com.brohit.truecalc.ui.navigation.toRoute
import com.brohit.truecalc.ui.theme.numberLarge
import com.brohit.truecalc.ui.theme.forValue
import com.brohit.truecalc.domain.calc.QuerySuggestion
import com.brohit.truecalc.domain.calc.QuerySuggestions
import com.brohit.truecalc.domain.calc.QuickAnswers
import com.brohit.truecalc.ui.theme.numberMedium
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.TrueCalcTheme
import com.brohit.truecalc.ui.tools.ToolRegistry
import com.brohit.truecalc.ui.tools.ToolSpec
import kotlinx.serialization.json.Json

private val SearchFieldHeight = 44.dp
private val RecentChipHeight = 36.dp
private val RecentChipCloseIcon = 16.dp

/** Inset for row hairlines so they start under the text, past the 32dp glyph. */
private val RowDividerInset = Spacing.m + Sizes.glyph + Spacing.m

@Composable
fun SearchScreen(
    navigator: AppNavigator,
    viewModel: SearchViewModel = hiltViewModel(),
    favoritesViewModel: FavoritesViewModel = hiltViewModel()
) {
    val query by viewModel.query
    val filteredTools by viewModel.filteredTools.collectAsStateWithLifecycle()
    val filteredHistory by viewModel.filteredHistory.collectAsStateWithLifecycle()
    val recentQueries by viewModel.recentQueries.collectAsStateWithLifecycle()
    val suggestedTools by viewModel.suggestedTools.collectAsStateWithLifecycle()
    val quickAnswer by viewModel.quickAnswer.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val fillQuery: (String) -> Unit = { q -> viewModel.filter(TextFieldValue(q, TextRange(q.length))) }

    SearchScreenContent(
        quickAnswer = quickAnswer,
        suggestions = suggestions,
        onSuggestionClick = fillQuery,
        onQuickAnswerClick = { answer ->
            viewModel.addRecentQuery(query.text)
            val route = com.brohit.truecalc.core.ToolLink.Target(answer.toolId, answer.inputs).toRoute()
            if (route != null) navigator.navigate(route)
        },
        query = query,
        filteredTools = filteredTools,
        filteredHistory = filteredHistory,
        recentQueries = recentQueries,
        suggestedTools = suggestedTools,
        onQueryChange = { viewModel.filter(it) },
        onBack = { navigator.navigateUp() },
        onSearch = { viewModel.addRecentQuery(query.text) },
        onRecentSearchClick = { q ->
            viewModel.filter(TextFieldValue(q, TextRange(q.length)))
        },
        onRecentSearchDelete = { viewModel.removeRecentQuery(it) },
        onClearRecent = { viewModel.clearRecentQueries() },
        onToolClick = { tool ->
            viewModel.addRecentQuery(query.text)
            favoritesViewModel.logUsage(tool)
            navigator.navigate(tool.route)
        },
        onHistoryClick = { history ->
            viewModel.addRecentQuery(query.text)
            val route = try {
                Json.decodeFromString<Route>(history.toolRoute)
            } catch (e: Exception) {
                null
            }
            if (route != null) {
                navigator.navigate(route.withRestorationJson(history.restorationJson))
            }
        }
    )
}

/** Search: input bar, then recent searches and suggestions, or results (tools, then past calculations). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreenContent(
    query: TextFieldValue,
    filteredTools: List<ToolSpec>,
    filteredHistory: List<CalculationHistory>,
    recentQueries: List<String>,
    suggestedTools: List<ToolSpec>,
    onQueryChange: (TextFieldValue) -> Unit,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onRecentSearchClick: (String) -> Unit,
    onRecentSearchDelete: (String) -> Unit,
    onClearRecent: () -> Unit,
    onToolClick: (ToolSpec) -> Unit,
    onHistoryClick: (CalculationHistory) -> Unit,
    quickAnswer: QuickAnswer? = null,
    onQuickAnswerClick: (QuickAnswer) -> Unit = {},
    suggestions: List<QuerySuggestion> = emptyList(),
    onSuggestionClick: (String) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SearchTopBar(
            query = query,
            onQueryChange = onQueryChange,
            onBack = onBack,
            onSearch = onSearch,
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(start = Spacing.l, end = Spacing.l, bottom = Spacing.l),
        ) {
            if (query.text.isBlank()) {
                item(key = "try_header") { TcSectionLabel(stringResource(R.string.search_try)) }
                item(key = "try_chips") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        QuerySuggestions.examples.forEach { example ->
                            ExampleChip(text = example, onClick = { onSuggestionClick(example) })
                        }
                    }
                }
                if (recentQueries.isNotEmpty()) {
                    item(key = "recent_header") {
                        TcSectionLabel(
                            text = stringResource(R.string.search_recent),
                            trailing = {
                                TcButton(
                                    text = stringResource(R.string.action_clear),
                                    onClick = onClearRecent,
                                    style = TcButtonStyle.Quiet,
                                )
                            },
                        )
                    }
                    item(key = "recent_chips") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                            verticalArrangement = Arrangement.spacedBy(Spacing.s),
                        ) {
                            recentQueries.forEach { q ->
                                RecentQueryChip(
                                    query = q,
                                    onClick = { onRecentSearchClick(q) },
                                    onDelete = { onRecentSearchDelete(q) },
                                )
                            }
                        }
                    }
                }
                toolSection(R.string.search_suggested_tools, "suggested", suggestedTools, onToolClick)
            } else {
                if (quickAnswer != null) {
                    item(key = "quick_answer") {
                        QuickAnswerCard(
                            answer = quickAnswer,
                            onClick = { onQuickAnswerClick(quickAnswer) },
                            modifier = Modifier.padding(top = Spacing.s),
                        )
                    }
                }
                if (suggestions.isNotEmpty()) {
                    item(key = "suggestions_header") {
                        TcSectionLabel(if (quickAnswer == null) stringResource(R.string.search_did_you_mean) else stringResource(R.string.search_more_like_this), Modifier.padding(top = Spacing.s))
                    }
                    item(key = "suggestions_panel") {
                        TcPanel(modifier = Modifier.fillMaxWidth()) {
                            suggestions.forEachIndexed { index, suggestion ->
                                if (index > 0) TcDivider(inset = Spacing.l)
                                SuggestionRow(
                                    suggestion = suggestion,
                                    typed = QuickAnswers.normalize(query.text),
                                    onClick = { onSuggestionClick(suggestion.query) },
                                )
                            }
                        }
                    }
                }
                toolSection(R.string.tools_title, "tools", filteredTools, onToolClick)

                if (filteredHistory.isNotEmpty()) {
                    item(key = "history_header") { TcSectionLabel(stringResource(R.string.search_past_calculations), Modifier.padding(top = Spacing.s)) }
                    item(key = "history_panel") {
                        TcPanel(modifier = Modifier.fillMaxWidth()) {
                            filteredHistory.forEachIndexed { index, history ->
                                if (index > 0) TcDivider(inset = RowDividerInset)
                                HistoryRecordItem(history = history, onClick = { onHistoryClick(history) })
                            }
                        }
                    }
                }

                if (quickAnswer == null && suggestions.isEmpty() && filteredTools.isEmpty() && filteredHistory.isEmpty()) {
                    item(key = "no_results") {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = Spacing.xl),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stringResource(R.string.search_no_results, query.text.trim()),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    toolSection(R.string.search_suggested_tools, "suggested", suggestedTools, onToolClick)
                }
            }
        }
    }
}

/** One suggested query: the part already typed in ink, the completion muted, its answer on the right. */
@Composable
private fun SuggestionRow(suggestion: QuerySuggestion, typed: String, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val text = remember(suggestion.query, typed) {
        buildAnnotatedString {
            val q = suggestion.query
            val start = if (typed.isEmpty()) -1 else q.indexOf(typed)
            if (start < 0) {
                withStyle(SpanStyle(color = scheme.onSurface)) { append(q) }
            } else {
                withStyle(SpanStyle(color = scheme.onSurfaceVariant)) { append(q.substring(0, start)) }
                withStyle(SpanStyle(color = scheme.onSurface, fontWeight = FontWeight.SemiBold)) {
                    append(q.substring(start, start + typed.length))
                }
                withStyle(SpanStyle(color = scheme.onSurfaceVariant)) { append(q.substring(start + typed.length)) }
            }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.row)
            .clickable(onClickLabel = stringResource(R.string.search_use_this), onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = suggestion.answer.answer,
            style = MaterialTheme.typography.numberMedium.forValue(suggestion.answer.answer),
            color = scheme.onSurface,
            maxLines = 1,
        )
    }
}

/** A tappable example query for the empty search screen. */
@Composable
private fun ExampleChip(text: String, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = Modifier
            .heightIn(min = RecentChipHeight)
            .clip(shape)
            .background(TcTheme.colors.panel)
            .border(Sizes.hairline, TcTheme.colors.hairline, shape)
            .clickable(onClickLabel = stringResource(R.string.search_try_this), role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.m),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** A compact readout with the instant answer; tapping opens the tool with the inputs filled in. */
@Composable
private fun QuickAnswerCard(answer: QuickAnswer, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TcTheme.colors
    val toolName = ToolRegistry.byId(answer.toolId)?.let { stringResource(it.nameRes) }.orEmpty()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(colors.readout)
            .clickable(onClickLabel = stringResource(R.string.search_open_in, toolName), onClick = onClick)
            .padding(horizontal = Spacing.xl, vertical = Spacing.l),
    ) {
        Box(
            Modifier
                .size(width = 20.dp, height = 3.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(colors.signal)
        )
        Text(
            text = answer.question,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onReadoutMuted,
            modifier = Modifier.padding(top = Spacing.m),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = answer.answer,
            style = MaterialTheme.typography.numberLarge.forValue(answer.answer),
            color = colors.onReadout,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(R.string.search_open_in, toolName),
            style = MaterialTheme.typography.labelLarge,
            color = colors.signal,
            modifier = Modifier.padding(top = Spacing.s),
        )
    }
}

private fun LazyListScope.toolSection(
    @StringRes title: Int,
    keyPrefix: String,
    tools: List<ToolSpec>,
    onToolClick: (ToolSpec) -> Unit,
) {
    if (tools.isEmpty()) return
    item(key = "${keyPrefix}_header") { TcSectionLabel(stringResource(title), Modifier.padding(top = Spacing.s)) }
    item(key = "${keyPrefix}_panel") {
        TcPanel(modifier = Modifier.fillMaxWidth()) {
            tools.forEachIndexed { index, tool ->
                if (index > 0) TcDivider(inset = RowDividerInset)
                SearchItem(tool = tool, onClick = { onToolClick(tool) })
            }
        }
    }
}

/** Compact bar: back, then a custom 44dp search field that takes focus on open. */
@Composable
fun SearchTopBar(
    query: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    onBack: () -> Unit,
    onSearch: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(Sizes.topBar)
            .padding(start = Spacing.xs, end = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TcIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.action_back),
            onClick = onBack,
        )
        Spacer(Modifier.width(Spacing.xs))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
            cursorBrush = SolidColor(scheme.onSurface),
            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = SearchFieldHeight)
                        .clip(shape)
                        .background(TcTheme.colors.panel)
                        .border(Sizes.hairline, TcTheme.colors.hairline, shape)
                        .padding(start = Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(Sizes.icon),
                    )
                    Spacer(Modifier.width(Spacing.s))
                    Box(Modifier.weight(1f)) {
                        if (query.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_field_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                    if (query.text.isNotEmpty()) {
                        TcIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.search_clear_cd),
                            onClick = { onQueryChange(TextFieldValue("")) },
                            tint = scheme.onSurfaceVariant,
                        )
                    } else {
                        Spacer(Modifier.width(Spacing.m))
                    }
                }
            },
        )
    }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        // Ensure cursor is at the end if there's pre-filled text
        if (query.text.isNotEmpty() && query.selection.start == 0) {
            onQueryChange(query.copy(selection = TextRange(query.text.length)))
        }
    }
}

/** Recent query pill: tap to search again, small close to forget it. */
@Composable
private fun RecentQueryChip(
    query: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = Modifier
            .heightIn(min = RecentChipHeight)
            .clip(shape)
            .background(TcTheme.colors.panel)
            .border(Sizes.hairline, TcTheme.colors.hairline, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = RecentChipHeight)
                .clickable(onClickLabel = stringResource(R.string.search_again), role = Role.Button, onClick = onClick)
                .padding(start = Spacing.m, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(RecentChipCloseIcon),
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = query,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(RecentChipHeight)
                .clickable(onClickLabel = stringResource(R.string.search_remove_cd, query), role = Role.Button, onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.search_remove_cd, query),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(RecentChipCloseIcon),
            )
        }
    }
}

@Composable
fun HistoryRecordItem(
    history: CalculationHistory,
    onClick: () -> Unit
) {
    val results = remember(history.resultsJson) {
        try {
            Json.decodeFromString<Map<String, String>>(history.resultsJson)
        } catch (e: Exception) {
            emptyMap()
        }
    }
    val resultPreview = results.values.firstOrNull() ?: ""
    val tool = remember(history.toolRoute) { ToolRegistry.forRouteKey(history.toolRoute) }

    TcRow(
        title = tool?.let { stringResource(it.nameRes) } ?: history.toolName,
        subtitle = resultPreview.ifEmpty { null }?.let { stringResource(R.string.history_result_preview, it) },
        onClick = onClick,
        onClickLabel = stringResource(R.string.history_restore),
        leading = {
            if (tool != null) {
                ToolIcon(tool = tool, size = Sizes.glyph)
            } else {
                Box(Modifier.size(Sizes.glyph), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(Sizes.icon),
                    )
                }
            }
        },
        trailing = {
            Icon(
                Icons.Rounded.NorthWest,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Sizes.icon),
            )
        },
    )
}

@Composable
fun SearchItem(
    tool: ToolSpec,
    onClick: () -> Unit
) {
    TcRow(
        title = stringResource(tool.nameRes),
        subtitle = stringResource(tool.category.titleRes),
        onClick = onClick,
        onClickLabel = stringResource(R.string.action_open),
        leading = { ToolIcon(tool = tool, size = Sizes.glyph) },
    )
}

@ToolPreviews
@Composable
private fun SearchScreenResultsPreview() {
    TrueCalcTheme {
        SearchScreenContent(
            query = TextFieldValue("loan"),
            filteredTools = ToolRegistry.search("loan"),
            filteredHistory = emptyList(),
            recentQueries = emptyList(),
            suggestedTools = emptyList(),
            onQueryChange = {},
            onBack = {},
            onSearch = {},
            onRecentSearchClick = {},
            onRecentSearchDelete = {},
            onClearRecent = {},
            onToolClick = {},
            onHistoryClick = {}
        )
    }
}

@ToolPreviews
@Composable
private fun SearchScreenSuggestionsPreview() {
    TrueCalcTheme {
        SearchScreenContent(
            query = TextFieldValue(""),
            filteredTools = emptyList(),
            filteredHistory = emptyList(),
            recentQueries = listOf("EMI", "BMI", "Interest"),
            suggestedTools = ToolRegistry.all.take(3),
            onQueryChange = {},
            onBack = {},
            onSearch = {},
            onRecentSearchClick = {},
            onRecentSearchDelete = {},
            onClearRecent = {},
            onToolClick = {},
            onHistoryClick = {}
        )
    }
}

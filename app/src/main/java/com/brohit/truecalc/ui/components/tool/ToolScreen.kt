package com.brohit.truecalc.ui.components.tool

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brohit.truecalc.ui.navigation.AppNavigator
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.screens.favorites.FavoritesViewModel
import com.brohit.truecalc.ui.tools.ToolSpec
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * [ToolScaffold] wired for a registered tool: title from [tool], back via [navigator],
 * favourite toggle through [FavoritesViewModel] (keyed by the route JSON, as everywhere else),
 * and History filtered to this tool. Pass [scrollable] = false for a fixed full-height layout
 * (see [ToolScaffold]).
 *
 * ```
 * ToolScreen(tool = ToolRegistry.byId("emi")!!, navigator = navigator,
 *            onReset = viewModel::reset, shareText = state.shareText) { … }
 * ```
 */
@Composable
fun ToolScreen(
    tool: ToolSpec,
    navigator: AppNavigator,
    modifier: Modifier = Modifier,
    onReset: (() -> Unit)? = null,
    shareText: String? = null,
    scrollable: Boolean = true,
    favoritesViewModel: FavoritesViewModel = hiltViewModel(),
    shareLinkViewModel: ShareLinkViewModel = hiltViewModel(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val route: Route = tool.route
    val context = androidx.compose.ui.platform.LocalContext.current
    val shortcutIcon = com.brohit.truecalc.ui.tools.ToolShortcuts.rememberIcon(tool)
    com.brohit.truecalc.ui.tools.ReportToolUsed(tool)
    // Leaving the tool saves its last result now instead of after the debounce (#51). The
    // ViewModel does it when it's cleared, so rotation or a theme/language change doesn't save a
    // half-typed result.
    androidx.compose.runtime.SideEffect { shareLinkViewModel.bind(route) }
    val isFavorite by remember(route) { favoritesViewModel.isFavorite(route) }
        .collectAsStateWithLifecycle(initialValue = false)

    ToolScaffold(
        title = stringResource(tool.nameRes),
        onBack = { navigator.navigateUp() },
        modifier = modifier,
        isFavorite = isFavorite,
        onToggleFavorite = {
            if (isFavorite) {
                favoritesViewModel.removeFavorite(route)
            } else {
                favoritesViewModel.addFavorite(
                    name = tool.name,
                    description = tool.description,
                    category = tool.category.title,
                    route = route,
                )
            }
        },
        onHistory = {
            shareLinkViewModel.flushHistory(route)
            navigator.navigate(Route.HistoryScreen(toolRouteFilter = Json.encodeToString(route)))
        },
        onReset = onReset,
        shareText = shareText,
        // The link reopens this tool with the same inputs (or the web page when the app isn't installed).
        shareLink = { shareLinkViewModel.linkFor(tool) },
        onAddToHome = { com.brohit.truecalc.ui.tools.ToolShortcuts.requestPin(context, tool, shortcutIcon()) },
        scrollable = scrollable,
        content = content,
    )
}

@dagger.hilt.android.lifecycle.HiltViewModel
class ShareLinkViewModel @javax.inject.Inject constructor(
    private val historyManager: com.brohit.truecalc.domain.HistoryManager,
    private val reviewPromptTracker: com.brohit.truecalc.domain.ReviewPromptTracker,
    private val appScope: kotlinx.coroutines.CoroutineScope,
) : androidx.lifecycle.ViewModel() {
    /** Share link for the tool's current result; sharing counts as a completed calculation. */
    fun linkFor(tool: ToolSpec): String? {
        appScope.launch { reviewPromptTracker.calculationCompleted() }
        historyManager.flush(tool.route)
        return com.brohit.truecalc.ui.navigation.toolLinkFor(tool.id, historyManager.latestInputs(tool.route))
    }

    /** The tool this screen shows; its waiting History entry is saved when the screen is popped. */
    private var route: Route? = null

    fun bind(route: Route) {
        this.route = route
    }

    /** Saves this tool's waiting History entry now (see [com.brohit.truecalc.domain.HistoryManager.flush]). */
    fun flushHistory(route: Route) = historyManager.flush(route)

    /**
     * The user left the tool (screen popped, not a configuration change): save its waiting History
     * entry, and it's a safe moment to ask for a review if one is due.
     */
    override fun onCleared() {
        route?.let(historyManager::flush)
        appScope.launch { reviewPromptTracker.toolClosed() }
    }
}

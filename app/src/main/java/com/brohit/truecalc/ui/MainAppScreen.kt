package com.brohit.truecalc.ui

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.brohit.truecalc.domain.ThemeMode
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.navigation.createNavGraph
import com.brohit.truecalc.ui.navigation.rememberNavigationController
import com.brohit.truecalc.ui.components.kit.TcDivider
import androidx.compose.runtime.LaunchedEffect
import com.brohit.truecalc.ui.navigation.ExternalRoutes
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.TrueCalcTheme

@Composable
fun MainAppScreen(
    launchedViaLink: Boolean = false,
    viewModel: MainViewModel = hiltViewModel()
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val isDynamicColor by viewModel.isDynamicColorEnabled.collectAsStateWithLifecycle()

    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM, null -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    TrueCalcTheme(
        darkTheme = darkTheme,
        dynamicColor = isDynamicColor
    ) {
        val navController = rememberNavController()
        val navigationController = rememberNavigationController(navController)
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        com.brohit.truecalc.ui.tools.SeedDefaultShortcuts()

        com.brohit.truecalc.ui.components.LanguagePromptSheet(launchedViaLink = launchedViaLink)

        // Shared links and launcher shortcuts open their tool on top of Home.
        val externalRoute by ExternalRoutes.pending.collectAsStateWithLifecycle()
        LaunchedEffect(externalRoute) {
            val route = externalRoute ?: return@LaunchedEffect
            ExternalRoutes.consume()
            navController.navigate(route)
        }

        // Pinned tools and categories live on Home, so three tabs are enough.
        val items = listOf(
            BottomNavItem(stringResource(R.string.nav_home), Route.MainScreen, Icons.Rounded.Home),
            BottomNavItem(stringResource(R.string.toolbar_history), Route.HistoryScreen(), Icons.Rounded.History),
            BottomNavItem(stringResource(R.string.nav_settings), Route.SettingsScreen, Icons.Rounded.Settings)
        )

        Scaffold(
            bottomBar = {
                val showBottomBar = items.any { item ->
                    currentDestination?.hierarchy?.any { it.hasRoute(item.route::class) } == true
                }
                if (showBottomBar) {
                    TcBottomBar {
                        items.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.hasRoute(item.route::class)
                            } == true
                            TcBottomBarItem(
                                item = item,
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    // The padding already includes the status bar; don't let nested app bars add it again.
                    .consumeWindowInsets(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Route.MainScreen
                ) {
                    createNavGraph(navigationController.navigator)
                }
            }
        }
    }
}

private data class BottomNavItem(
    val label: String,
    val route: Route,
    val icon: ImageVector,
)


private val BottomBarHeight = 56.dp
private val IndicatorWidth = 16.dp
private val IndicatorHeight = 2.dp

/**
 * Custom compact bottom bar: 56dp panel with a hairline top edge; pads itself for the
 * navigation bar so content and gesture area never overlap.
 */
@Composable
private fun TcBottomBar(content: @Composable RowScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TcTheme.colors.panel)
    ) {
        TcDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(BottomBarHeight)
                .selectableGroup(),
            content = content,
        )
    }
}

/** One tab: icon and label; selected is ink with a short signal bar above, others muted. */
@Composable
private fun RowScope.TcBottomBarItem(
    item: BottomNavItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (selected) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .width(IndicatorWidth)
                .height(IndicatorHeight)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(if (selected) TcTheme.colors.signal else Color.Transparent)
        )
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(Sizes.icon),
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = item.label,
                style = MaterialTheme.typography.labelMedium,
                color = tint,
                maxLines = 1,
            )
        }
    }
}

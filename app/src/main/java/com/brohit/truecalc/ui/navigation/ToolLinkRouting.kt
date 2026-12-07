package com.brohit.truecalc.ui.navigation

import com.brohit.truecalc.core.ToolLink
import com.brohit.truecalc.ui.tools.ToolRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json

/** The tool route a shared link opens, with its inputs restored, or null for unknown tools. */
fun ToolLink.Target.toRoute(): Route? {
    val tool = ToolRegistry.byId(toolId) ?: return null
    if (inputs.isEmpty()) return tool.route
    return tool.route.withRestorationJson(Json.encodeToString(inputs))
}

/** The shareable link for a tool id and its restoration inputs. */
fun toolLinkFor(toolId: String, inputs: Map<String, String>): String? =
    if (inputs.isEmpty()) null else runCatching { ToolLink.build(toolId, inputs) }.getOrNull()

/**
 * Hands a route opened from outside (a shared link or a launcher shortcut) from the activity to
 * the nav host, which may not exist yet when the intent arrives.
 */
object ExternalRoutes {
    private val _pending = MutableStateFlow<Route?>(null)
    val pending: StateFlow<Route?> = _pending.asStateFlow()

    fun open(route: Route) {
        _pending.value = route
    }

    fun consume() {
        _pending.value = null
    }
}

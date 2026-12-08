package com.brohit.truecalc.ui.tools

import com.brohit.truecalc.R
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.brohit.truecalc.core.ToolLink
import com.brohit.truecalc.ui.MainActivity

/**
 * Launcher shortcuts for tools. Each opens `https://truecalc.klabs.in/t/<toolId>` in
 * [MainActivity], the same entry point shared links use.
 */
object ToolShortcuts {

    /**
     * Seeded on first launch; afterwards the list follows the tools people open. Three, because
     * launchers show about four shortcuts and the static Search shortcut comes first.
     */
    val defaults = listOf("calculator", "emi", "gst")

    /** Dynamic tool shortcuts kept alongside the static Search one. */
    const val MAX_TOOL_SHORTCUTS = 3

    // Shortcut icons use the light instrument-panel colours so they sit well on any launcher.
    private val IconBackground = Color(0xFFF6F6F2)
    private val IconInk = Color(0xFF1C1E1F)

    fun shortLabel(context: Context, tool: ToolSpec): String {
        val name = context.getString(tool.nameRes)
        return name.removeSuffix(" Calculator").removeSuffix(" कैलकुलेटर").ifBlank { name }
    }

    fun build(context: Context, tool: ToolSpec, icon: IconCompat): ShortcutInfoCompat {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://${ToolLink.HOST}${ToolLink.PATH_PREFIX}${tool.id}"),
            context,
            MainActivity::class.java,
        )
        return ShortcutInfoCompat.Builder(context, "tool_${tool.id}")
            .setShortLabel(shortLabel(context, tool))
            .setLongLabel(context.getString(tool.nameRes))
            .setIcon(icon)
            .setIntent(intent)
            .build()
    }

    /** Asks the launcher to pin [tool] to the home screen. */
    fun requestPin(context: Context, tool: ToolSpec, icon: IconCompat) {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            Toast.makeText(context, R.string.shortcut_unsupported, Toast.LENGTH_SHORT).show()
            return
        }
        ShortcutManagerCompat.requestPinShortcut(context, build(context, tool, icon), null)
    }

    /** Draws the tool's icon as an adaptive launcher icon. */
    @Composable
    fun rememberIcon(tool: ToolSpec): () -> IconCompat {
        val painter = rememberVectorPainter(tool.icon)
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        return remember(painter, density, layoutDirection) {
            {
                // Adaptive icons are 108dp with the visible area in the middle 72dp.
                val sizePx = (108 * density.density).toInt()
                val glyphPx = 40 * density.density
                val bitmap = ImageBitmap(sizePx, sizePx)
                CanvasDrawScope().draw(density, layoutDirection, Canvas(bitmap), Size(sizePx.toFloat(), sizePx.toFloat())) {
                    drawRect(IconBackground)
                    val offset = (sizePx - glyphPx) / 2
                    translate(offset, offset) {
                        with(painter) { draw(Size(glyphPx, glyphPx), colorFilter = ColorFilter.tint(IconInk)) }
                    }
                }
                IconCompat.createWithAdaptiveBitmap(bitmap.asAndroidBitmap())
            }
        }
    }
}

/** Reports [tool] as used, so it moves to the top of the launcher's long-press shortcuts. */
@Composable
fun ReportToolUsed(tool: ToolSpec) {
    val context = LocalContext.current
    val icon = ToolShortcuts.rememberIcon(tool)
    LaunchedEffect(tool.id) {
        runCatching {
            val shortcut = ToolShortcuts.build(context, tool, icon())
            // Keep the newest few: drop the oldest tool shortcut before adding a new one.
            val current = ShortcutManagerCompat.getDynamicShortcuts(context).map { it.id }
            if (shortcut.id !in current && current.size >= ToolShortcuts.MAX_TOOL_SHORTCUTS) {
                ShortcutManagerCompat.removeDynamicShortcuts(context, listOf(current.last()))
            }
            ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
        }
    }
}

/** Seeds the launcher shortcuts with [ToolShortcuts.defaults] when the app has none yet. */
@Composable
fun SeedDefaultShortcuts() {
    val context = LocalContext.current
    val tools = remember { ToolShortcuts.defaults.mapNotNull { ToolRegistry.byId(it) } }
    val icons = tools.map { ToolShortcuts.rememberIcon(it) }
    LaunchedEffect(Unit) {
        runCatching {
            if (ShortcutManagerCompat.getDynamicShortcuts(context).isNotEmpty()) return@runCatching
            val shortcuts = tools.zip(icons).take(ToolShortcuts.MAX_TOOL_SHORTCUTS).map { (tool, icon) ->
                ToolShortcuts.build(context, tool, icon())
            }
            ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
        }
    }
}

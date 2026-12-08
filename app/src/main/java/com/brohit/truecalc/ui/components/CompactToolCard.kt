package com.brohit.truecalc.ui.components

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.components.kit.TcDot
import com.brohit.truecalc.ui.components.kit.TcIconButton
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.components.tool.ToolPreviewSurface
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.tools.ToolRegistry
import com.brohit.truecalc.ui.tools.ToolSpec
import com.brohit.truecalc.ui.tools.categoryColors

private val DefaultIconSize = 40.dp
private val KeyMinHeight = 84.dp
private val ChipGlyphSize = 24.dp
private val ChipMinHeight = 40.dp
private val ChipMaxWidth = 200.dp
private val NewDotSize = 6.dp

/**
 * A tool "key" for the Home grid: glyph tile in the category tint and the name underneath,
 * centred. No card and no star: tap opens the tool, long-press (with a haptic tick) opens a
 * small Pin / Unpin menu. A tiny signal dot marks [ToolSpec.isNew].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactToolCard(
    tool: ToolSpec,
    isPinned: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = KeyMinHeight)
                .clip(MaterialTheme.shapes.small)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.action_open),
                    onLongClickLabel = if (isPinned) stringResource(R.string.action_unpin) else stringResource(R.string.action_pin),
                    // combinedClickable already performs the long-press haptic tick.
                    onLongClick = { menuOpen = true },
                    onClick = onClick,
                )
                .padding(horizontal = Spacing.xs, vertical = Spacing.s),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Box {
                ToolIcon(tool = tool, size = Sizes.glyph, shape = MaterialTheme.shapes.small)
                if (tool.isNew) {
                    TcDot(
                        color = TcTheme.colors.signal,
                        size = NewDotSize,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = Spacing.xxs, y = -Spacing.xxs),
                    )
                }
            }
            Text(
                text = stringResource(tool.nameRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (isPinned) stringResource(R.string.action_unpin) else stringResource(R.string.action_pin)) },
                leadingIcon = {
                    Icon(
                        imageVector = if (isPinned) Icons.Outlined.PushPin else Icons.Rounded.PushPin,
                        contentDescription = null,
                    )
                },
                onClick = {
                    menuOpen = false
                    onTogglePin()
                },
            )
        }
    }
}

/** Small pill for horizontal rows (Pinned, Recent): glyph and name on a hairline panel. */
@Composable
fun ToolChip(
    tool: ToolSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = modifier
            .widthIn(max = ChipMaxWidth)
            .heightIn(min = ChipMinHeight)
            .clip(shape)
            .background(TcTheme.colors.panel)
            .border(Sizes.hairline, TcTheme.colors.hairline, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = Spacing.xs, end = Spacing.m, top = Spacing.xs, bottom = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolIcon(tool = tool, size = ChipGlyphSize, shape = MaterialTheme.shapes.extraSmall)
        Spacer(Modifier.width(Spacing.s))
        Text(
            text = stringResource(tool.nameRes),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A tool's glyph on its category's muted tint (the only place category colour is used). */
@Composable
fun ToolIcon(
    tool: ToolSpec,
    modifier: Modifier = Modifier,
    size: Dp = DefaultIconSize,
    shape: Shape = MaterialTheme.shapes.small,
) {
    val (container, content) = categoryColors(tool.category)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(size * 0.6f),
        )
    }
}

/** Pin toggle used wherever a tool can be pinned (filled pin = pinned). */
@Composable
fun PinIconButton(
    isPinned: Boolean,
    toolName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TcIconButton(
        icon = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
        contentDescription = if (isPinned) stringResource(R.string.unpin_tool, toolName) else stringResource(R.string.pin_tool, toolName),
        onClick = onClick,
        modifier = modifier,
        tint = if (isPinned) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@ToolPreviews
@Composable
private fun CompactToolCardPreview() {
    ToolPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            TcPanel(contentPadding = PaddingValues(Spacing.xs)) {
                Row {
                    ToolRegistry.all.take(4).forEach { tool ->
                        CompactToolCard(
                            tool = tool,
                            isPinned = false,
                            onClick = {},
                            onTogglePin = {},
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                ToolChip(tool = ToolRegistry.all[1], onClick = {})
                ToolChip(tool = ToolRegistry.all[6], onClick = {})
            }
        }
    }
}

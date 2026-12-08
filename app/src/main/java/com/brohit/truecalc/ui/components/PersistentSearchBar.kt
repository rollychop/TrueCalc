package com.brohit.truecalc.ui.components

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.components.tool.ToolPreviewSurface
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme

/** Field height shared with the search screen's input. */
internal val SearchFieldHeight = 44.dp

/** Search-field-shaped button that opens the search screen: 44dp hairline panel. */
@Composable
fun PersistentSearchBar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.search_tools_placeholder),
    /** Optional pill at the end ("Ask"), a second, clearer label for the same action. */
    badge: String? = null,
) {
    val shape = MaterialTheme.shapes.small
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SearchFieldHeight)
            .clip(shape)
            .background(TcTheme.colors.panel)
            .border(Sizes.hairline, TcTheme.colors.hairline, shape)
            .clickable(onClickLabel = stringResource(R.string.action_search), role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Sizes.icon),
        )
        Spacer(Modifier.width(Spacing.s))
        Text(
            text = placeholder,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (badge != null) {
            Spacer(Modifier.width(Spacing.s))
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium,
                color = TcTheme.colors.onSignal,
                maxLines = 1,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(TcTheme.colors.signal)
                    .padding(horizontal = Spacing.s, vertical = Spacing.xxs),
            )
        }
    }
}

@ToolPreviews
@Composable
private fun PersistentSearchBarPreview() {
    ToolPreviewSurface {
        PersistentSearchBar(onClick = {}, placeholder = "Search 15 tools", badge = "Ask")
    }
}

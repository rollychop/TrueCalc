package com.brohit.truecalc.ui.components

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.brohit.truecalc.ui.components.kit.TcSectionLabel
import com.brohit.truecalc.ui.components.tool.ToolPreviewSurface
import com.brohit.truecalc.ui.components.tool.ToolPreviews
import com.brohit.truecalc.ui.theme.numberSmall
import com.brohit.truecalc.ui.tools.ToolCategory

/**
 * Quiet Home section label for a [ToolCategory]: name and tool count. No "See all" (categories
 * are small); the label still opens the category for anyone who taps it.
 */
@Composable
fun CategorySectionHeader(
    category: ToolCategory,
    toolCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TcSectionLabel(
        text = stringResource(category.titleRes),
        modifier = modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(onClickLabel = stringResource(R.string.open_category, stringResource(category.titleRes)), role = Role.Button, onClick = onClick),
        trailing = {
            Text(
                text = toolCount.toString(),
                style = MaterialTheme.typography.numberSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    )
}

@ToolPreviews
@Composable
private fun CategorySectionHeaderPreview() {
    ToolPreviewSurface {
        CategorySectionHeader(category = ToolCategory.Finance, toolCount = 5, onClick = {})
    }
}

package com.brohit.truecalc.ui.components

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.brohit.truecalc.ui.components.kit.TcIconButton

/** Back arrow in the kit style (no Material container). */
@Composable
fun BackIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TcIconButton(
        icon = Icons.AutoMirrored.Rounded.ArrowBack,
        contentDescription = stringResource(R.string.action_back),
        onClick = onClick,
        modifier = modifier,
        tint = MaterialTheme.colorScheme.onSurface,
    )
}

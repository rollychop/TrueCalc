package com.brohit.truecalc.ui.components

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.theme.TcTheme

/**
 * Confirm / cancel dialog on a flat panel. The confirm button is filled with
 * [confirmButtonColor] (error by default, for destructive actions); cancel is quiet.
 */
@Composable
fun ConfirmationDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    title: String,
    text: String,
    confirmText: String = stringResource(R.string.action_confirm),
    dismissText: String = stringResource(R.string.action_cancel),
    confirmButtonColor: Color = MaterialTheme.colorScheme.error
) {
    if (show) {
        val scheme = MaterialTheme.colorScheme
        AlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
            text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TcButton(
                    text = confirmText,
                    onClick = onConfirm,
                    style = TcButtonStyle.Ink,
                    containerColor = confirmButtonColor,
                    contentColor = scheme.contentColorFor(confirmButtonColor).takeIf { it != Color.Unspecified }
                        ?: scheme.onPrimary,
                )
            },
            dismissButton = {
                TcButton(text = dismissText, onClick = onDismissRequest, style = TcButtonStyle.Quiet)
            },
            shape = MaterialTheme.shapes.large,
            containerColor = TcTheme.colors.panel,
            titleContentColor = scheme.onSurface,
            textContentColor = scheme.onSurfaceVariant,
            tonalElevation = 0.dp,
        )
    }
}

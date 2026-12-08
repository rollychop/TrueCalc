package com.brohit.truecalc.ui.components

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.components.kit.TcPanel
import com.brohit.truecalc.ui.components.kit.TcSectionLabel
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TrueCalcTheme
import com.brohit.truecalc.ui.theme.numberSmall
import dev.jeziellago.compose.markdowntext.MarkdownText

private val ReleaseNotesMaxHeight = 240.dp
private val ContentMaxWidth = 480.dp

/** Full-screen "update required" gate. */
@Composable
fun UpdateAppScreen(
    onUpdate: () -> Unit,
    onCloseApp: () -> Unit,
    releaseNote: String,
    modifier: Modifier = Modifier,
    versionName: String? = null,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = ContentMaxWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.l),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(Sizes.row)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(Sizes.icon),
                )
            }
            Spacer(Modifier.height(Spacing.l))
            Text(
                text = stringResource(R.string.update_required),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            if (!versionName.isNullOrBlank()) {
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(R.string.update_version, versionName),
                    style = MaterialTheme.typography.numberSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(Spacing.s))
            Text(
                text = stringResource(R.string.update_unsupported),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            if (releaseNote.isNotBlank()) {
                Spacer(Modifier.height(Spacing.l))
                TcSectionLabel(text = stringResource(R.string.update_whats_new))
                TcPanel(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = ReleaseNotesMaxHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(Spacing.m)
                    ) {
                        MarkdownText(
                            markdown = releaseNote,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                        )
                    }
                }
            }

            Spacer(Modifier.height(Spacing.xl))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                TcButton(
                    text = stringResource(R.string.update_now),
                    onClick = onUpdate,
                    style = TcButtonStyle.Ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.row),
                )
                TcButton(
                    text = stringResource(R.string.close_app),
                    onClick = onCloseApp,
                    style = TcButtonStyle.Quiet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.row),
                )
            }
        }
    }
}

@Preview
@Composable
private fun UpdateAppScreenPreview() {
    TrueCalcTheme {
        UpdateAppScreen(
            onUpdate = {},
            onCloseApp = {},
            versionName = "2.4.0",
            releaseNote = """
                - Bug fixes
                - Faster history
                - New dark theme
            """.trimIndent()
        )
    }
}

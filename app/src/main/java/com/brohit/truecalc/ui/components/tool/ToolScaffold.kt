package com.brohit.truecalc.ui.components.tool

import androidx.compose.ui.res.stringResource
import com.brohit.truecalc.R
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.launch
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.domain.model.TextFieldState
import com.brohit.truecalc.ui.components.kit.TcIconButton
import com.brohit.truecalc.ui.components.kit.TcTopBar
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.TrueCalcTheme

/** Content padding shared by [ToolScaffold] and [ToolPreviewColumn]. */
internal val ToolContentPadding = PaddingValues(
    start = Spacing.l,
    end = Spacing.l,
    top = Spacing.xs,
    bottom = Spacing.xl,
)

/**
 * Standard frame for every tool screen: a compact [TcTopBar] with back, favourite, history and
 * an overflow menu (Share, Reset), over a scrolling, keyboard-aware content column with
 * [Spacing.l] side padding and [Spacing.m] between sections.
 *
 * Actions are shown only when their callback (or [shareText]) is provided. Most screens should
 * use [ToolScreen], which wires favourite and history for a registered tool.
 *
 * @param shareText text to share; when null the Share item is disabled (e.g. no result yet).
 * @param scrollable true (default) for a scrolling column. False for fixed layouts that fill the
 *   screen (e.g. a keypad): a non-scrolling column that gets the full remaining height, so
 *   children can use `Modifier.weight`.
 */
/** True while the content is being drawn for a share image: hide edit-only controls then. */
val LocalShareCapture = androidx.compose.runtime.compositionLocalOf { false }

@Composable
fun ToolScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onHistory: (() -> Unit)? = null,
    onReset: (() -> Unit)? = null,
    shareText: String? = null,
    shareLink: () -> String? = { null },
    onAddToHome: (() -> Unit)? = null,
    showShare: Boolean = true,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val tc = TcTheme.colors
    // Records the content column so "Share image" can export it, including the part scrolled off screen.
    val captureLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    var capturing by remember { mutableStateOf(false) }
    val capture = Modifier.drawWithContent {
        captureLayer.record { this@drawWithContent.drawContent() }
        drawLayer(captureLayer)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
    ) {
        TcTopBar(
            title = title,
            onBack = onBack,
            actions = {
                if (onToggleFavorite != null) {
                    TcIconButton(
                        icon = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFavorite) stringResource(R.string.toolbar_remove_favourite) else stringResource(R.string.toolbar_add_favourite),
                        onClick = onToggleFavorite,
                        tint = if (isFavorite) scheme.primary else scheme.onSurfaceVariant,
                    )
                }
                if (onHistory != null) {
                    TcIconButton(
                        icon = Icons.Rounded.History,
                        contentDescription = stringResource(R.string.toolbar_history),
                        onClick = onHistory,
                        tint = scheme.onSurfaceVariant,
                    )
                }
                if (showShare || onReset != null || onAddToHome != null) {
                    ToolOverflowMenu(
                        onShare = if (showShare && shareText != null) {
                            {
                                val link = shareLink()
                                shareResult(context, title, if (link == null) shareText else "$shareText\n\n$link")
                            }
                        } else null,
                        onShareImage = if (showShare && shareText != null) {
                            {
                                scope.launch {
                                    // Redraw once without focus or edit controls, then capture.
                                    focusManager.clearFocus()
                                    capturing = true
                                    val bitmap = try {
                                        androidx.compose.runtime.withFrameNanos { }
                                        androidx.compose.runtime.withFrameNanos { }
                                        captureLayer.toImageBitmap().asAndroidBitmap()
                                    } finally {
                                        capturing = false
                                    }
                                    ShareImage.share(
                                        context = context,
                                        capture = bitmap,
                                        title = title,
                                        text = shareText,
                                        link = shareLink(),
                                        palette = ShareImage.Palette(
                                            background = scheme.background.toArgb(),
                                            text = scheme.onBackground.toArgb(),
                                            muted = scheme.onSurfaceVariant.toArgb(),
                                            accent = tc.signal.toArgb(),
                                        ),
                                    )
                                }
                            }
                        } else null,
                        showShare = showShare,
                        onAddToHome = onAddToHome,
                        onReset = onReset,
                    )
                }
            },
        )

        Column(
            modifier = if (scrollable) {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .then(capture)
                    .padding(ToolContentPadding)
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .then(capture)
                    .padding(ToolContentPadding)
            },
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(LocalShareCapture provides capturing) {
                content()
            }
        }
    }
}

@Composable
private fun ToolOverflowMenu(
    onShare: (() -> Unit)?,
    onShareImage: (() -> Unit)?,
    showShare: Boolean,
    onAddToHome: (() -> Unit)?,
    onReset: (() -> Unit)?,
) {
    var expanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val colors = TcTheme.colors
    Box {
        TcIconButton(
            icon = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.toolbar_more_actions),
            onClick = { expanded = true },
            tint = scheme.onSurfaceVariant,
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.medium,
            containerColor = colors.panel,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(Sizes.hairline, colors.hairline),
        ) {
            if (showShare) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_share_text), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = scheme.onSurfaceVariant)
                    },
                    enabled = onShare != null,
                    onClick = {
                        expanded = false
                        onShare?.invoke()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_share_image), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = scheme.onSurfaceVariant)
                    },
                    enabled = onShareImage != null,
                    onClick = {
                        expanded = false
                        onShareImage?.invoke()
                    },
                )
            }
            if (onAddToHome != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_add_home), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null, tint = scheme.onSurfaceVariant)
                    },
                    onClick = {
                        expanded = false
                        onAddToHome()
                    },
                )
            }
            if (onReset != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.action_reset), style = MaterialTheme.typography.bodyLarge) },
                    leadingIcon = {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = scheme.onSurfaceVariant)
                    },
                    onClick = {
                        expanded = false
                        onReset()
                    },
                )
            }
        }
    }
}

/** Opens the system share sheet with [text]. */
internal fun shareResult(context: Context, subject: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(send, null))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.share_no_app, Toast.LENGTH_SHORT).show()
    }
}

@ToolPreviews
@Composable
private fun ToolScaffoldPreview() {
    TrueCalcTheme {
        ToolScaffold(
            title = "EMI calculator",
            onBack = {},
            isFavorite = true,
            onToggleFavorite = {},
            onHistory = {},
            onReset = {},
            shareText = "EMI: ₹9,650.22",
        ) {
            InputSection {
                NumberField(
                    state = TextFieldState().apply { updateText("1000000") },
                    label = "Loan amount",
                    currency = true,
                )
                NumberField(state = TextFieldState(), label = "Interest rate", suffix = "%")
            }
            ResultHero(label = "Monthly EMI", value = "₹9,650.22", caption = "for 240 months")
            BreakdownSection(rows = breakdownRows("Principal" to "₹10,00,000.00", "Interest" to "₹13,16,052.74"))
        }
    }
}

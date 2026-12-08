package com.brohit.truecalc.ui.components.tool

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import com.brohit.truecalc.ui.theme.forValue
import com.brohit.truecalc.ui.theme.numberDisplay

/** Smallest size the readout number shrinks to before it ellipsizes. */
private val ReadoutMinFontSize = 18.sp
private val ReadoutStep = 2.sp

/**
 * The readout: the one bold element on a tool screen. An inverted ink strip with a short amber
 * signal bar, the [label], the result in Geist Mono (shrinking to stay on one line) and an
 * optional [caption]. Shows [emptyText] while [value] is null/blank. Long-press copies the value.
 *
 * @param label what the number is ("Monthly EMI")
 * @param caption a quiet line under the number ("for 240 months", "Normal weight")
 * @param supporting optional content under the number and caption (e.g. a category chip);
 *   shown only when there is a value. Content colour defaults to the readout text colour.
 */
@Suppress("DEPRECATION") // LocalClipboardManager: simple, synchronous and present in the BOM.
@Composable
fun ResultHero(
    label: String,
    value: String?,
    modifier: Modifier = Modifier,
    caption: String? = null,
    emptyText: String = stringResource(R.string.result_empty_default),
    supporting: (@Composable () -> Unit)? = null,
) {
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val colors = TcTheme.colors
    val hasValue = !value.isNullOrBlank()
    val copiedText = stringResource(R.string.copied_label, label)
    val copyLabel = stringResource(R.string.action_copy)

    val copy: () -> Unit = {
        if (hasValue) {
            clipboard.setText(AnnotatedString(value.orEmpty()))
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            // Android 13+ shows its own clipboard confirmation.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
            }
        }
    }

    CompositionLocalProvider(LocalContentColor provides colors.onReadout) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(colors.readout)
                .pointerInput(hasValue, value) {
                    detectTapGestures(onLongPress = { copy() })
                }
                .semantics(mergeDescendants = true) {
                    if (hasValue) onLongClick(label = copyLabel) { copy(); true }
                }
                .animateContentSize()
                .padding(horizontal = Spacing.l, vertical = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            // Signal accent: the screen's single amber mark.
            Box(
                Modifier
                    .size(width = 20.dp, height = 2.dp)
                    .background(colors.signal)
            )
            Spacer(Modifier.height(Spacing.xxs))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onReadoutMuted,
            )
            if (hasValue) {
                AnimatedContent(
                    targetState = value.orEmpty(),
                    transitionSpec = {
                        fadeIn(tween(durationMillis = 180)) togetherWith fadeOut(tween(durationMillis = 90))
                    },
                    contentAlignment = Alignment.CenterStart,
                    label = "readoutValue",
                ) { shown ->
                    ReadoutNumber(
                        text = shown,
                        style = MaterialTheme.typography.numberDisplay.forValue(shown),
                    )
                }
                if (caption != null) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onReadoutMuted,
                    )
                }
                if (supporting != null) {
                    Box(modifier = Modifier.padding(top = Spacing.s)) { supporting() }
                }
            } else {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onReadoutMuted,
                    modifier = Modifier.padding(top = Spacing.xxs),
                )
            }
        }
    }
}

/** One-line number that steps its font size down (to [ReadoutMinFontSize]) until it fits. */
@Composable
private fun ReadoutNumber(text: String, style: TextStyle) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        val fitted: TextStyle = remember(text, style, maxWidthPx) {
            fitOneLine(text, style, maxWidthPx) { candidate ->
                measurer.measure(
                    text = text,
                    style = candidate,
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(),
                ).size.width
            }
        }
        Text(
            text = text,
            style = fitted,
            color = TcTheme.colors.onReadout,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private inline fun fitOneLine(
    text: String,
    style: TextStyle,
    maxWidthPx: Int,
    measureWidth: (TextStyle) -> Int,
): TextStyle {
    if (text.isEmpty() || maxWidthPx == Constraints.Infinity) return style
    val start: TextUnit = style.fontSize
    if (!start.isSp) return style
    val ratio = if (style.lineHeight.isSp) style.lineHeight.value / start.value else 0f
    var size = start.value
    while (true) {
        val candidate = if (size == start.value) style else style.copy(
            fontSize = size.sp,
            lineHeight = if (ratio > 0f) (size * ratio).sp else style.lineHeight,
        )
        if (measureWidth(candidate) <= maxWidthPx || size - ReadoutStep.value < ReadoutMinFontSize.value) {
            return candidate
        }
        size -= ReadoutStep.value
    }
}

@ToolPreviews
@Composable
private fun ResultHeroPreview() {
    ToolPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            ResultHero(label = "Monthly EMI", value = "₹9,650.22", caption = "for 240 months")
            ResultHero(label = "Maturity value", value = "₹1,23,45,67,890.55", caption = "after 30 years")
            ResultHero(label = "Monthly EMI", value = null, emptyText = "Enter amount to see result")
        }
    }
}

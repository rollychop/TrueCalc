package com.brohit.truecalc.ui.components.tool

import com.brohit.truecalc.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brohit.truecalc.common.Constant
import com.brohit.truecalc.ui.components.kit.TcButton
import com.brohit.truecalc.ui.components.kit.TcButtonStyle
import com.brohit.truecalc.ui.theme.Sizes
import com.brohit.truecalc.ui.theme.Spacing
import com.brohit.truecalc.ui.theme.TcTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** "15 Oct 2026" style used for dates across the tools. */
val ToolDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Constant.IndiaEnglishLocale)

/** "Thu, 15 Oct 2026": a date with its weekday. */
val ToolDateWithDayFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Constant.IndiaEnglishLocale)

/** Formats a date for display with [ToolDateFormatter]. */
fun LocalDate.toToolText(withWeekday: Boolean = false): String =
    format(if (withWeekday) ToolDateWithDayFormatter else ToolDateFormatter)

/** The M3 date picker works in UTC-midnight milliseconds. */
internal fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

internal fun pickerMillisToDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

/**
 * A field-like row showing [date] (or [placeholder] when null); tapping it opens an M3
 * [DatePickerDialog] tinted to the palette. Styled like [NumberField] / [OptionPicker] so forms line up.
 *
 * @param yearRange years the picker offers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    date: LocalDate?,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.date_select_placeholder),
    supportingText: String? = null,
    yearRange: IntRange = 1900..2100,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    val valueText = date?.toToolText(withWeekday = true) ?: placeholder
    val fieldDescription = stringResource(R.string.date_field_cd, label, valueText)

    val scheme = MaterialTheme.colorScheme
    val colors = TcTheme.colors

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        ToolFieldLabel(label)
        ToolFieldFrame(
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.date_change_cd, label)) { showDialog = true }
                .semantics { contentDescription = fieldDescription },
            endPadding = Spacing.m,
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyLarge,
                color = if (date != null) scheme.onSurface else scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = scheme.onSurfaceVariant,
                modifier = Modifier.size(Sizes.icon),
            )
        }
        if (supportingText != null) {
            ToolFieldHelper(supportingText)
        }
    }

    if (showDialog) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: LocalDate.now()).toPickerMillis(),
            yearRange = yearRange,
        )
        val pickerColors = DatePickerDefaults.colors(
            containerColor = colors.panel,
            titleContentColor = scheme.onSurfaceVariant,
            headlineContentColor = scheme.onSurface,
            weekdayContentColor = scheme.onSurfaceVariant,
            subheadContentColor = scheme.onSurfaceVariant,
            navigationContentColor = scheme.onSurface,
            yearContentColor = scheme.onSurface,
            currentYearContentColor = scheme.primary,
            selectedYearContentColor = scheme.onPrimary,
            selectedYearContainerColor = scheme.primary,
            dayContentColor = scheme.onSurface,
            selectedDayContentColor = scheme.onPrimary,
            selectedDayContainerColor = scheme.primary,
            todayContentColor = scheme.primary,
            todayDateBorderColor = scheme.primary,
            dividerColor = colors.hairline,
        )
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TcButton(
                    text = stringResource(R.string.action_ok),
                    onClick = {
                        pickerState.selectedDateMillis?.let { onDateChange(pickerMillisToDate(it)) }
                        showDialog = false
                    },
                    enabled = pickerState.selectedDateMillis != null,
                    modifier = Modifier.padding(end = Spacing.s),
                )
            },
            dismissButton = {
                TcButton(text = stringResource(R.string.action_cancel), onClick = { showDialog = false }, style = TcButtonStyle.Quiet)
            },
            shape = MaterialTheme.shapes.large,
            tonalElevation = 0.dp,
            colors = pickerColors,
        ) {
            DatePicker(state = pickerState, colors = pickerColors)
        }
    }
}

@ToolPreviews
@Composable
private fun DateFieldPreview() {
    ToolPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            DateField(label = "Date of birth", date = LocalDate.of(1990, 5, 15), onDateChange = {})
            DateField(
                label = "As of",
                date = null,
                onDateChange = {},
                supportingText = "Defaults to today",
            )
        }
    }
}

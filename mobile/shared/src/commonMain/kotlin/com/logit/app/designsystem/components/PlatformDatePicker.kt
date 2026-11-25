package com.logit.app.designsystem.components

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate

/**
 * Native date picker (002 research R9): Android `DatePickerDialog`, iOS `UIDatePicker` in the
 * wheels style. Shown while composed; [onPicked] or [onDismiss] closes it.
 */
@Composable
expect fun PlatformDatePicker(
    initial: LocalDate,
    maxDate: LocalDate,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    minDate: LocalDate = LocalDate(1900, 1, 1),
    title: String = "Date of birth",
)

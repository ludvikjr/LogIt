package com.logit.app.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import kotlinx.datetime.LocalDate

/** Design-system wheel picker; the system `DatePickerDialog` does not match the design (research R9). */
@Composable
actual fun PlatformDatePicker(
    initial: LocalDate,
    maxDate: LocalDate,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    WheelDatePickerSheet(
        title = "Date of birth",
        initial = initial,
        maxDate = maxDate,
        onPicked = onPicked,
        onDismiss = onDismiss,
        // Edge to edge, so the panel reaches the bottom of the screen under the navigation bar.
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    )
}

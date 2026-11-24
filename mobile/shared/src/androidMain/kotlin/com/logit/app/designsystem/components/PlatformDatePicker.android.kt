package com.logit.app.designsystem.components

import android.app.DatePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

@Composable
actual fun PlatformDatePicker(
    initial: LocalDate,
    maxDate: LocalDate,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val picked = rememberUpdatedState(onPicked)
    val dismissed = rememberUpdatedState(onDismiss)
    DisposableEffect(initial, maxDate) {
        var chosen = false
        // DatePickerDialog months are 0-based.
        val dialog = DatePickerDialog(
            context,
            { _, year, month, day ->
                chosen = true
                picked.value(LocalDate(year, month + 1, day))
            },
            initial.year,
            initial.month.ordinal,
            initial.day,
        )
        dialog.datePicker.maxDate = maxDate.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        dialog.setOnDismissListener { if (!chosen) dismissed.value() }
        dialog.show()
        onDispose { dialog.setOnDismissListener(null); dialog.dismiss() }
    }
}

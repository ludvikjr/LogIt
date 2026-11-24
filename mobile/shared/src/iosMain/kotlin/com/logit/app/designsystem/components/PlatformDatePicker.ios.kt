package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.logit.app.designsystem.theme.LogItTheme
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.timeZoneForSecondsFromGMT
import platform.UIKit.UIColor
import platform.UIKit.UIDatePicker
import platform.UIKit.UIDatePickerMode
import platform.UIKit.UIDatePickerStyle
import kotlin.time.Instant

/** `UIDatePicker` (wheels) in a bottom panel with "Cancel" and "Done". Dates are handled in UTC. */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformDatePicker(
    initial: LocalDate,
    maxDate: LocalDate,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LogItTheme.colors
    val surface = colors.bgSurface
    val picker = remember {
        UIDatePicker().apply {
            // The picker is transparent by default; without a background the screen below shows through.
            backgroundColor = UIColor.colorWithRed(surface.red.toDouble(), surface.green.toDouble(), surface.blue.toDouble(), 1.0)
            opaque = true
            datePickerMode = UIDatePickerMode.UIDatePickerModeDate
            preferredDatePickerStyle = UIDatePickerStyle.UIDatePickerStyleWheels
            timeZone = NSTimeZone.timeZoneForSecondsFromGMT(0)
            maximumDate = maxDate.toNSDate()
            setDate(initial.toNSDate(), animated = false)
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().clickable(onClick = onDismiss), contentAlignment = Alignment.BottomCenter) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(colors.bgSurface)
                    .clickable(enabled = false) {}
                    .navigationBarsPadding()
                    .padding(16.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    LogItText(
                        "Cancel",
                        LogItTheme.typography.bodyStrong,
                        colors.textSecondary,
                        Modifier.clickable(role = Role.Button, onClick = onDismiss),
                    )
                    LogItText(
                        "Done",
                        LogItTheme.typography.bodyStrong,
                        colors.accentPrimary,
                        Modifier.clickable(role = Role.Button) { onPicked(picker.date.toLocalDate()) },
                    )
                }
                UIKitView(factory = { picker }, modifier = Modifier.fillMaxWidth().height(216.dp))
            }
        }
    }
}

private fun LocalDate.toNSDate(): NSDate =
    NSDate.dateWithTimeIntervalSince1970(atStartOfDayIn(TimeZone.UTC).epochSeconds.toDouble())

private fun NSDate.toLocalDate(): LocalDate =
    Instant.fromEpochSeconds(timeIntervalSince1970.toLong()).toLocalDateTime(TimeZone.UTC).date

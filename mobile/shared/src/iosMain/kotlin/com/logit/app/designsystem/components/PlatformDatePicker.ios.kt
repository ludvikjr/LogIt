package com.logit.app.designsystem.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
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
import platform.UIKit.NSLayoutConstraint
import platform.UIKit.UIAction
import platform.UIKit.UIApplication
import platform.UIKit.UIBarButtonItem
import platform.UIKit.UIBarButtonItemStyle
import platform.UIKit.UIColor
import platform.UIKit.UIDatePicker
import platform.UIKit.UIDatePickerMode
import platform.UIKit.UIDatePickerStyle
import platform.UIKit.UINavigationController
import platform.UIKit.UISheetPresentationControllerDetent
import platform.UIKit.UIViewController
import platform.UIKit.modalInPresentation
import platform.UIKit.navigationItem
import platform.UIKit.sheetPresentationController
import platform.UIKit.systemBackgroundColor
import kotlin.time.Instant

/**
 * Native `UIDatePicker` (wheels) in a half-height iOS sheet with "Cancel" and "Done" (research R9).
 * It is presented by UIKit above the Compose UI, so nothing of the screen below shows through.
 * Dates are handled in UTC so the chosen day never shifts with the time zone.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun PlatformDatePicker(
    initial: LocalDate,
    maxDate: LocalDate,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    minDate: LocalDate,
    title: String,
) {
    val picked = rememberUpdatedState(onPicked)
    val dismissed = rememberUpdatedState(onDismiss)
    val accent = LogItTheme.colors.accentPrimary

    DisposableEffect(initial, minDate, maxDate) {
        val picker = UIDatePicker().apply {
            datePickerMode = UIDatePickerMode.UIDatePickerModeDate
            preferredDatePickerStyle = UIDatePickerStyle.UIDatePickerStyleWheels
            timeZone = NSTimeZone.timeZoneForSecondsFromGMT(0)
            minimumDate = minDate.toNSDate()
            maximumDate = maxDate.toNSDate()
            setDate(initial.toNSDate(), animated = false)
            translatesAutoresizingMaskIntoConstraints = false
        }
        val content = UIViewController().apply {
            this.title = title
            view.backgroundColor = UIColor.systemBackgroundColor
            view.addSubview(picker)
            NSLayoutConstraint.activateConstraints(
                listOf(
                    picker.topAnchor.constraintEqualToAnchor(view.safeAreaLayoutGuide.topAnchor),
                    picker.leadingAnchor.constraintEqualToAnchor(view.safeAreaLayoutGuide.leadingAnchor),
                    picker.trailingAnchor.constraintEqualToAnchor(view.safeAreaLayoutGuide.trailingAnchor),
                ),
            )
            navigationItem.leftBarButtonItem = UIBarButtonItem(
                primaryAction = UIAction.actionWithTitle("Cancel", null, null) { _ -> dismissed.value() },
            )
            navigationItem.rightBarButtonItem = UIBarButtonItem(
                primaryAction = UIAction.actionWithTitle("Done", null, null) { _ -> picked.value(picker.date.toLocalDate()) },
            ).apply { style = UIBarButtonItemStyle.UIBarButtonItemStyleDone }
        }
        val sheet = UINavigationController(rootViewController = content).apply {
            navigationBar.tintColor = UIColor.colorWithRed(
                accent.red.toDouble(), accent.green.toDouble(), accent.blue.toDouble(), 1.0,
            )
            sheetPresentationController?.detents = listOf(UISheetPresentationControllerDetent.mediumDetent())
            // Closing goes only through Cancel or Done, so the Compose state always follows.
            modalInPresentation = true
        }
        topViewController()?.presentViewController(sheet, animated = true, completion = null)

        onDispose {
            if (sheet.presentingViewController != null) sheet.dismissViewControllerAnimated(true, completion = null)
        }
    }
}

/** The view controller currently on top, from which the sheet is presented. */
private fun topViewController(): UIViewController? {
    @Suppress("DEPRECATION")
    var top = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}

private fun LocalDate.toNSDate(): NSDate =
    NSDate.dateWithTimeIntervalSince1970(atStartOfDayIn(TimeZone.UTC).epochSeconds.toDouble())

private fun NSDate.toLocalDate(): LocalDate =
    Instant.fromEpochSeconds(timeIntervalSince1970.toLong()).toLocalDateTime(TimeZone.UTC).date

package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.logit.app.designsystem.theme.LogItTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.math.abs

private val MONTH_NAMES = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

private val ITEM_HEIGHT: Dp = 40.dp
private const val VISIBLE_ITEMS = 5

/** Number of days of [month] (1–12) in [year]. */
internal fun daysInMonth(year: Int, month: Int): Int =
    LocalDate(year, month, 1).plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1)).day

/** The date of [year], [month] and [day], with the day limited to the month and the result to [minDate]–[maxDate]. */
internal fun clampedDate(year: Int, month: Int, day: Int, maxDate: LocalDate, minDate: LocalDate = EARLIEST): LocalDate {
    val date = LocalDate(year, month, day.coerceIn(1, daysInMonth(year, month)))
    return date.coerceIn(minDate, maxDate)
}

internal val EARLIEST = LocalDate(1900, 1, 1)

/**
 * Date picker of the design system (002 research R9): a bottom panel on `bg/surface` with
 * "Cancel", [title] and "Done" and three wheels (day, month, year) with the selected row on
 * `bg/inset`, in the layout of the iOS wheel picker. Years run from [minDate] to [maxDate].
 */
@Composable
fun WheelDatePickerSheet(
    title: String,
    initial: LocalDate,
    maxDate: LocalDate,
    onPicked: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    minDate: LocalDate = EARLIEST,
    /** Platforms may let the panel reach under the system bars (Android `decorFitsSystemWindows`). */
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
) {
    val colors = LogItTheme.colors
    val start = initial.coerceIn(minDate, maxDate)
    var year by remember { mutableStateOf(start.year) }
    var month by remember { mutableStateOf(start.month.ordinal + 1) }
    var day by remember { mutableStateOf(start.day) }
    val years = remember(minDate, maxDate) { (minDate.year..maxDate.year).toList() }

    Dialog(onDismissRequest = onDismiss, properties = properties) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Appear(SheetPanelEnter) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(colors.bgSurface)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        LogItText(
                            "Cancel",
                            LogItTheme.typography.bodyStrong,
                            colors.textSecondary,
                            Modifier.clickable(role = Role.Button, onClick = onDismiss).padding(4.dp),
                        )
                        LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary, Modifier.weight(1f), TextAlign.Center)
                        LogItText(
                            "Done",
                            LogItTheme.typography.bodyStrong,
                            colors.accentPrimary,
                            Modifier.clickable(role = Role.Button) { onPicked(clampedDate(year, month, day, maxDate, minDate)) }.padding(4.dp),
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(ITEM_HEIGHT * VISIBLE_ITEMS), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth().height(ITEM_HEIGHT).clip(RoundedCornerShape(12.dp)).background(colors.bgInset))
                        Row(Modifier.fillMaxSize()) {
                            Wheel(
                                items = (1..daysInMonth(year, month)).map(Int::toString),
                                selected = day - 1,
                                onSelected = { day = it + 1 },
                                label = "Day",
                                modifier = Modifier.weight(0.8f),
                            )
                            Wheel(
                                items = MONTH_NAMES,
                                selected = month - 1,
                                onSelected = { month = it + 1 },
                                label = "Month",
                                modifier = Modifier.weight(1.6f),
                            )
                            Wheel(
                                items = years.map(Int::toString),
                                selected = years.indexOf(year).coerceAtLeast(0),
                                onSelected = { year = years[it] },
                                label = "Year",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One snapping wheel; the row in the middle of the wheel is the selected value. */
@Composable
private fun Wheel(items: List<String>, selected: Int, onSelected: (Int) -> Unit, label: String, modifier: Modifier) {
    val colors = LogItTheme.colors
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected.coerceIn(0, items.lastIndex))
    val itemHeightPx = with(LocalDensity.current) { ITEM_HEIGHT.toPx() }
    val select by rememberUpdatedState(onSelected)
    val lastIndex by rememberUpdatedState(items.lastIndex)

    fun centered(): Int {
        val next = if (state.firstVisibleItemScrollOffset > itemHeightPx / 2) 1 else 0
        return (state.firstVisibleItemIndex + next).coerceIn(0, lastIndex)
    }

    // The selected value follows the wheel once it settles.
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling -> if (!scrolling) select(centered()) }
    }
    // Keeps the wheel in range when its list gets shorter (e.g. 31 → 28 days).
    LaunchedEffect(items.size) {
        if (state.firstVisibleItemIndex > items.lastIndex) {
            state.scrollToItem(items.lastIndex)
            select(items.lastIndex)
        }
    }

    LazyColumn(
        state = state,
        flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Center),
        contentPadding = PaddingValues(vertical = ITEM_HEIGHT * (VISIBLE_ITEMS / 2)),
        modifier = modifier.fillMaxSize().semantics { contentDescription = label },
    ) {
        itemsIndexed(items) { index, item ->
            val distance = abs(index - centered())
            Box(Modifier.fillMaxWidth().height(ITEM_HEIGHT), contentAlignment = Alignment.Center) {
                LogItText(
                    item,
                    if (distance == 0) LogItTheme.typography.title2 else LogItTheme.typography.body,
                    if (distance == 0) colors.textPrimary else colors.textTertiary,
                    Modifier.graphicsLayer { alpha = (1f - 0.3f * distance).coerceAtLeast(0.25f) },
                )
            }
        }
    }
}

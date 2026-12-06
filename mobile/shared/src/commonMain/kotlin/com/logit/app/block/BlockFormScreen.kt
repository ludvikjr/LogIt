package com.logit.app.block

import com.logit.app.designsystem.components.LoadingIndicator
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.core.format.Dates
import com.logit.app.designsystem.components.BannerTone
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.DetailsPickerRow
import com.logit.app.designsystem.components.DetailsRow
import com.logit.app.profile.ClientDetailsTexts
import com.logit.app.designsystem.components.EmptyState
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.InfoBanner
import com.logit.app.designsystem.components.ListSection
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItDialog
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.PlatformDatePicker
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.Stepper
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_alert_14
import com.logit.app.resources.ic_calendar_14
import com.logit.app.resources.ic_calendar_18
import com.logit.app.resources.ic_check_20
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_clock_18
import com.logit.app.resources.ic_copy_18
import com.logit.app.resources.ic_dumbbell_20
import com.logit.app.resources.ic_dumbbell_28
import com.logit.app.resources.ic_edit_18
import com.logit.app.resources.ic_filter_20
import com.logit.app.resources.ic_heart_20
import com.logit.app.resources.ic_plus_18
import com.logit.app.resources.ic_trash_26
import com.logit.app.resources.ic_user_18
import com.logit.app.resources.ic_weight_20
import com.logit.app.resources.ic_zap_20
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.plus

/** Icons of the workout rows, by position, as in the Figma frames (153:11194). */
internal val WORKOUT_ICONS = listOf(Res.drawable.ic_dumbbell_20, Res.drawable.ic_weight_20, Res.drawable.ic_zap_20, Res.drawable.ic_heart_20)

/**
 * The block form in its three modes (FR-007 – FR-009, FR-026, FR-028, FR-038): "New block"
 * (Figma 153:11358, 333:13654), the copied block (153:11194) and "Edit block" with the weeks
 * (153:11525). Leaving with changes asks first (FR-032a, 336:13674).
 */
@Composable
fun BlockFormScreen(
    viewModel: BlockEditorViewModel,
    onLeave: () -> Unit,
    onOpenWorkout: () -> Unit,
    onAdjust: () -> Unit,
    onOpenClientDetails: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LogItTheme.colors
    var confirmLeave by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    val back = { if (viewModel.hasUnsavedChanges) confirmLeave = true else onLeave() }
    BackHandlerCompat(enabled = true, onBack = back)

    if (state.saved) {
        onLeave()
        return
    }
    val draft = state.draft
    val title = when (draft?.mode) {
        DraftMode.EDIT -> "Edit block"
        else -> "New block"
    }
    LogItScreen(
        spacing = 16.dp,
        footer = if (draft != null && draft.mode != DraftMode.EDIT) {
            {
                if (state.saveFailed) FieldMessage(BlockTexts.SAVE_FAILED, isError = true)
                state.errors.general?.let { FieldMessage(it, isError = true) }
                LogItButton(if (state.saveFailed) "Try again" else "Create block", viewModel::save, icon = Res.drawable.ic_check_20, loading = state.saving)
            }
        } else if (draft != null) {
            {
                if (state.saveFailed) FieldMessage(BlockTexts.SAVE_FAILED, isError = true)
                state.errors.general?.let { FieldMessage(it, isError = true) }
            }
        } else {
            null
        },
    ) {
        LogItTopBar(title, back, onConfirm = if (draft != null) viewModel::save else null, confirmEnabled = !state.saving)
        if (state.loadFailed) {
            FieldMessage(BlockTexts.LOAD_FAILED, isError = true)
            LogItButton("Try again", viewModel::load, style = ButtonStyle.Secondary)
        }
        if (draft == null) {
            if (!state.loadFailed) LoadingIndicator()
            return@LogItScreen
        }
        val errors = state.errors

        draft.copiedFrom?.let { InfoBanner("Copied from $it. Change anything before creating the block.", Res.drawable.ic_copy_18) }

        ListSection("Block") {
            NameRow(draft.name, errors.name, viewModel::onName)
            LogItDivider()
            val details = state.clientDetails
            if (details != null && draft.mode != DraftMode.EDIT) {
                ClientRow(state.clientName, ClientDetailsTexts.summary(details, ClientDetailsTexts.today()), onOpenClientDetails)
            } else {
                DetailsPickerRow("Client", Res.drawable.ic_user_18, state.clientName, onClick = null)
            }
            LogItDivider()
            DetailsPickerRow(
                "Start date",
                Res.drawable.ic_calendar_18,
                Dates.long(draft.startDate),
                onClick = if (draft.startLocked) null else ({ pickDate = true }),
                error = errors.startDate,
                chevron = !draft.startLocked,
            )
            LogItDivider()
            DetailsRow("Length", Res.drawable.ic_clock_18, error = errors.weeks) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                    Stepper(
                        value = draft.weeks.toString(),
                        suffix = if (draft.weeks == 1) "week" else "weeks",
                        onDecrease = { viewModel.onWeeks(-1) },
                        onIncrease = { viewModel.onWeeks(1) },
                        canDecrease = state.canDecreaseWeeks,
                        canIncrease = state.canIncreaseWeeks,
                        label = "length",
                    )
                }
            }
        }
        errors.name?.let { ErrorLine(it) }

        if (draft.workouts.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle("Workouts each week")
                EmptyState(
                    icon = Res.drawable.ic_dumbbell_28,
                    text = "No workouts yet. Add the workouts ${state.clientName} should repeat every week.",
                    error = errors.workouts != null,
                ) {
                    LogItButton("Add workout", { viewModel.newWorkout(); onOpenWorkout() }, style = ButtonStyle.Secondary, icon = Res.drawable.ic_plus_18)
                }
                errors.workouts?.let { ErrorLine(it) }
            }
        } else {
            ListSection("Workouts each week") {
                draft.workouts.forEachIndexed { i, w ->
                    WorkoutRow(w, i, error = errors.workoutErrors[w.id] ?: w.exercises.firstNotNullOfOrNull { errors.exerciseErrors[it.id] }) {
                        viewModel.editWorkout(w.id); onOpenWorkout()
                    }
                    LogItDivider()
                }
                AddRow("Add workout") { viewModel.newWorkout(); onOpenWorkout() }
            }
            if (draft.mode == DraftMode.EDIT) HelperText("The client completes each workout once per week, in any order.")
        }

        if (draft.mode == DraftMode.COPY) {
            ListSection("Adjust copied values") {
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onAdjust).padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(Res.drawable.ic_filter_20, colors.accentSecondary, colors.accentSecondarySoft, 40.dp, 20.dp, 12.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LogItText("Adjust exercises", LogItTheme.typography.bodyStrong, colors.textPrimary)
                        LogItText("Change values, replace, remove or add exercises", LogItTheme.typography.caption, colors.textSecondary)
                    }
                    if (draft.changeCount > 0) {
                        StatusChip("${draft.changeCount} ${if (draft.changeCount == 1) "change" else "changes"}", colors.accentSecondary, colors.textOnSecondary)
                    }
                    LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
                }
            }
            HelperText("Shift weight, RPE, sets or reps for individual exercises. Everything else stays as copied.")
        }

        if (draft.mode == DraftMode.EDIT && state.weekOverview.isNotEmpty()) {
            ListSection("Weeks") {
                state.weekOverview.forEachIndexed { i, week ->
                    WeekRow(week)
                    if (i < state.weekOverview.lastIndex) LogItDivider()
                }
            }
        }
    }

    if (pickDate && draft != null && draft.minStartDate != null) {
        PlatformDatePicker(
            initial = draft.startDate,
            maxDate = draft.minStartDate.plus(DatePeriod(years = 2)),
            minDate = draft.minStartDate,
            title = "Start date",
            onPicked = { viewModel.onStartDate(it); pickDate = false },
            onDismiss = { pickDate = false },
        )
    }
    if (confirmLeave) {
        DiscardChangesDialog(onDiscard = { confirmLeave = false; onLeave() }, onKeep = { confirmLeave = false })
    }
}

/** Name row of the block card with inline editing and the "Untitled block" placeholder. */
@Composable
private fun NameRow(name: String, error: String?, onName: (String) -> Unit) {
    val colors = LogItTheme.colors
    DetailsRow("Name", Res.drawable.ic_edit_18, error = error, showErrorText = false) {
        BasicTextField(
            value = name,
            onValueChange = onName,
            singleLine = true,
            textStyle = LogItTheme.typography.bodyStrong.copy(color = if (error != null) colors.statusDanger else colors.textPrimary, textAlign = TextAlign.End),
            cursorBrush = SolidColor(colors.accentPrimary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.CenterEnd) {
                    if (name.isEmpty()) {
                        LogItText("Untitled block", LogItTheme.typography.bodyStrong, if (error != null) colors.statusDanger else colors.textTertiary, textAlign = TextAlign.End)
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
internal fun WorkoutRow(workout: DraftWorkout, index: Int, error: String? = null, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(
            WORKOUT_ICONS[index % WORKOUT_ICONS.size],
            if (error != null) colors.statusDanger else colors.accentPrimary,
            if (error != null) colors.statusDangerSoft else colors.accentPrimarySoft,
            40.dp, 20.dp, 12.dp,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(workout.name.ifBlank { "Untitled workout" }, LogItTheme.typography.bodyStrong, colors.textPrimary)
            LogItText(error ?: BlockTexts.workoutCounts(workout), LogItTheme.typography.caption, if (error != null) colors.statusDanger else colors.textSecondary)
        }
        LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
    }
}

/** "Add workout" / "Add exercise" row in accent text (Figma 153:11194). */
@Composable
internal fun AddRow(text: String, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogItIcon(Res.drawable.ic_plus_18, colors.accentPrimary, Modifier.size(18.dp))
        LogItText(text, LogItTheme.typography.bodyStrong, colors.accentPrimary)
    }
}

/** Week row of the block editor: "W1", "Week 1 · Nov 2 – 8", "N of M" or "Upcoming" (Figma 153:11525). */
@Composable
private fun WeekRow(week: WeekStatus) {
    val colors = LogItTheme.colors
    val upcoming = week.status == "UPCOMING"
    val current = week.status == "CURRENT"
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Box(
            Modifier
                .size(36.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(
                    when {
                        current -> colors.accentSecondary
                        upcoming -> colors.bgInset
                        else -> colors.accentPrimarySoft
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            LogItText(
                "W${week.number}",
                LogItTheme.typography.captionStrong,
                when {
                    current -> colors.textOnSecondary
                    upcoming -> colors.textTertiary
                    else -> colors.accentPrimary
                },
            )
        }
        LogItText(
            "Week ${week.number} · ${BlockTexts.dateRange(week.startDate, week.endDate)}",
            LogItTheme.typography.body,
            if (upcoming) colors.textTertiary else colors.textPrimary,
            Modifier.weight(1f),
        )
        if (upcoming) {
            StatusChip("Upcoming", colors.bgInset, colors.textSecondary, Res.drawable.ic_calendar_14)
        } else {
            StatusChip("${week.done} of ${week.planned}", colors.accentPrimarySoft, colors.accentPrimary)
        }
    }
}

@Composable
internal fun SectionTitle(text: String) {
    LogItText(text.uppercase(), LogItTheme.typography.overline, LogItTheme.colors.textSecondary, Modifier.padding(horizontal = 4.dp))
}

@Composable
internal fun HelperText(text: String) {
    LogItText(text, LogItTheme.typography.caption, LogItTheme.colors.textTertiary, Modifier.fillMaxWidth().padding(horizontal = 4.dp))
}

/** Error caption with `icon/alert` in `status/danger` (Figma 333:13654). */
@Composable
internal fun ErrorLine(text: String) {
    val colors = LogItTheme.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        LogItIcon(Res.drawable.ic_alert_14, colors.statusDanger, Modifier.size(14.dp))
        LogItText(text, LogItTheme.typography.caption, colors.statusDanger, Modifier.weight(1f))
    }
}

/** "Discard changes?" (Figma 336:13674, FR-032a). */
@Composable
fun DiscardChangesDialog(onDiscard: () -> Unit, onKeep: () -> Unit, text: String = "Your changes to this block won't be saved.") {
    LogItDialog(
        title = "Discard changes?",
        text = text,
        confirmText = "Discard changes",
        onConfirm = onDiscard,
        dismissText = "Keep editing",
        onDismiss = onKeep,
        icon = Res.drawable.ic_trash_26,
    )
}

/** Banner above a superset with a mismatch (Figma 415:16007). */
@Composable
internal fun MismatchBanner() = InfoBanner(BlockTexts.SUPERSET_BANNER, Res.drawable.ic_alert_14, tone = BannerTone.DANGER)

/**
 * The "Client" row of a new or copied block (Figma 421:16679, 012 FR-007): the client's name with
 * "{n} years · {h} cm · {w} kg" under it and a chevron; opens the sheet "Client details".
 */
@Composable
private fun ClientRow(name: String, summary: String, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    DetailsRow("Client", Res.drawable.ic_user_18, onClick = onClick) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(name, LogItTheme.typography.bodyStrong, colors.textPrimary, textAlign = TextAlign.End)
            LogItText(summary, LogItTheme.typography.caption, colors.textSecondary, textAlign = TextAlign.End)
        }
        LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
    }
}

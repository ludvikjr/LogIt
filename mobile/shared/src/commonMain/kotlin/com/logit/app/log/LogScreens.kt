package com.logit.app.log

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.block.BackHandlerCompat
import com.logit.app.block.BlockTexts
import com.logit.app.block.Exercise
import com.logit.app.block.ExerciseFilterContent
import com.logit.app.block.ExercisePickerContent
import com.logit.app.block.typeIcon
import com.logit.app.core.format.Dates
import com.logit.app.designsystem.components.Appear
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.ContentSectionTitle
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.InfoBanner
import com.logit.app.designsystem.components.LabeledField
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItDialog
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItSheet
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.MenuItem
import com.logit.app.designsystem.components.NumberField
import com.logit.app.designsystem.components.PlatformDatePicker
import com.logit.app.designsystem.components.PopoverMenu
import com.logit.app.designsystem.components.RadioRow
import com.logit.app.designsystem.components.SectionHeader
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.TextArea
import com.logit.app.designsystem.components.initialsOf
import com.logit.app.designsystem.theme.LogItEffects.floatShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.progress.ProgressTarget
import com.logit.app.resources.Res
import com.logit.app.resources.ic_activity_15
import com.logit.app.resources.ic_alert_18
import com.logit.app.resources.ic_calendar_18
import com.logit.app.resources.ic_check_20
import com.logit.app.resources.ic_clock_14
import com.logit.app.resources.ic_flame_14
import com.logit.app.resources.ic_gauge_15
import com.logit.app.resources.ic_message_15
import com.logit.app.resources.ic_moon_18
import com.logit.app.resources.ic_play_20
import com.logit.app.resources.ic_send_18
import com.logit.app.resources.ic_send_20
import com.logit.app.resources.ic_swap_15
import com.logit.app.resources.ic_swap_18
import com.logit.app.resources.ic_trash_24
import com.logit.app.resources.ic_upload_18
import com.logit.app.resources.ic_video_15
import com.logit.app.resources.ic_video_18
import com.logit.app.resources.ic_x_14
import com.logit.app.resources.ic_zap_15
import com.logit.app.video.AddVideoButton
import com.logit.app.video.VideoRow
import com.logit.app.video.VideoRules
import com.logit.app.video.rememberVideoPicker
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** "Nov 16, 2026" */
private fun longDate(date: LocalDate) = Dates.long(date)

/** "9:28 AM" in the device time zone. */
internal fun clockTime(instant: Instant): String {
    val t = instant.toLocalDateTime(TimeZone.currentSystemDefault())
    val hour = if (t.hour % 12 == 0) 12 else t.hour % 12
    return "$hour:${t.minute.toString().padStart(2, '0')} ${if (t.hour < 12) "AM" else "PM"}"
}

@Composable
private fun SectionLabel(text: String, icon: org.jetbrains.compose.resources.DrawableResource) {
    val colors = LogItTheme.colors
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, 28.dp, 15.dp, 9.dp)
        LogItText(text, LogItTheme.typography.bodyStrong, colors.textPrimary)
    }
}

@Composable
private fun Hint(text: String) {
    LogItText(text, LogItTheme.typography.caption, LogItTheme.colors.textTertiary, Modifier.fillMaxWidth().padding(horizontal = 4.dp))
}

/**
 * "Before you start" (Figma 146:10494, 354:14667; 006 FR-004 – FR-007): date, sleep and the optional
 * pain and other factors. The answers are health data and stay on the device until the save.
 */
@Composable
fun CheckInSheet(viewModel: WorkoutLogViewModel, personName: String, onClose: () -> Unit, onStarted: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LogItTheme.colors
    val w = state.workout
    var date by remember { mutableStateOf(w.date) }
    var sleep by remember { mutableStateOf("") }
    var pain by remember { mutableStateOf("") }
    var other by remember { mutableStateOf("") }
    var pickDate by remember { mutableStateOf(false) }
    val sleepValid = sleep.isBlank() || parseSleep(sleep) != null
    LogItSheet(
        title = "Before you start",
        onClose = onClose,
        footer = { LogItButton("Start workout", { if (viewModel.start(sleep, pain, other, date)) onStarted() }, enabled = sleepValid, icon = Res.drawable.ic_play_20) },
    ) {
        Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusChip(w.workoutName, colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_zap_15)
            LogItText("A quick check-in for $personName before the workout starts.", LogItTheme.typography.body, colors.textSecondary)
        }
        w.loggingFor?.let { LoggingForBanner(it.clientName, w.coachName, w.weekNumber) }
        LogItCard {
            Row(Modifier.fillMaxWidth().clickable(role = Role.Button, enabled = w.minDate < w.maxDate) { pickDate = true }.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(Res.drawable.ic_calendar_18, colors.accentPrimary, colors.accentPrimarySoft, 36.dp, 18.dp, 11.dp)
                LogItText("Date", LogItTheme.typography.bodyStrong, colors.textPrimary, Modifier.weight(1f))
                StatusChip(longDate(date), colors.bgInset, colors.textPrimary)
            }
            LogItDivider()
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTile(Res.drawable.ic_moon_18, colors.accentPrimary, colors.accentPrimarySoft, 36.dp, 18.dp, 11.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LogItText("Sleep last night", LogItTheme.typography.bodyStrong, colors.textPrimary)
                    LogItText("Hours, 0–24", LogItTheme.typography.caption, colors.textSecondary)
                }
                BasicTextField(
                    value = sleep,
                    onValueChange = { sleep = ActiveWorkout.numeric(it).take(4) },
                    singleLine = true,
                    textStyle = LogItTheme.typography.bodyStrong.copy(color = colors.textPrimary, textAlign = TextAlign.End),
                    cursorBrush = SolidColor(colors.accentPrimary),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.width(76.dp).semantics { contentDescription = "Sleep hours" },
                    decorationBox = { inner ->
                        Row(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(colors.bgInset).padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                                if (sleep.isEmpty()) LogItText("–", LogItTheme.typography.bodyStrong, colors.textTertiary)
                                inner()
                            }
                            LogItText("h", LogItTheme.typography.caption, colors.textTertiary)
                        }
                    },
                )
            }
        }
        if (sleep.isNotEmpty() && !sleepValid) FieldMessage("Use 0 to 24 hours in steps of 0.5.", isError = true)
        SectionLabel("Pain or soreness", Res.drawable.ic_activity_15)
        TextArea(pain, { pain = it }, "Where does it hurt?", "Pain or soreness")
        Hint("Optional · say where it hurts and what bothers you most.")
        SectionLabel("Anything else affecting today?", Res.drawable.ic_message_15)
        TextArea(other, { other = it }, "Stress, travel, sleep…", "Anything else affecting today")
        Hint("Optional · e.g. stress, travel, illness, alcohol or nutrition.")
    }
    if (pickDate) {
        PlatformDatePicker(
            initial = date,
            maxDate = w.maxDate,
            minDate = w.minDate,
            title = "Workout date",
            onPicked = { date = it; pickDate = false },
            onDismiss = { pickDate = false },
        )
    }
}

/**
 * The workout in progress (Figma 259:12993, 261:13316 and their states; 006 FR-008 – FR-021,
 * FR-017a, FR-032). Leaving asks to discard; a saved workout opens its summary.
 */
@Composable
fun WorkoutLogScreen(
    viewModel: WorkoutLogViewModel,
    onSaved: (String) -> Unit,
    onEnded: () -> Unit,
    onFeedback: (String) -> Unit,
    onSwap: (String) -> Unit,
    onProgress: (ProgressTarget) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LogItTheme.colors
    val w = state.workout
    var confirmDiscard by remember { mutableStateOf(false) }
    var editTime by remember { mutableStateOf(false) }
    LaunchedEffect(state.savedLogId) { state.savedLogId?.let(onSaved) }
    LaunchedEffect(state.ended) { if (state.ended) onEnded() }
    BackHandlerCompat(enabled = true) { confirmDiscard = true }
    val actions = ExerciseActions(
        onToggle = viewModel::toggle,
        onAmount = viewModel::setAmount,
        onWeight = viewModel::setWeight,
        onClear = viewModel::clearSet,
        onFillRemaining = viewModel::fillRemaining,
        onSwap = onSwap,
        onFeedback = onFeedback,
        onProgress = { e, label ->
            // The goal belongs to the planned exercise, so a swapped exercise shows none (008 FR-009).
            onProgress(
                ProgressTarget(
                    e.exerciseId, label, BlockTexts.summary(e.prescription.toPrescription()),
                    e.plannedExerciseId.takeUnless { e.swapped }, w.loggingFor?.clientId,
                ),
            )
        },
    )
    val coachInitial = initialsOf(w.coachName, "")
    LogItScreen(
        spacing = 16.dp,
        hideFooterWithKeyboard = true,
        footer = {
            when (state.blocked) {
                Blocked.WEEK_CLOSED -> FieldMessage(LogTexts.WEEK_CLOSED, isError = true)
                Blocked.ALREADY_LOGGED -> FieldMessage(LogTexts.ALREADY_LOGGED, isError = true)
                null -> if (state.saveFailed) FieldMessage(LogTexts.SAVE_FAILED, isError = true)
            }
            if (state.blocked != null) {
                LogItButton("Discard workout", viewModel::discard, style = ButtonStyle.Destructive)
            } else {
                LogItButton(
                    w.loggingFor?.let { "Save workout for ${it.clientName}" } ?: "Finish workout",
                    viewModel::finish,
                    enabled = w.anySetFilled,
                    loading = state.saving,
                    icon = Res.drawable.ic_check_20,
                )
            }
        },
    ) {
        LogItTopBar(w.workoutName, onBack = { confirmDiscard = true })
        w.loggingFor?.let { LoggingForBanner(it.clientName, w.coachName, w.weekNumber) }
        val time = WorkoutSummaryRules.duration(w.elapsedSeconds(state.now))
        val subtitle = when {
            w.manualDurationSeconds != null -> "Entered by hand"
            else -> w.startedAt?.let { "Started at ${clockTime(it)}" }.orEmpty()
        }
        WorkoutTimerHero(
            time, subtitle, manual = w.manualDurationSeconds != null, onTime = { editTime = true },
            onDiscard = { confirmDiscard = true }.takeIf { w.loggingFor == null },
            // The date chosen in the coach's check-in (Figma 261:13316; 006 FR-038).
            date = w.loggingFor?.let { longDate(w.date) },
        )
        ContentSectionTitle("Exercises")
        val labels = w.labels
        val groups = mutableListOf<MutableList<Pair<String, ActiveExercise>>>()
        w.exercises.forEachIndexed { i, e ->
            val last = groups.lastOrNull()
            if (e.supersetKey != null && last != null && last.first().second.supersetKey == e.supersetKey) last += labels[i] to e else groups += mutableListOf(labels[i] to e)
        }
        groups.forEach { ExerciseGroupCard(it, coachInitial, actions) }
    }
    if (confirmDiscard) {
        LogItDialog(
            title = "Discard workout?",
            text = "Started by mistake? Nothing from this workout will be saved and it won't count as done.",
            confirmText = "Discard workout",
            onConfirm = { confirmDiscard = false; viewModel.discard() },
            dismissText = "Keep training",
            onDismiss = { confirmDiscard = false },
            icon = Res.drawable.ic_trash_24,
        )
    }
    if (editTime) {
        WorkoutTimeDialog(w.manualDurationSeconds ?: w.elapsedSeconds(state.now), onSave = { h, m -> if (viewModel.setWorkoutTime(h, m)) editTime = false }, onDismiss = { editTime = false })
    }
}

/** "Workout time" entered by hand (Figma 354:15379; 006 FR-016a). Empty fields let the timer run again. */
@Composable
fun WorkoutTimeDialog(seconds: Int, onSave: (Int?, Int?) -> Unit, onDismiss: () -> Unit) {
    val colors = LogItTheme.colors
    var hours by remember { mutableStateOf((seconds / 3600).toString()) }
    var minutes by remember { mutableStateOf((seconds % 3600 / 60).toString()) }
    val total = (hours.toIntOrNull() ?: 0) * 3600 + (minutes.toIntOrNull() ?: 0) * 60
    val cleared = hours.isEmpty() && minutes.isEmpty()
    val valid = cleared || total in ActiveWorkout.MIN_DURATION..ActiveWorkout.MAX_DURATION && (minutes.toIntOrNull() ?: 0) < 60
    val shape = RoundedCornerShape(24.dp)
    Dialog(onDismissRequest = onDismiss) {
        Appear {
            Column(Modifier.width(300.dp).floatShadow(shape).clip(shape).background(colors.bgSurface).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LogItText("Workout time", LogItTheme.typography.bodyStrong, colors.textPrimary, Modifier.weight(1f))
                    LogItText("Hours and minutes", LogItTheme.typography.micro, colors.textSecondary)
                }
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledField("Hours", Modifier.weight(1f)) { NumberField(hours, { hours = it.take(2) }, label = "Hours", outlined = true) }
                    LogItText(":", LogItTheme.typography.bodyStrong, colors.textSecondary, Modifier.padding(bottom = 14.dp))
                    LabeledField("Minutes", Modifier.weight(1f)) { NumberField(minutes, { minutes = it.take(2) }, error = !valid, label = "Minutes", outlined = true) }
                }
                LogItText("Enter the time if you forgot to finish the workout or log it later.", LogItTheme.typography.micro, colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LogItButton("Cancel", onDismiss, Modifier.weight(1f), style = ButtonStyle.Secondary)
                    LogItButton("Save", { if (cleared) onSave(null, null) else onSave(hours.toIntOrNull() ?: 0, minutes.toIntOrNull() ?: 0) }, Modifier.weight(1f), enabled = valid)
                }
            }
        }
    }
}

@Composable
private fun ExerciseHeaderCard(e: ActiveExercise, label: String) {
    val colors = LogItTheme.colors
    LogItCard(horizontalPadding = 14.dp, verticalPadding = 14.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(colors.accentPrimary), contentAlignment = Alignment.Center) {
                LogItText(label, LogItTheme.typography.captionStrong, colors.textOnAccent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(e.exerciseName, LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText("$label · ${LogTexts.meta(e, withSets = false)}", LogItTheme.typography.caption, colors.textSecondary)
            }
        }
    }
}

/** The actual RPE 1–10 as ten segments and the band chip "RPE 8 · Hard" (Figma 147:10461; 006 FR-025). */
@Composable
private fun ActualRpeField(value: Int?, onValue: (Int?) -> Unit) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LogItText("Actual RPE", LogItTheme.typography.bodyStrong, colors.textPrimary, Modifier.weight(1f))
                if (value != null) {
                    StatusChip("RPE $value · ${rpeBand(value)}", colors.accentSecondarySoft, colors.accentSecondary, Res.drawable.ic_flame_14)
                } else {
                    LogItText("Tap to rate", LogItTheme.typography.caption, colors.textTertiary)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..10).forEach { n ->
                    Box(
                        Modifier.weight(1f).height(28.dp).clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button) { onValue(if (value == n) null else n) }
                            .semantics { contentDescription = "RPE $n" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(if (value != null && n <= value) colors.accentSecondary else colors.bgInset))
                    }
                }
            }
        }
    }
}

/**
 * "Feedback" for an exercise (Figma 147:10461, 147:10576; 006 FR-025 – FR-027, FR-033): a comment
 * for the coach, the videos (010, Figma 395:15900), the actual RPE and the change request.
 */
@Composable
fun FeedbackSheet(viewModel: WorkoutLogViewModel, onClose: () -> Unit, onRequestChange: () -> Unit, onPickSet: () -> Unit = {}) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uploads by viewModel.uploadStates.collectAsStateWithLifecycle()
    val picker = rememberVideoPicker(viewModel::pickVideo)
    var sourceMenu by remember { mutableStateOf(false) }
    LaunchedEffect(state.pickedVideo) { if (state.pickedVideo != null) onPickSet() }
    val colors = LogItTheme.colors
    val w = state.workout
    val key = state.selectedKey ?: return
    val e = w.exercise(key)
    val label = w.labels[w.exercises.indexOf(e)]
    var comment by remember(key) { mutableStateOf(e.feedbackComment) }
    var rpe by remember(key) { mutableStateOf(e.actualRpe) }
    val coach = w.coachName
    LogItSheet(
        title = "Feedback",
        onClose = onClose,
        onConfirm = { viewModel.feedback(key, comment, rpe); onClose() },
    ) {
        ExerciseHeaderCard(e, label)
        SectionLabel(if (w.loggingFor == null) "Comment for $coach" else "Comment", Res.drawable.ic_message_15)
        TextArea(comment, { comment = it }, "How did it go?", "Comment", maxLength = ActiveWorkout.COMMENT_MAX)
        // 010 FR-001 – FR-006: videos of the client's own workout, not when the coach logs for a client.
        if (w.loggingFor == null) {
            SectionLabel("Videos", Res.drawable.ic_video_15)
            LogItCard(horizontalPadding = 10.dp, verticalPadding = 10.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    e.videos.forEach { v ->
                        VideoRow(
                            v.setNumber, v.durationSeconds, uploads[v.id],
                            onRetry = { viewModel.retryVideo(v.id) },
                            onRemove = { viewModel.removeVideo(key, v.id) },
                        )
                    }
                    Box {
                        AddVideoButton { viewModel.clearVideoError(); sourceMenu = true }
                        if (sourceMenu) {
                            PopoverMenu(
                                listOf(
                                    MenuItem("Choose from library", Res.drawable.ic_video_18, { sourceMenu = false; picker.pickFromGallery() }),
                                    MenuItem("Record video", Res.drawable.ic_video_18, { sourceMenu = false; picker.record() }),
                                ),
                                onDismiss = { sourceMenu = false },
                            )
                        }
                    }
                }
            }
            state.videoError?.let { FieldMessage(it, isError = true) }
        }
        SectionLabel("How hard was it?", Res.drawable.ic_gauge_15)
        ActualRpeField(rpe) { rpe = it }
        if (w.loggingFor == null && !e.swapped) {
            val request = e.request
            if (request == null) {
                SectionLabel("Not working for you?", Res.drawable.ic_swap_15)
                LogItButton("Request change", { viewModel.feedback(key, comment, rpe); onRequestChange() }, style = ButtonStyle.Secondary, icon = Res.drawable.ic_swap_18)
                Hint("Suggest a different exercise to $coach. Your current plan stays the same until $coach updates it.")
            } else {
                SectionLabel("Change request", Res.drawable.ic_swap_15)
                LogItCard(horizontalPadding = 14.dp, verticalPadding = 14.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Res.drawable.ic_send_20, colors.accentSecondary, colors.accentSecondarySoft, 40.dp, 20.dp, 12.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            LogItText("${request.proposedName} instead", LogItTheme.typography.bodyStrong, colors.textPrimary)
                            LogItText("$coach gets it when you finish the workout", LogItTheme.typography.caption, colors.textSecondary)
                        }
                        StatusChip("Pending", colors.accentSecondarySoft, colors.accentSecondary, Res.drawable.ic_clock_14)
                    }
                }
                Hint("Your current plan stays the same until $coach updates it.")
            }
        }
    }
}

/**
 * "Request change" (Figma 147:10696; 006 FR-033, 007 FR-034): the exercise in the plan, the proposed
 * exercise from the library and the reason. The request is added to the workout and sent with it.
 */
@Composable
fun RequestChangeSheet(viewModel: WorkoutLogViewModel, onClose: () -> Unit, onFilter: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val w = state.workout
    val key = state.selectedKey ?: return
    val e = w.exercise(key)
    var reason by remember(key) { mutableStateOf("") }
    LaunchedEffect(e.request) { if (e.request != null) onClose() }
    val proposed = state.proposed
    val label = w.labels[w.exercises.indexOf(e)]
    val reasonSection: @Composable () -> Unit = {
        SectionLabel("Why?", Res.drawable.ic_message_15)
        TextArea(reason, { reason = it }, "What bothers you about it?", "Reason")
        InfoBanner("${w.coachName} gets the request when you finish the workout. Today's workout and your plan stay the same.", Res.drawable.ic_alert_18)
    }
    val send: @Composable ColumnScope.() -> Unit = {
        LogItButton(
            "Add request",
            { viewModel.addRequest(reason) },
            enabled = proposed != null && reason.isNotBlank(),
            icon = Res.drawable.ic_send_18,
        )
    }
    // Once an exercise is chosen, the search closes and the reason follows right below it (006 FR-033).
    if (proposed != null) {
        LogItSheet(title = "Request change", onClose = onClose, footer = send) {
            SectionHeader("In your plan")
            ExerciseHeaderCard(e, label)
            SectionHeader("Suggest instead")
            ProposedExerciseCard(proposed, onChange = viewModel::clearProposed)
            reasonSection()
        }
        return
    }
    ExercisePickerContent(
        title = "Request change",
        ui = state.picker,
        onSearch = viewModel::onSearch,
        onFilter = onFilter,
        onRetry = viewModel::loadLibrary,
        onBrowse = viewModel::browseType,
        onPick = viewModel::pick,
        onClose = onClose,
        header = {
            SectionHeader("In your plan")
            ExerciseHeaderCard(e, label)
        },
        footer = reasonSection,
        searchTitle = "Suggest instead",
        sheetFooter = send,
        pickIcon = null,
    )
}

/** The exercise chosen in the request sheet with a button to choose another one (006 FR-033). */
@Composable
private fun ProposedExerciseCard(exercise: Exercise, onChange: () -> Unit) {
    val colors = LogItTheme.colors
    LogItCard(horizontalPadding = 14.dp, verticalPadding = 14.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(typeIcon(exercise.type), colors.accentPrimary, colors.accentPrimarySoft, 40.dp, 20.dp, 12.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(exercise.name, LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText(BlockTexts.exerciseLine(exercise), LogItTheme.typography.caption, colors.textSecondary)
            }
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(colors.bgInset)
                    .clickable(role = Role.Button, onClick = onChange)
                    .semantics { contentDescription = "Choose another exercise" },
                contentAlignment = Alignment.Center,
            ) {
                LogItIcon(Res.drawable.ic_x_14, colors.textSecondary, Modifier.size(14.dp))
            }
        }
    }
}

/** "Swap exercise" (Figma 147:10802, 147:10852; 006 FR-028 – FR-029). */
@Composable
fun SwapSheet(viewModel: WorkoutLogViewModel, onClose: () -> Unit, onFilter: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val w = state.workout
    val key = state.selectedKey ?: return
    val e = w.exercise(key)
    val label = w.labels[w.exercises.indexOf(e)]
    ExercisePickerContent(
        title = "Swap exercise",
        ui = state.picker,
        onSearch = viewModel::onSearch,
        onFilter = onFilter,
        onRetry = viewModel::loadLibrary,
        onBrowse = viewModel::browseType,
        onPick = { viewModel.pick(it); onClose() },
        onClose = onClose,
        header = {
            SectionHeader("Replacing")
            ExerciseHeaderCard(e, label)
        },
        footer = {
            InfoBanner(
                "Sets, reps and RPE carry over to the new exercise. Weight targets don't, because your coach set them for the original one. Your coach will see the swap.",
                Res.drawable.ic_swap_18,
            )
        },
        pickIcon = Res.drawable.ic_swap_15,
        pickLabel = "Swap for",
    )
}

/** The filter of the swap and request sheets (Figma 225:12636). */
@Composable
fun LogFilterSheet(viewModel: WorkoutLogViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ExerciseFilterContent(state.picker.types, state.picker.groups, state.picker.library, onApply = viewModel::applyFilter, onClose = onClose)
}

/**
 * "Add video" – the set of the picked video (Figma 395:16026; 010 FR-023): the sets of the exercise
 * with their values, the last filled one preselected.
 */
@Composable
fun VideoSetSheet(viewModel: WorkoutLogViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val key = state.selectedKey
    val picked = state.pickedVideo
    if (key == null || picked == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val e = state.workout.exercise(key)
    var selected by remember(key, picked) { mutableStateOf(VideoRules.preselectedSet(e)) }
    val lastFilled = e.sets.indexOfLast { it.filled } + 1
    val close = { viewModel.cancelVideo(); onClose() }
    LogItSheet(
        title = "Add video",
        onClose = close,
        footer = {
            LogItButton("Add video", { viewModel.addVideo(selected); onClose() }, icon = Res.drawable.ic_upload_18)
            Hint("The video uploads as soon as you add it.")
        },
    ) {
        LogItText("WHICH SET IS IN THE VIDEO?", LogItTheme.typography.overline, LogItTheme.colors.textSecondary, Modifier.padding(horizontal = 4.dp))
        LogItCard {
            e.sets.forEachIndexed { i, s ->
                if (i > 0) LogItDivider()
                val values = listOfNotNull(s.weightValue?.let { "${BlockTexts.number(it)} kg" }, s.amountValue?.let { BlockTexts.number(it) }).joinToString(" × ")
                val subtitle = when {
                    !s.filled -> "Not filled yet"
                    i + 1 == lastFilled -> "$values · last filled"
                    else -> values
                }
                RadioRow("Set ${i + 1}", subtitle, selected == i + 1) { selected = i + 1 }
            }
        }
    }
}

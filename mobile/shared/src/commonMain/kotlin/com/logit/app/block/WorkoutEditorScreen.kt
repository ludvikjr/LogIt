package com.logit.app.block

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.designsystem.components.Appear
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.EmptyState
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LabeledField
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItDialog
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.MenuItem
import com.logit.app.designsystem.components.NumberField
import com.logit.app.designsystem.components.PopoverMenu
import com.logit.app.designsystem.components.SegmentedControl
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.Stepper
import com.logit.app.designsystem.components.ValueBox
import com.logit.app.designsystem.theme.LogItEffects.floatShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.progress.TrendButton
import com.logit.app.resources.Res
import com.logit.app.resources.ic_activity_18
import com.logit.app.resources.ic_chevron_down_14
import com.logit.app.resources.ic_chevron_down_15
import com.logit.app.resources.ic_clock_18
import com.logit.app.resources.ic_dumbbell_28
import com.logit.app.resources.ic_clock_14
import com.logit.app.resources.ic_edit_15
import com.logit.app.resources.ic_flame_18
import com.logit.app.resources.ic_link_14
import com.logit.app.resources.ic_more_15
import com.logit.app.resources.ic_plus_20
import com.logit.app.resources.ic_rotate_14
import com.logit.app.resources.ic_rotate_18
import com.logit.app.resources.ic_ruler_18
import com.logit.app.resources.ic_swap_18
import com.logit.app.resources.ic_timer_18
import com.logit.app.resources.ic_trash_18
import com.logit.app.resources.ic_trash_24
import org.jetbrains.compose.resources.DrawableResource

/**
 * "New workout" / "Edit workout" (Figma 153:11462, 259:12579, 270:12954, 334:13445, 415:16007):
 * the workout name, the exercises with their prescription, supersets with rounds and "Unlink",
 * "Link as superset" between exercises and "Add exercise" (FR-014 – FR-024, FR-033, FR-034).
 */
@Composable
fun WorkoutEditorScreen(
    viewModel: BlockEditorViewModel,
    onLeave: () -> Unit,
    onAddExercise: () -> Unit,
    onReplace: () -> Unit,
    onProgress: (DraftExercise, String) -> Unit = { _, _ -> },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val workout = state.workout
    var confirmLeave by remember { mutableStateOf(false) }
    val back = { if (viewModel.workoutHasChanges) confirmLeave = true else { viewModel.closeWorkout(); onLeave() } }
    BackHandlerCompat(enabled = true, onBack = back)
    if (workout == null) return
    val colors = LogItTheme.colors
    val blockName = state.draft?.name?.trim()?.ifEmpty { null } ?: "This block"
    // Single exercises start expanded, superset exercises collapsed (FR-023, UC04 step 4 alike).
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var deleting by remember { mutableStateOf<DraftExercise?>(null) }

    LogItScreen(
        spacing = 14.dp,
        footer = if (workout.exercises.isEmpty()) {
            { LogItButton("Add exercise", { viewModel.openPicker(PickerTarget.Editor); onAddExercise() }, icon = Res.drawable.ic_plus_20) }
        } else {
            null
        },
    ) {
        LogItTopBar(if (state.workoutIsNew) "New workout" else "Edit workout", back, onConfirm = { if (viewModel.confirmWorkout()) onLeave() })
        WorkoutTextField(
            label = "Workout name",
            value = workout.name,
            placeholder = "e.g. Mobility & core",
            icon = Res.drawable.ic_edit_15,
            iconSize = 15.dp,
            error = state.workoutError == BlockTexts.WORKOUT_NAME_REQUIRED,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            onValueChange = viewModel::onWorkoutName,
        )
        Row(
            Modifier.clip(RoundedCornerShape(999.dp)).background(colors.accentPrimarySoft).padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogItIcon(Res.drawable.ic_rotate_14, colors.accentPrimary, Modifier.size(14.dp))
            LogItText("$blockName · repeats every week", LogItTheme.typography.captionStrong, colors.accentPrimary)
        }
        if (state.workoutError == BlockTexts.WORKOUT_NAME_REQUIRED) ErrorLine(BlockTexts.WORKOUT_NAME_REQUIRED)
        // Expected duration (005 FR-026, Figma 153:11462, 259:12579)
        WorkoutTextField(
            label = "Duration (min)",
            value = workout.durationMinutes?.toString().orEmpty(),
            placeholder = "e.g. 45",
            icon = Res.drawable.ic_clock_14,
            iconSize = 14.dp,
            error = state.workoutError == BlockTexts.DURATION_OUT_OF_RANGE,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            onValueChange = viewModel::onWorkoutDuration,
        )
        state.workoutError?.takeIf { it != BlockTexts.WORKOUT_NAME_REQUIRED }?.let { ErrorLine(it) }

        SectionTitle("Exercises")
        if (workout.exercises.isEmpty()) {
            EmptyState(
                icon = Res.drawable.ic_dumbbell_28,
                title = "No exercises yet",
                text = "Add exercises from the library. You can set sets × reps, RPE and weight targets for each one.",
            )
            return@LogItScreen
        }
        val labels = workout.labels()
        val groups = groupExercises(workout)
        groups.forEachIndexed { g, group ->
            val supersetId = group.first().second.supersetId
            if (supersetId != null) {
                SupersetCard(
                    rounds = workout.rounds[supersetId] ?: group.first().second.prescription.sets,
                    mismatch = supersetId in state.workoutMismatch,
                    onRounds = { viewModel.setRounds(supersetId, it) },
                    onUnlink = { viewModel.unlink(supersetId) },
                ) {
                    group.forEach { (index, e) ->
                        ExerciseCard(
                            label = labels[index],
                            exercise = e,
                            expanded = expanded[e.id] ?: false,
                            error = state.workoutExerciseErrors[e.id],
                            inSuperset = true,
                            onToggle = { expanded[e.id] = !(expanded[e.id] ?: false) },
                            onChange = { change -> viewModel.updateExercise(e.id, change) },
                            onReplace = { viewModel.openPicker(PickerTarget.Editor, e); onReplace() },
                            onDelete = { deleting = e },
                            onProgress = { onProgress(e, labels[index]) },
                        )
                    }
                }
            } else {
                val (index, e) = group.single()
                LogItCard(verticalPadding = 4.dp) {
                    ExerciseCard(
                        label = labels[index],
                        exercise = e,
                        expanded = expanded[e.id] ?: true,
                        error = state.workoutExerciseErrors[e.id],
                        inSuperset = false,
                        onToggle = { expanded[e.id] = !(expanded[e.id] ?: true) },
                        onChange = { change -> viewModel.updateExercise(e.id, change) },
                        onReplace = { viewModel.openPicker(PickerTarget.Editor, e); onReplace() },
                        onDelete = { deleting = e },
                        onProgress = { onProgress(e, labels[index]) },
                    )
                }
            }
            val lastIndex = group.last().first
            if (g < groups.lastIndex && workout.canLinkWithNext(lastIndex)) {
                LinkAction { viewModel.linkWithNext(lastIndex) }
            }
        }
        LogItButton("Add exercise", { viewModel.openPicker(PickerTarget.Editor); onAddExercise() }, icon = Res.drawable.ic_plus_20)
    }

    deleting?.let { e ->
        DeleteExerciseDialog(e.exercise.name, onDelete = { viewModel.deleteExercise(e.id); deleting = null }, onCancel = { deleting = null })
    }
    if (confirmLeave) {
        DiscardChangesDialog(
            onDiscard = { confirmLeave = false; viewModel.closeWorkout(); onLeave() },
            onKeep = { confirmLeave = false },
            text = "Your changes to this workout won't be saved.",
        )
    }
}

/** Exercises in order, grouped so that a superset is one group: (index, exercise). */
internal fun groupExercises(workout: DraftWorkout): List<List<Pair<Int, DraftExercise>>> {
    val groups = mutableListOf<MutableList<Pair<Int, DraftExercise>>>()
    workout.exercises.forEachIndexed { i, e ->
        val last = groups.lastOrNull()
        if (e.supersetId != null && last != null && last.first().second.supersetId == e.supersetId) last += i to e else groups += mutableListOf(i to e)
    }
    return groups
}

/** Text field of the workout editor with an icon tile: the workout name and the duration. */
@Composable
private fun WorkoutTextField(
    label: String,
    value: String,
    placeholder: String,
    icon: DrawableResource,
    iconSize: Dp,
    error: Boolean,
    keyboardOptions: KeyboardOptions,
    onValueChange: (String) -> Unit,
) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(14.dp)
    LabeledField(label) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = LogItTheme.typography.body.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentPrimary),
            keyboardOptions = keyboardOptions,
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(shape)
                        .background(colors.bgSurface)
                        .border(if (error) 1.5.dp else 1.dp, if (error) colors.statusDanger else colors.borderSubtle, shape)
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, 30.dp, iconSize, 9.dp)
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) LogItText(placeholder, LogItTheme.typography.body, colors.textTertiary)
                        inner()
                    }
                }
            },
        )
    }
}

/** Superset card with the rounds, "Unlink" and the rail joining its exercises (Figma 334:13445). */
@Composable
private fun SupersetCard(rounds: Int, mismatch: Boolean, onRounds: (Int) -> Unit, onUnlink: () -> Unit, content: @Composable () -> Unit) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusChip("Superset", colors.accentPrimarySoft, colors.accentPrimary, Res.drawable.ic_link_14)
                LogItText("Rounds", LogItTheme.typography.caption, colors.textSecondary)
                Stepper(
                    value = rounds.toString(),
                    onDecrease = { onRounds(rounds - 1) },
                    onIncrease = { onRounds(rounds + 1) },
                    canDecrease = rounds > 1,
                    canIncrease = rounds < BlockDraft.MAX_COUNT,
                    buttonSize = 26.dp,
                    label = "rounds",
                )
                Box(Modifier.weight(1f))
                LogItText("Unlink", LogItTheme.typography.captionStrong, colors.accentSecondary, Modifier.clickable(role = Role.Button, onClick = onUnlink).padding(4.dp))
            }
            if (mismatch) MismatchBanner()
            // The rail joins the exercise badges of the superset (Figma "Superset line").
            Box {
                Box(Modifier.matchParentSize().padding(start = 12.dp, top = 30.dp, bottom = 30.dp)) {
                    Box(Modifier.width(2.dp).fillMaxHeight().background(colors.accentPrimarySoft))
                }
                Column(Modifier.fillMaxWidth()) { content() }
            }
        }
    }
}

/** One exercise of the editor, collapsed to the summary or expanded with its fields (Figma 259:12579). */
@Composable
private fun ExerciseCard(
    label: String,
    exercise: DraftExercise,
    expanded: Boolean,
    error: String?,
    inSuperset: Boolean,
    onToggle: () -> Unit,
    onChange: ((Prescription) -> Prescription) -> Unit,
    onReplace: () -> Unit,
    onDelete: () -> Unit,
    onProgress: () -> Unit,
) {
    val colors = LogItTheme.colors
    val p = exercise.prescription
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().animateContentSize().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(if (error != null) colors.statusDanger else colors.accentPrimary),
                contentAlignment = Alignment.Center,
            ) {
                LogItText(label, LogItTheme.typography.micro, colors.textOnAccent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(exercise.exercise.name, LogItTheme.typography.bodyStrong, colors.textPrimary)
                if (!expanded) LogItText(BlockTexts.summary(p), LogItTheme.typography.caption, if (error != null) colors.statusDanger else colors.textSecondary)
            }
            Box {
                RoundSmallButton(Res.drawable.ic_more_15, "Exercise menu") { menu = true }
                if (menu) {
                    PopoverMenu(
                        listOf(
                            MenuItem("Replace exercise", Res.drawable.ic_swap_18, { menu = false; onReplace() }),
                            MenuItem("Delete exercise", Res.drawable.ic_trash_18, { menu = false; onDelete() }, danger = true),
                        ),
                        onDismiss = { menu = false },
                    )
                }
            }
            Box(Modifier.rotate(if (expanded) 180f else 0f)) {
                RoundSmallButton(Res.drawable.ic_chevron_down_15, if (expanded) "Collapse" else "Expand", onToggle)
            }
        }
        if (expanded) PrescriptionFields(p, error != null && inSuperset, onChange) { TrendButton(exercise.exercise.name, onProgress) }
        error?.let { ErrorLine(it) }
    }
}

@Composable
private fun RoundSmallButton(icon: org.jetbrains.compose.resources.DrawableResource, description: String, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Box(
        Modifier.size(30.dp).clip(CircleShape).background(colors.bgInset).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        LogItIcon(icon, colors.textSecondary, Modifier.size(15.dp))
    }
}

/** Fields of an expanded exercise: sets × amount with unit, RPE, weight Goal/Cap, note. */
@Composable
internal fun PrescriptionFields(
    p: Prescription,
    setsError: Boolean,
    onChange: ((Prescription) -> Prescription) -> Unit,
    progress: (@Composable () -> Unit)? = null,
) {
    val colors = LogItTheme.colors
    var unitMenu by remember { mutableStateOf(false) }
    var rpeDialog by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LabeledField("Sets × ${BlockTexts.unitShort(p.unit)}") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(p.sets.toString(), { v -> v.toIntOrNull()?.let { s -> onChange { it.copy(sets = s) } } }, Modifier.weight(1f), error = setsError, label = "Sets")
                LogItText("×", LogItTheme.typography.body, colors.textTertiary)
                NumberField(
                    BlockTexts.range(p.amountMin, p.amountMax),
                    { v -> parseRange(v)?.let { (a, b) -> onChange { it.copy(amountMin = a, amountMax = b) } } },
                    Modifier.weight(1.3f),
                    decimal = true,
                    label = "Amount",
                    rangeInput = true,
                )
                Box {
                    Row(
                        Modifier.height(44.dp).clip(RoundedCornerShape(12.dp)).background(colors.accentPrimarySoft).clickable(role = Role.Button) { unitMenu = true }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        LogItText(BlockTexts.unitShort(p.unit), LogItTheme.typography.captionStrong, colors.accentPrimary)
                        LogItIcon(Res.drawable.ic_chevron_down_14, colors.accentPrimary, Modifier.size(14.dp))
                    }
                    if (unitMenu) UnitMenu(p.unit, { u -> onChange { it.copy(unit = u) }; unitMenu = false }, { unitMenu = false })
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledField("RPE range", Modifier.weight(1f)) {
                ValueBox(p.rpeMin?.let { BlockTexts.range(it, p.rpeMax) }, { rpeDialog = true })
            }
            LabeledField(
                "${if (p.weightMode == WeightMode.CAP) "Cap" else "Goal"} (kg)",
                Modifier.weight(1f),
                trailingLabel = {
                    SegmentedControl(listOf("Goal", "Cap"), if (p.weightMode == WeightMode.CAP) 1 else 0, { i -> onChange { it.copy(weightMode = if (i == 1) WeightMode.CAP else WeightMode.GOAL) } }, accent = true, compact = true)
                },
            ) {
                NumberField(
                    p.weightKg?.let(BlockTexts::number).orEmpty(),
                    { v -> onChange { it.copy(weightKg = v.toDoubleOrNull()) } },
                    decimal = true,
                    label = "Weight",
                )
            }
        }
        progress?.let { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { it() } }
        NoteField(p.note) { n -> onChange { it.copy(note = n) } }
    }
    if (rpeDialog) {
        RpeDialog(p.rpeMin, p.rpeMax, onDone = { min, max -> onChange { it.copy(rpeMin = min, rpeMax = max) }; rpeDialog = false }, onDismiss = { rpeDialog = false })
    }
}

/** "7", "1–3" or "1-3" → (min, max). */
internal fun parseRange(text: String): Pair<Double, Double?>? {
    val parts = text.split('–', '-').map { it.trim() }.filter { it.isNotEmpty() }
    val min = parts.getOrNull(0)?.toDoubleOrNull() ?: return null
    val max = parts.getOrNull(1)?.toDoubleOrNull()
    return min to max
}

@Composable
private fun NumberField(value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier, decimal: Boolean = false, error: Boolean = false, label: String = "", rangeInput: Boolean = false) {
    if (rangeInput) {
        RangeTextField(value, onValue, modifier, label)
    } else {
        com.logit.app.designsystem.components.NumberField(value, onValue, modifier, decimal = decimal, error = error, label = label)
    }
}

/** Amount field that accepts a single value or a range ("1–3"). */
@Composable
private fun RangeTextField(value: String, onValue: (String) -> Unit, modifier: Modifier, label: String) {
    val colors = LogItTheme.colors
    var text by remember { mutableStateOf(value) }
    androidx.compose.runtime.LaunchedEffect(value) { if (parseRange(text) != parseRange(value)) text = value }
    BasicTextField(
        value = text,
        onValueChange = { new ->
            val filtered = new.filter { it.isDigit() || it == '.' || it == ',' || it == '-' || it == '–' }.replace(',', '.')
            text = filtered
            onValue(filtered)
        },
        singleLine = true,
        textStyle = LogItTheme.typography.bodyStrong.copy(color = colors.textPrimary, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(colors.accentPrimary),
        modifier = modifier.semantics { contentDescription = label },
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(colors.bgInset).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                inner()
            }
        },
    )
}

@Composable
private fun NoteField(note: String, onNote: (String) -> Unit) {
    val colors = LogItTheme.colors
    LabeledField("Note for client") {
        BasicTextField(
            value = note,
            onValueChange = { if (it.length <= BlockRules.NOTE_MAX_LENGTH) onNote(it) },
            textStyle = LogItTheme.typography.caption.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentPrimary),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp)).background(colors.bgInset).padding(12.dp)) {
                    if (note.isEmpty()) LogItText("Add a note, e.g. tempo or cues…", LogItTheme.typography.caption, colors.textTertiary)
                    inner()
                }
            },
        )
    }
}

/** "Link as superset" between two exercises (Figma 259:12579). */
@Composable
private fun LinkAction(onClick: () -> Unit) {
    val colors = LogItTheme.colors
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            Modifier.clip(RoundedCornerShape(999.dp)).background(colors.accentPrimarySoft).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LogItIcon(Res.drawable.ic_link_14, colors.accentPrimary, Modifier.size(14.dp))
            LogItText("Link as superset", LogItTheme.typography.captionStrong, colors.accentPrimary)
        }
    }
}

/** Unit menu (Figma 149:11237). */
@Composable
private fun UnitMenu(selected: AmountUnit, onSelect: (AmountUnit) -> Unit, onDismiss: () -> Unit) {
    val icons = mapOf(
        AmountUnit.REPS to Res.drawable.ic_rotate_18,
        AmountUnit.S to Res.drawable.ic_timer_18,
        AmountUnit.MIN to Res.drawable.ic_clock_18,
        AmountUnit.M to Res.drawable.ic_ruler_18,
        AmountUnit.KM to Res.drawable.ic_activity_18,
        AmountUnit.KCAL to Res.drawable.ic_flame_18,
    )
    PopoverMenu(AmountUnit.entries.map { u -> MenuItem(BlockTexts.unitLong(u), icons.getValue(u), { onSelect(u) }, selected = u == selected) }, onDismiss)
}

/** RPE window (Figma 271:13034): From, To, "Clear" and "Done" (FR-016). */
@Composable
private fun RpeDialog(min: Int?, max: Int?, onDone: (Int?, Int?) -> Unit, onDismiss: () -> Unit) {
    val colors = LogItTheme.colors
    var from by remember { mutableStateOf(min?.toString().orEmpty()) }
    var to by remember { mutableStateOf(max?.toString().orEmpty()) }
    val fromValue = from.toIntOrNull()
    val toValue = to.toIntOrNull()
    val valid = fromValue == null && toValue == null || fromValue != null && fromValue in 1..10 && (toValue == null || toValue in 1..10 && toValue > fromValue)
    val shape = RoundedCornerShape(24.dp)
    Dialog(onDismissRequest = onDismiss) {
        Appear {
            Column(Modifier.width(300.dp).floatShadow(shape).clip(shape).background(colors.bgSurface).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LogItText("RPE range", LogItTheme.typography.title2, colors.textPrimary, Modifier.weight(1f))
                    LogItText("Scale 1–10", LogItTheme.typography.caption, colors.textTertiary)
                }
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LabeledField("From", Modifier.weight(1f)) { com.logit.app.designsystem.components.NumberField(from, { from = it.take(2) }, error = from.isNotEmpty() && fromValue !in 1..10, label = "RPE from") }
                    LogItText("–", LogItTheme.typography.title1, colors.textTertiary, Modifier.padding(bottom = 8.dp))
                    LabeledField("To", Modifier.weight(1f)) { com.logit.app.designsystem.components.NumberField(to, { to = it.take(2) }, error = to.isNotEmpty() && !valid, label = "RPE to") }
                }
                LogItText("Leave “To” empty for a single value, e.g. RPE 8.", LogItTheme.typography.micro, colors.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LogItButton("Clear", { onDone(null, null) }, Modifier.weight(1f), style = ButtonStyle.Secondary)
                    LogItButton("Done", { onDone(fromValue, toValue) }, Modifier.weight(1f), enabled = valid)
                }
            }
        }
    }
}

/** "Delete exercise?" (Figma 255:12549, FR-034). */
@Composable
internal fun DeleteExerciseDialog(name: String, onDelete: () -> Unit, onCancel: () -> Unit) {
    LogItDialog(
        title = "Delete exercise?",
        text = "$name will be removed from this workout, including its sets, RPE targets and note for client.",
        confirmText = "Delete exercise",
        onConfirm = onDelete,
        dismissText = "Cancel",
        onDismiss = onCancel,
        icon = Res.drawable.ic_trash_24,
    )
}

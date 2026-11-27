package com.logit.app.block

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItScreen
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.LogItTopBar
import com.logit.app.designsystem.components.MicroLabel
import com.logit.app.designsystem.components.SegmentedControl
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.Stepper
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.progress.TrendButton
import com.logit.app.resources.Res
import com.logit.app.resources.ic_check_14
import com.logit.app.resources.ic_chevron_down_15
import com.logit.app.resources.ic_plus_20
import com.logit.app.resources.ic_sparkle_14
import com.logit.app.resources.ic_swap_14
import com.logit.app.resources.ic_trash_14

/**
 * "Adjust exercises" for a copied block (Figma 154:11383, FR-036 – FR-039): one workout at a time,
 * each copied exercise with Replace, delete and steppers for weight, RPE, sets and the amount, the
 * resulting values or "No change", and the exercises added to the new block. The trend icon opens
 * the client's progress of the exercise (008 FR-008); the "Last: …" lines are not implemented.
 */
@Composable
fun AdjustCopiedScreen(
    viewModel: BlockEditorViewModel,
    onBack: () -> Unit,
    onAddExercise: () -> Unit,
    onReplace: () -> Unit,
    onProgress: (DraftExercise, String) -> Unit = { _, _ -> },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val draft = state.draft ?: return
    val colors = LogItTheme.colors
    var selected by remember { mutableStateOf(0) }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    BackHandlerCompat(enabled = true, onBack = onBack)
    val workout = draft.workouts.getOrNull(selected.coerceAtMost(draft.workouts.lastIndex)) ?: return

    LogItScreen(spacing = 14.dp) {
        LogItTopBar("Adjust exercises", onBack, onConfirm = onBack)
        if (draft.workouts.size > 1) {
            SegmentedControl(draft.workouts.map { it.name.ifBlank { "Workout" } }, selected, { selected = it }, Modifier.fillMaxWidth())
        }
        SectionTitle("${workout.name} · ${workout.exercises.size} ${if (workout.exercises.size == 1) "exercise" else "exercises"}")
        val labels = workout.labels()
        val copied = workout.exercises.withIndex().filter { !it.value.addedToCopy }
        val added = workout.exercises.withIndex().filter { it.value.addedToCopy }
        copied.forEach { (index, e) ->
            AdjustCard(labels[index], e, expanded[e.id] ?: false, state.errors.exerciseErrors[e.id], false,
                onToggle = { expanded[e.id] = !(expanded[e.id] ?: false) },
                onStep = { what, dir -> viewModel.adjust(workout.id, e.id, what, dir) },
                onReplace = { viewModel.openPicker(PickerTarget.Copy(workout.id), e); onReplace() },
                onDelete = { viewModel.removeFromCopy(workout.id, e.id) },
                onChange = { change -> viewModel.updateCopiedExercise(workout.id, e.id, change) },
                onProgress = { onProgress(e, labels[index]) },
            )
        }
        if (added.isNotEmpty()) {
            SectionTitle("New in this block")
            added.forEach { (index, e) ->
                AdjustCard(labels[index], e, expanded[e.id] ?: true, state.errors.exerciseErrors[e.id], true,
                    onToggle = { expanded[e.id] = !(expanded[e.id] ?: true) },
                    onStep = { what, dir -> viewModel.adjust(workout.id, e.id, what, dir) },
                    onReplace = {},
                    onDelete = { viewModel.removeFromCopy(workout.id, e.id) },
                    onChange = { change -> viewModel.updateCopiedExercise(workout.id, e.id, change) },
                )
                val i = index
                if (workout.canLinkWithNext(i) && i < workout.exercises.lastIndex) {
                    LogItText(
                        "Link as superset",
                        LogItTheme.typography.captionStrong,
                        colors.accentPrimary,
                        Modifier.clickable(role = Role.Button) { viewModel.linkInCopy(workout.id, i) }.padding(4.dp),
                    )
                }
            }
        }
        LogItButton("Add exercise", { viewModel.openPicker(PickerTarget.Copy(workout.id)); onAddExercise() }, style = ButtonStyle.Secondary, icon = Res.drawable.ic_plus_20)
        HelperText("Replace, remove or add exercises, or shift their values. Changes only apply to the new block.")
    }
}

@Composable
private fun AdjustCard(
    label: String,
    e: DraftExercise,
    expanded: Boolean,
    error: String?,
    isNew: Boolean,
    onToggle: () -> Unit,
    onStep: (Adjustment, Int) -> Unit,
    onReplace: () -> Unit,
    onDelete: () -> Unit,
    onChange: ((Prescription) -> Prescription) -> Unit,
    onProgress: (() -> Unit)? = null,
) {
    val colors = LogItTheme.colors
    val p = e.prescription
    val origin = e.origin
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clip(shape)
            .background(colors.bgSurface)
            .then(if (isNew) Modifier.border(1.5.dp, colors.accentSecondary, shape) else Modifier)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(if (isNew) colors.accentSecondary else colors.accentPrimary), contentAlignment = Alignment.Center) {
                LogItText(label, LogItTheme.typography.micro, colors.textOnAccent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(e.exercise.name, LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText(origin?.let(BlockTexts::adjusted) ?: "Set new values", LogItTheme.typography.caption, colors.textSecondary)
            }
            if (isNew) {
                StatusChip("New", colors.accentSecondarySoft, colors.accentSecondary, Res.drawable.ic_sparkle_14)
            } else {
                Row(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(colors.bgInset).clickable(role = Role.Button, onClick = onReplace).padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LogItIcon(Res.drawable.ic_swap_14, colors.textSecondary, Modifier.size(14.dp))
                    LogItText("Replace", LogItTheme.typography.captionStrong, colors.textSecondary)
                }
            }
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(colors.statusDangerSoft).clickable(role = Role.Button, onClick = onDelete).semantics { contentDescription = "Remove ${e.exercise.name}" },
                contentAlignment = Alignment.Center,
            ) {
                LogItIcon(Res.drawable.ic_trash_14, colors.statusDanger, Modifier.size(14.dp))
            }
            Box(
                Modifier.size(30.dp).rotate(if (expanded) 180f else 0f).clip(CircleShape).background(colors.bgInset).clickable(role = Role.Button, onClick = onToggle)
                    .semantics { contentDescription = if (expanded) "Collapse" else "Expand" },
                contentAlignment = Alignment.Center,
            ) {
                LogItIcon(Res.drawable.ic_chevron_down_15, colors.textSecondary, Modifier.size(15.dp))
            }
        }
        e.replaces?.let { StatusChip("Replaces $it", colors.accentSecondarySoft, colors.accentSecondary) }
        if (expanded) {
            if (isNew || origin == null) {
                PrescriptionFields(p, error != null, onChange)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StepCell("Weight kg", p.delta(origin, Adjustment.WEIGHT), Modifier.weight(1f)) { onStep(Adjustment.WEIGHT, it) }
                    StepCell("RPE", p.delta(origin, Adjustment.RPE), Modifier.weight(1f)) { onStep(Adjustment.RPE, it) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StepCell("Sets", p.delta(origin, Adjustment.SETS), Modifier.weight(1f)) { onStep(Adjustment.SETS, it) }
                    StepCell(BlockTexts.unitShort(p.unit).replaceFirstChar { it.uppercase() }, p.delta(origin, Adjustment.AMOUNT), Modifier.weight(1f)) { onStep(Adjustment.AMOUNT, it) }
                }
                NoteLine(p.note.isNotBlank())
            }
        }
        error?.let { ErrorLine(it) }
        // The trend icon above the change line opens the client's progress (Figma 154:11383, 008 FR-008).
        onProgress?.let { open -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { TrendButton(e.exercise.name, open) } }
        if (!isNew && origin != null) {
            val changed = p != origin || e.replaces != null
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (changed) colors.accentPrimarySoft else colors.bgInset).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (changed) {
                    LogItText("New: ${BlockTexts.adjusted(p)}", LogItTheme.typography.captionStrong, colors.accentPrimary)
                } else {
                    LogItIcon(Res.drawable.ic_check_14, colors.textTertiary, Modifier.size(14.dp))
                    LogItText("No change", LogItTheme.typography.caption, colors.textTertiary)
                }
            }
        }
    }
}

@Composable
private fun StepCell(label: String, delta: Double, modifier: Modifier, onStep: (Int) -> Unit) {
    val colors = LogItTheme.colors
    val changed = delta != 0.0
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(if (changed) colors.accentSecondarySoft else colors.bgInset).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MicroLabel(label)
        Stepper(
            value = if (changed) (if (delta > 0) "+" else "") + BlockTexts.number(delta) else "0",
            onDecrease = { onStep(-1) },
            onIncrease = { onStep(1) },
            highlighted = changed,
            buttonSize = 26.dp,
            label = label,
        )
    }
}

@Composable
private fun NoteLine(hasNote: Boolean) {
    LogItText(
        if (hasNote) "Note for client · copied" else "No note for client",
        LogItTheme.typography.micro,
        LogItTheme.colors.textSecondary,
        Modifier.padding(start = 2.dp),
    )
}

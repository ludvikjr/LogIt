package com.logit.app.block

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import com.logit.app.resources.ic_check_16
import androidx.compose.foundation.layout.ColumnScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.designsystem.components.Avatar
import com.logit.app.designsystem.components.BannerTone
import com.logit.app.designsystem.components.ButtonStyle
import com.logit.app.designsystem.components.FieldMessage
import com.logit.app.designsystem.components.FilterChip
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.InfoBanner
import com.logit.app.designsystem.components.ListSection
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItCard
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItSheet
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.SearchField
import com.logit.app.designsystem.components.SectionHeader
import com.logit.app.designsystem.components.initialsOf
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_activity_16
import com.logit.app.resources.ic_activity_20
import com.logit.app.resources.ic_alert_18
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_copy_18
import com.logit.app.resources.ic_copy_24
import com.logit.app.resources.ic_plus_24
import com.logit.app.resources.ic_dumbbell_16
import com.logit.app.resources.ic_dumbbell_20
import com.logit.app.resources.ic_plus_15
import com.logit.app.resources.ic_rotate_16
import com.logit.app.resources.ic_rotate_20
import com.logit.app.resources.ic_search_28
import com.logit.app.resources.ic_swap_20
import com.logit.app.resources.ic_target_16
import com.logit.app.resources.ic_target_20
import com.logit.app.resources.ic_user_16
import com.logit.app.resources.ic_user_20
import com.logit.app.resources.ic_zap_16
import com.logit.app.resources.ic_zap_20
import org.jetbrains.compose.resources.DrawableResource

internal fun typeIcon(type: ExerciseType, small: Boolean = false): DrawableResource = when (type) {
    ExerciseType.COMPOUND -> if (small) Res.drawable.ic_dumbbell_16 else Res.drawable.ic_dumbbell_20
    ExerciseType.ISOLATION -> if (small) Res.drawable.ic_target_16 else Res.drawable.ic_target_20
    ExerciseType.CALISTHENICS -> if (small) Res.drawable.ic_user_16 else Res.drawable.ic_user_20
    ExerciseType.CONDITIONING -> if (small) Res.drawable.ic_activity_16 else Res.drawable.ic_activity_20
    ExerciseType.POWER -> if (small) Res.drawable.ic_zap_16 else Res.drawable.ic_zap_20
    ExerciseType.MOBILITY -> if (small) Res.drawable.ic_rotate_16 else Res.drawable.ic_rotate_20
}

/** What the exercise picker and filter sheets show (004 FR-011 – FR-013; also the swap and change request of 006). */
data class PickerUi(
    val search: String = "",
    val browsingType: ExerciseType? = null,
    val types: Set<ExerciseType> = emptySet(),
    val groups: Set<MuscleGroup> = emptySet(),
    val library: List<Exercise>? = null,
    val libraryFailed: Boolean = false,
) {
    val showsResults: Boolean get() = search.isNotBlank() || browsingType != null || types.isNotEmpty() || groups.isNotEmpty()

    /** Exercises listed now: search results, a browsed type or the filter result. */
    fun results(): List<Exercise>? {
        val all = library ?: return null
        val filtered = ExerciseLibrary.filter(all, browsingType?.let(::setOf) ?: types, groups)
        return ExerciseLibrary.search(filtered, search)
    }
}

/**
 * "Add exercise" / "Replace exercise" (Figma 149:11073, 149:11107, 334:14315, 255:12569): search,
 * filter, "Browse by type" and the result list. Choosing an exercise adds it (or replaces the one
 * being replaced) and closes the sheet (FR-011 – FR-014, FR-011a, FR-033).
 */
@Composable
fun ExercisePickerSheet(viewModel: BlockEditorViewModel, onClose: () -> Unit, onFilter: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = LogItTheme.colors
    val picker = state.picker
    val replacing = picker.replacing
    ExercisePickerContent(
        title = if (replacing != null) "Replace exercise" else "Add exercise",
        ui = PickerUi(picker.search, picker.browsingType, picker.types, picker.groups, state.library, state.libraryFailed),
        onSearch = viewModel::onSearch,
        onFilter = onFilter,
        onRetry = viewModel::loadLibrary,
        onBrowse = viewModel::browseType,
        onPick = { viewModel.pick(it); onClose() },
        onClose = onClose,
        header = replacing?.let { r ->
            {
                ReplacingCard("Replacing", r.exercise.name, "Sets, reps, RPE and note stay the same")
            }
        },
    )
}

/** Card above the search naming the exercise being replaced (Figma 255:12569). */
@Composable
private fun ReplacingCard(title: String, name: String, caption: String) {
    val colors = LogItTheme.colors
    LogItCard(verticalPadding = 14.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(Res.drawable.ic_swap_20, colors.accentPrimary, colors.accentPrimarySoft, 40.dp, 20.dp, 12.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(title, LogItTheme.typography.caption, colors.textSecondary)
                LogItText(name, LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText(caption, LogItTheme.typography.caption, colors.textTertiary)
            }
        }
    }
}

/**
 * The exercise library sheet: search, filter, browse by type and results (Figma 149:11073, 149:11107,
 * 334:14315). With [selectedId] the results select one exercise, marked with a check instead of the
 * add button (Figma 147:10696); [searchTitle] is the overline above the search field and
 * [sheetFooter] is pinned at the bottom of the sheet. [pickIcon] and [pickLabel] describe the
 * button of a result ("Add" in the block editor, "Swap for" in the workout, Figma 147:10852).
 */
@Composable
fun ExercisePickerContent(
    title: String,
    ui: PickerUi,
    onSearch: (String) -> Unit,
    onFilter: () -> Unit,
    onRetry: () -> Unit,
    onBrowse: (ExerciseType?) -> Unit,
    onPick: (Exercise) -> Unit,
    onClose: () -> Unit,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    searchTitle: String? = null,
    selectable: Boolean = false,
    selectedId: String? = null,
    sheetFooter: (@Composable ColumnScope.() -> Unit)? = null,
    pickIcon: DrawableResource = Res.drawable.ic_plus_15,
    pickLabel: String = "Add",
) {
    val colors = LogItTheme.colors
    LogItSheet(title = title, onClose = onClose, footer = sheetFooter) {
        header?.invoke()
        searchTitle?.let { SectionHeader(it) }
        SearchField(ui.search, onSearch, onFilter, filterActive = ui.types.isNotEmpty() || ui.groups.isNotEmpty())
        val library = ui.library
        if (library == null) {
            if (ui.libraryFailed) {
                FieldMessage(BlockTexts.LIBRARY_FAILED, isError = true)
                LogItButton("Try again", onRetry, style = ButtonStyle.Secondary)
            }
            footer?.invoke()
            return@LogItSheet
        }
        if (!ui.showsResults) {
            val counts = ExerciseLibrary.countByType(library)
            ListSection("Browse by type") {
                ExerciseType.entries.forEachIndexed { i, type ->
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { onBrowse(type) }.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconTile(typeIcon(type), colors.accentPrimary, colors.accentPrimarySoft, 40.dp, 20.dp, 12.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            LogItText(BlockTexts.typeName(type), LogItTheme.typography.bodyStrong, colors.textPrimary)
                            LogItText(BlockTexts.typeDescription(type), LogItTheme.typography.caption, colors.textSecondary)
                        }
                        LogItText((counts[type] ?: 0).toString(), LogItTheme.typography.captionStrong, colors.textTertiary)
                        LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
                    }
                    if (i < ExerciseType.entries.lastIndex) LogItDivider()
                }
            }
            footer?.invoke()
            return@LogItSheet
        }
        val results = ui.results().orEmpty()
        val resultsTitle = "${results.size} ${if (results.size == 1) "result" else "results"}"
        if (results.isEmpty()) {
            SectionHeader(resultsTitle)
            LogItCard(verticalPadding = 24.dp) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconTile(Res.drawable.ic_search_28, colors.accentPrimary, colors.accentPrimarySoft, 56.dp, 28.dp, 18.dp)
                    LogItText(
                        if (ui.search.isNotBlank()) "No exercises match “${ui.search.trim()}”." else "No exercises match the filter.",
                        LogItTheme.typography.bodyStrong,
                        colors.textPrimary,
                    )
                    LogItText("Try another name or clear the filters.", LogItTheme.typography.caption, colors.textSecondary)
                }
            }
            footer?.invoke()
            return@LogItSheet
        }
        ListSection(ui.browsingType?.let { "${BlockTexts.typeName(it)} · $resultsTitle" } ?: resultsTitle) {
            results.forEachIndexed { i, exercise ->
                val selected = selectable && exercise.id == selectedId
                Row(
                    Modifier.fillMaxWidth()
                        .then(if (selected) Modifier.clip(RoundedCornerShape(14.dp)).background(colors.accentPrimarySoft) else Modifier)
                        .clickable(role = Role.Button) { onPick(exercise) }
                        .padding(horizontal = if (selected) 8.dp else 0.dp, vertical = if (selectable) 10.dp else 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(typeIcon(exercise.type), colors.accentPrimary, colors.accentPrimarySoft, 40.dp, 20.dp, 12.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        LogItText(exercise.name, LogItTheme.typography.bodyStrong, colors.textPrimary)
                        LogItText(BlockTexts.exerciseLine(exercise), LogItTheme.typography.caption, colors.textSecondary)
                    }
                    when {
                        selected -> Box(
                            Modifier.size(28.dp).clip(CircleShape).background(colors.accentPrimary).semantics { contentDescription = "Selected" },
                            contentAlignment = Alignment.Center,
                        ) {
                            LogItIcon(Res.drawable.ic_check_16, colors.textOnAccent, Modifier.size(16.dp))
                        }
                        !selectable -> Box(
                            Modifier.size(30.dp).clip(CircleShape).background(colors.accentPrimarySoft).semantics { contentDescription = "$pickLabel ${exercise.name}" },
                            contentAlignment = Alignment.Center,
                        ) {
                            LogItIcon(pickIcon, colors.accentPrimary, Modifier.size(15.dp))
                        }
                    }
                }
                if (i < results.lastIndex) LogItDivider()
            }
        }
        footer?.invoke()
    }
}

/** "Filter exercises" (Figma 225:12527, FR-013). */
@Composable
fun ExerciseFilterSheet(viewModel: BlockEditorViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ExerciseFilterContent(state.picker.types, state.picker.groups, state.library, onApply = viewModel::applyFilter, onClose = onClose)
}

/** The filter sheet with its own selection until "Show N exercises" (Figma 225:12527, 225:12636). */
@Composable
fun ExerciseFilterContent(
    initialTypes: Set<ExerciseType>,
    initialGroups: Set<MuscleGroup>,
    library: List<Exercise>?,
    onApply: (Set<ExerciseType>, Set<MuscleGroup>) -> Unit,
    onClose: () -> Unit,
) {
    val colors = LogItTheme.colors
    var types by remember { mutableStateOf(initialTypes) }
    var groups by remember { mutableStateOf(initialGroups) }
    val count = library?.let { ExerciseLibrary.filter(it, types, groups).size } ?: 0
    LogItSheet(
        title = "Filter exercises",
        onClose = onClose,
        footer = { LogItButton("Show $count ${if (count == 1) "exercise" else "exercises"}", { onApply(types, groups); onClose() }) },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            LogItText("Reset", LogItTheme.typography.captionStrong, colors.accentPrimary, Modifier.clickable(role = Role.Button) { types = emptySet(); groups = emptySet() }.padding(4.dp))
        }
        SectionHeader("Exercise type", "${types.size} selected")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ExerciseType.entries.forEach { type ->
                FilterChip(BlockTexts.typeName(type), type in types, { types = if (type in types) types - type else types + type }, typeIcon(type, small = true))
            }
        }
        SectionHeader("Muscle group", "${groups.size} selected")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MuscleGroup.entries.forEach { group ->
                FilterChip(BlockTexts.muscleGroupName(group), group in groups, { groups = if (group in groups) groups - group else groups + group })
            }
        }
        InfoBanner(
            "Pick several to widen the search. An exercise shows up if it matches any selected type and any selected muscle group.",
            Res.drawable.ic_alert_18,
            tone = BannerTone.TERTIARY,
        )
    }
}

/** "New block" sheet (Figma 150:11426, FR-005): copy the previous block or start from scratch. */
@Composable
fun NewBlockSheet(detail: ClientDetail, onClose: () -> Unit, onCopy: () -> Unit, onScratch: () -> Unit) {
    val colors = LogItTheme.colors
    val latest = detail.plan.latestBlock
    LogItSheet(title = "New block", onClose = onClose) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(
                initialsOf(detail.firstName, if (detail.self) "" else detail.lastName),
                colors.accentPrimary, colors.textOnAccent, size = 32.dp, textStyle = LogItTheme.typography.captionStrong,
            )
            LogItText(
                latest?.let { "For ${detail.firstName} · starts after ${it.name} ends on ${BlockTexts.shortDate(it.endDate)}." } ?: "For ${detail.firstName}.",
                LogItTheme.typography.caption,
                colors.textSecondary,
                Modifier.weight(1f),
            )
        }
        SectionHeader("Start from")
        if (latest != null) {
            StartOption(
                title = "Copy previous block",
                subtitle = "${latest.name} · ${BlockTexts.weeks(latest.weeks)} · ${BlockTexts.workouts(latest.workoutCount)}",
                icon = Res.drawable.ic_copy_24,
                highlighted = true,
                onClick = onCopy,
            )
        }
        StartOption("Start from scratch", "Empty block, build it yourself", Res.drawable.ic_plus_24, false, onScratch)
        InfoBanner(
            "A copy keeps all workouts, exercises, sets, RPE and weight targets. You can change anything before creating it.",
            Res.drawable.ic_copy_18,
        )
    }
}

@Composable
private fun StartOption(title: String, subtitle: String, icon: DrawableResource, highlighted: Boolean, onClick: () -> Unit) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.bgSurface)
            .then(if (highlighted) Modifier.border(1.5.dp, colors.accentPrimary, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, if (highlighted) colors.textOnAccent else colors.accentPrimary, if (highlighted) colors.accentPrimary else colors.accentPrimarySoft, 48.dp, 24.dp, 14.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary)
            LogItText(subtitle, LogItTheme.typography.caption, colors.textSecondary)
        }
        LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
    }
}

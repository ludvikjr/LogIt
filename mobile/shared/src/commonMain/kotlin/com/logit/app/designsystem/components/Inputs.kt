package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItEffects.cardShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_filter_20
import com.logit.app.resources.ic_search_20
import com.logit.app.resources.ic_x_10

/**
 * Search field of the exercise library (Figma 149:11073, 149:11107): 49 dp surface field with
 * `icon/search`, a clear button while there is text and the square filter button next to it.
 */
@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onFilter: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search exercises",
    filterActive: Boolean = false,
) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            interactionSource = interaction,
            textStyle = LogItTheme.typography.body.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentPrimary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(49.dp)
                        .cardShadow(shape)
                        .clip(shape)
                        .background(colors.bgSurface)
                        .border(if (focused) 1.5.dp else 1.dp, if (focused) colors.accentPrimary else colors.borderSubtle, shape)
                        .padding(horizontal = 15.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LogItIcon(Res.drawable.ic_search_20, colors.textTertiary, Modifier.size(20.dp))
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) LogItText(placeholder, LogItTheme.typography.body, colors.textTertiary)
                        inner()
                    }
                    if (value.isNotEmpty()) {
                        Box(
                            Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(colors.textTertiary)
                                .clickable(role = Role.Button) { onValueChange("") }
                                .semantics { contentDescription = "Clear search" },
                            contentAlignment = Alignment.Center,
                        ) {
                            LogItIcon(Res.drawable.ic_x_10, colors.bgSurface, Modifier.size(10.dp))
                        }
                    }
                }
            },
        )
        Box(
            Modifier
                .size(49.dp)
                .cardShadow(shape)
                .clip(shape)
                .background(if (filterActive) colors.accentSecondarySoft else colors.bgSurface)
                .border(1.dp, colors.borderSubtle, shape)
                .clickable(role = Role.Button, onClick = onFilter)
                .semantics { contentDescription = "Filter exercises" },
            contentAlignment = Alignment.Center,
        ) {
            LogItIcon(Res.drawable.ic_filter_20, colors.accentSecondary, Modifier.size(20.dp))
        }
    }
}

/**
 * Number input of the exercise editor (Figma 259:12579 "Sets × reps", "Goal (kg)"): `bg/inset`
 * box, radius 12, 44 dp high, centered value; `status/danger` outline on error. The text is kept
 * while typing and [onValue] receives what was typed. [outlined] is the variant of the workout time
 * dialog (Figma 354:15379): `bg/surface`, 48 dp high, `text/tertiary` outline, `accent/primary`
 * while focused.
 */
@Composable
fun NumberField(
    value: String,
    onValue: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "–",
    decimal: Boolean = false,
    error: Boolean = false,
    label: String = "",
    outlined: Boolean = false,
) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(12.dp)
    var text by remember { mutableStateOf(value) }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val outline = when {
        error -> colors.statusDanger
        outlined && focused -> colors.accentPrimary
        outlined -> colors.textTertiary
        else -> null
    }
    // Follow outside changes (e.g. a stepper) without overwriting what is being typed ("7." stays).
    LaunchedEffect(value) { if (text.toDoubleOrNull() != value.toDoubleOrNull()) text = value }
    BasicTextField(
        value = text,
        onValueChange = { new ->
            val filtered = new.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) }.replace(',', '.')
            text = filtered
            onValue(filtered)
        },
        singleLine = true,
        textStyle = (if (outlined) LogItTheme.typography.title2 else LogItTheme.typography.bodyStrong).copy(color = colors.textPrimary, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(colors.accentPrimary),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number, imeAction = ImeAction.Done),
        interactionSource = interaction,
        modifier = modifier.semantics { contentDescription = label },
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (outlined) 48.dp else 44.dp)
                    .clip(shape)
                    .background(if (outlined) colors.bgSurface else colors.bgInset)
                    .then(if (outline != null) Modifier.border(1.5.dp, outline, shape) else Modifier)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (text.isEmpty()) LogItText(placeholder, LogItTheme.typography.bodyStrong, colors.textTertiary, textAlign = TextAlign.Center)
                inner()
            }
        },
    )
}

/** A read-only value box that opens a chooser (RPE range "7–8", Figma 259:12579). */
@Composable
fun ValueBox(text: String?, onClick: () -> Unit, modifier: Modifier = Modifier, placeholder: String = "–", error: Boolean = false) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(shape)
            .background(colors.bgInset)
            .then(if (error) Modifier.border(1.5.dp, colors.statusDanger, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        LogItText(text ?: placeholder, LogItTheme.typography.bodyStrong, if (text == null) colors.textTertiary else colors.textPrimary)
    }
}

/** Small label above a field ("Sets × reps", "RPE range"), `Redesign/Micro` in text/secondary. */
@Composable
fun MicroLabel(text: String, modifier: Modifier = Modifier) {
    LogItText(text, LogItTheme.typography.micro, LogItTheme.colors.textSecondary, modifier.padding(start = 2.dp))
}

/** A field with its [MicroLabel] above it. */
@Composable
fun LabeledField(label: String, modifier: Modifier = Modifier, trailingLabel: (@Composable () -> Unit)? = null, field: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().height(20.dp), verticalAlignment = Alignment.CenterVertically) {
            MicroLabel(label, Modifier.weight(1f))
            // The trailing control (e.g. the Goal/Cap switch) may be taller than the label row; it
            // overflows the row instead of being clipped, so fields in neighbouring columns stay aligned.
            trailingLabel?.let { Box(Modifier.wrapContentHeight(unbounded = true)) { it() } }
        }
        field()
    }
}

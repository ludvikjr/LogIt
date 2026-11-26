package com.logit.app.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme

/**
 * A set row of the workout (Figma `Set row`, Empty and Logged): set number, the achieved amount and
 * the weight with "kg". Empty fields show the prescribed values as hints; a filled set shows the
 * number in `accent/primary` (006 FR-012). Tapping the number of a filled set clears it.
 */
@Composable
fun SetRow(
    number: Int,
    amount: String,
    weight: String,
    amountHint: String,
    weightHint: String,
    amountUnit: String?,
    filled: Boolean,
    decimalAmount: Boolean,
    onAmount: (String) -> Unit,
    onWeight: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LogItTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .then(if (filled) Modifier.background(colors.accentPrimary) else Modifier.border(1.5.dp, colors.borderSubtle, CircleShape))
                .clickable(enabled = filled, role = Role.Button, onClick = onClear)
                .semantics { contentDescription = "Set $number" },
            contentAlignment = Alignment.Center,
        ) {
            LogItText(number.toString(), LogItTheme.typography.captionStrong, if (filled) colors.textOnAccent else colors.textSecondary)
        }
        SetField(amount, onAmount, amountHint, amountUnit, filled, decimalAmount, "Set $number amount", Modifier.weight(1f))
        SetField(weight, onWeight, weightHint, "kg", filled && weight.isNotEmpty(), true, "Set $number weight", Modifier.weight(1f))
    }
}

@Composable
private fun SetField(
    value: String,
    onValue: (String) -> Unit,
    hint: String,
    unit: String?,
    highlighted: Boolean,
    decimal: Boolean,
    label: String,
    modifier: Modifier,
) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onValue,
        singleLine = true,
        textStyle = LogItTheme.typography.bodyStrong.copy(color = colors.textPrimary, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(colors.accentPrimary),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier.semantics { contentDescription = label },
        decorationBox = { inner ->
            Row(
                Modifier
                    .height(40.dp)
                    .clip(shape)
                    .background(colors.bgSurface)
                    .border(1.5.dp, if (highlighted) colors.accentPrimary.copy(alpha = 0.3f) else colors.borderSubtle, shape)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Weighted, so the unit is measured first and never wraps next to a long value.
                Box(Modifier.weight(1f, fill = false), contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) LogItText(hint, LogItTheme.typography.body, colors.textTertiary)
                    inner()
                }
                if (unit != null && (value.isNotEmpty() || hint != "–")) LogItText(unit, LogItTheme.typography.caption, colors.textTertiary)
            }
        },
    )
}

/** Multi-line text field on a white card (Figma `Text area` of 146:10494, 147:10461). */
@Composable
fun TextArea(value: String, onValue: (String) -> Unit, placeholder: String, label: String, modifier: Modifier = Modifier, maxLength: Int = 500) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(18.dp)
    BasicTextField(
        value = value,
        onValueChange = { onValue(it.take(maxLength)) },
        textStyle = LogItTheme.typography.body.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accentPrimary),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 78.dp)
                    .clip(shape)
                    .background(colors.bgSurface)
                    .border(1.dp, colors.borderSubtle, shape)
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 22.dp),
            ) {
                if (value.isEmpty()) LogItText(placeholder, LogItTheme.typography.body, colors.textTertiary)
                inner()
            }
        },
    )
}

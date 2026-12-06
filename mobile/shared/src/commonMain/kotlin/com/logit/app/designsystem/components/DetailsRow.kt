package com.logit.app.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_lock_16
import org.jetbrains.compose.resources.DrawableResource

/**
 * Row of the details card (Figma 144:9862): 36 dp `accent/primary-soft` icon tile, label in
 * text/secondary and the value on the right. Error (derived state): label in `status/danger`
 * and the message below the row.
 */
@Composable
fun DetailsRow(
    label: String,
    icon: DrawableResource,
    modifier: Modifier = Modifier,
    error: String? = null,
    onClick: (() -> Unit)? = null,
    /** False when the message is shown elsewhere, e.g. below the card (Figma 333:13654). */
    showErrorText: Boolean = true,
    value: @Composable RowScope.() -> Unit,
) {
    val colors = LogItTheme.colors
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
                .padding(vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(
                icon,
                if (error != null) colors.statusDanger else colors.accentPrimary,
                if (error != null) colors.statusDangerSoft else colors.accentPrimarySoft,
                size = 36.dp,
                iconSize = 18.dp,
                radius = 11.dp,
            )
            LogItText(label, LogItTheme.typography.body, if (error != null) colors.statusDanger else colors.textSecondary)
            value()
        }
        if (showErrorText) {
            error?.let {
                LogItText(it, LogItTheme.typography.caption, colors.statusDanger, Modifier.fillMaxWidth().padding(bottom = 10.dp))
            }
        }
    }
}

/** Editable text or number value, right-aligned, with a placeholder and an optional unit suffix. */
@Composable
fun DetailsTextRow(
    label: String,
    icon: DrawableResource,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    suffix: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
) {
    val colors = LogItTheme.colors
    DetailsRow(label, icon, modifier, error) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = LogItTheme.typography.body.copy(color = colors.textPrimary, textAlign = TextAlign.End),
            cursorBrush = SolidColor(colors.accentPrimary),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization,
                autoCorrectEnabled = false,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions.Default,
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                        if (value.isEmpty()) {
                            LogItText(placeholder, LogItTheme.typography.body, colors.textTertiary, textAlign = TextAlign.End)
                        }
                        inner()
                    }
                    if (suffix != null && value.isNotEmpty()) {
                        LogItText(" $suffix", LogItTheme.typography.body, colors.textPrimary)
                    }
                }
            },
        )
    }
}

/**
 * Value chosen elsewhere (date picker); tapping the row opens the chooser. With [chevron] the row
 * ends with `icon/chevronRight` (block form, Figma 153:11358); without [onClick] it is read-only.
 */
@Composable
fun DetailsPickerRow(
    label: String,
    icon: DrawableResource,
    value: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: String? = null,
    chevron: Boolean = false,
) {
    val colors = LogItTheme.colors
    DetailsRow(label, icon, modifier, error, onClick = onClick) {
        LogItText(
            value ?: placeholder,
            if (value != null) LogItTheme.typography.bodyStrong else LogItTheme.typography.body,
            when {
                error != null -> colors.statusDanger
                value != null -> colors.textPrimary
                else -> colors.textTertiary
            },
            Modifier.weight(1f),
            TextAlign.End,
        )
        if (chevron) LogItIcon(Res.drawable.ic_chevron_right_18, if (error != null) colors.statusDanger else colors.textTertiary, Modifier.size(18.dp))
    }
}

/** Value that cannot be changed here (email from the invite): tertiary text with a lock. */
@Composable
fun DetailsReadOnlyRow(label: String, icon: DrawableResource, value: String, modifier: Modifier = Modifier) {
    val colors = LogItTheme.colors
    DetailsRow(label, icon, modifier) {
        LogItText(value, LogItTheme.typography.body, colors.textTertiary, Modifier.weight(1f), TextAlign.End)
        LogItIcon(Res.drawable.ic_lock_16, colors.textTertiary, Modifier.size(16.dp))
    }
}

/**
 * Read-only row of personal details (Figma `Detail row` 421:16135, 012): 40 dp
 * `accent/primary-soft` icon tile, the label in Body Strong and the value on the right in Caption
 * `text/secondary`. Not interactive (012 FR-003).
 */
@Composable
fun DetailRow(icon: DrawableResource, label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LogItTheme.colors
    Row(
        modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, size = 40.dp, iconSize = 20.dp, radius = 12.dp)
        LogItText(label, LogItTheme.typography.bodyStrong, colors.textPrimary, Modifier.weight(1f))
        LogItText(value, LogItTheme.typography.caption, colors.textSecondary, textAlign = TextAlign.End)
    }
}

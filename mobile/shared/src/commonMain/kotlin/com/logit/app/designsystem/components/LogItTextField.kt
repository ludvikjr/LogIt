package com.logit.app.designsystem.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.domain.PasswordStrength
import com.logit.app.resources.Res
import com.logit.app.resources.ic_lock_16
import com.logit.app.resources.ic_lock_18
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource

/**
 * Uppercase field label (`Redesign/Overline`, text/secondary). A [required] field is marked with an
 * asterisk in `status/danger` (Figma 180:11859).
 */
@Composable
fun FieldLabel(text: String, required: Boolean = false) {
    val colors = LogItTheme.colors
    val label = buildAnnotatedString {
        append(text.uppercase())
        if (required) withStyle(SpanStyle(color = colors.statusDanger)) { append(" *") }
    }
    BasicText(label, Modifier.padding(horizontal = 4.dp), style = LogItTheme.typography.overline.copy(color = colors.textSecondary))
}

/** Caption below a field: an error in `status/danger`, otherwise a hint in text/secondary. */
@Composable
fun FieldMessage(text: String, isError: Boolean) {
    val colors = LogItTheme.colors
    LogItText(
        text,
        LogItTheme.typography.caption,
        if (isError) colors.statusDanger else colors.textSecondary,
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
    )
}

/**
 * Labeled text field from Figma (180:11859): 52 dp, radius 14, leading 18 dp icon. Focused:
 * 1.5 dp accent border; error (derived state, research R12): 1.5 dp `status/danger` border with
 * the message below; read-only: `bg/inset` with a lock icon.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LogItTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    leadingIcon: DrawableResource,
    modifier: Modifier = Modifier,
    error: String? = null,
    required: Boolean = false,
    /** Called when the field loses focus, e.g. to validate the value after the user leaves it. */
    onFocusLost: (() -> Unit)? = null,
    readOnly: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    /** Custom keyboard action; without it "Next" moves focus to the next field as usual. */
    onImeAction: (() -> Unit)? = null,
    contentType: ContentType? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    supporting: (@Composable () -> Unit)? = null,
) {
    val colors = LogItTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)
    // Keeps the whole field visible above the keyboard, including the hint or error below it
    // (the strength indicator appears only after the first character is typed).
    val bringIntoView = remember { BringIntoViewRequester() }
    val hasSupporting = error != null || (supporting != null && value.isNotEmpty())
    var wasFocused by remember { mutableStateOf(false) }
    LaunchedEffect(focused) {
        if (wasFocused && !focused) onFocusLost?.invoke()
        wasFocused = focused
    }
    LaunchedEffect(focused, hasSupporting) {
        if (focused) {
            delay(KEYBOARD_ANIMATION_MS)
            bringIntoView.bringIntoView()
        }
    }
    val (borderWidth, borderColor) = when {
        error != null -> 1.5.dp to colors.statusDanger
        focused && !readOnly -> 1.5.dp to colors.accentPrimary
        else -> 1.dp to colors.borderSubtle
    }
    val iconTint = when {
        error != null -> colors.statusDanger
        focused && !readOnly -> colors.accentPrimary
        else -> colors.textTertiary
    }

    Column(modifier.fillMaxWidth().bringIntoViewRequester(bringIntoView), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label, required)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            readOnly = readOnly,
            singleLine = true,
            textStyle = LogItTheme.typography.body.copy(color = if (readOnly) colors.textTertiary else colors.textPrimary),
            cursorBrush = SolidColor(colors.accentPrimary),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization,
                autoCorrectEnabled = false,
                imeAction = imeAction,
            ),
            keyboardActions = onImeAction?.let { action -> KeyboardActions(onAny = { action() }) } ?: KeyboardActions.Default,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (contentType != null) Modifier.semantics { this.contentType = contentType } else Modifier),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(shape)
                        .background(if (readOnly) colors.bgInset else colors.bgSurface)
                        .border(borderWidth, borderColor, shape)
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LogItIcon(leadingIcon, iconTint, Modifier.size(18.dp))
                    Box(Modifier.weight(1f)) { inner() }
                    if (readOnly) LogItIcon(Res.drawable.ic_lock_16, colors.textTertiary, Modifier.size(16.dp))
                    trailing?.invoke()
                }
            },
        )
        when {
            error != null -> FieldMessage(error, isError = true)
            supporting != null -> supporting()
        }
    }
}

/**
 * Password field with "Show"/"Hide" and, when [strength] is given, the 4-segment strength
 * indicator with [hint] (FR-002, FR-011). Pasting is allowed so password managers work (FR-011a).
 */
@Composable
fun PasswordField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    strength: PasswordStrength? = null,
    hint: String? = null,
    error: String? = null,
    required: Boolean = false,
    newPassword: Boolean = false,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    LogItTextField(
        label = label,
        value = value,
        onValueChange = onValueChange,
        leadingIcon = Res.drawable.ic_lock_18,
        modifier = modifier,
        error = error,
        required = required,
        keyboardType = KeyboardType.Password,
        imeAction = imeAction,
        onImeAction = onImeAction,
        contentType = if (newPassword) ContentType.NewPassword else ContentType.Password,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            LogItText(
                if (visible) "Hide" else "Show",
                LogItTheme.typography.captionStrong,
                LogItTheme.colors.accentPrimary,
                Modifier.clickable(role = Role.Button) { visible = !visible },
            )
        },
        supporting = if (strength != null && value.isNotEmpty()) {
            { PasswordStrengthIndicator(strength, hint.orEmpty()) }
        } else {
            null
        },
    )
}

/** Four 4 dp segments (filled by level) and the hint caption (Figma 180:11897). */
@Composable
fun PasswordStrengthIndicator(strength: PasswordStrength, hint: String) {
    val colors = LogItTheme.colors
    val filled = strength.ordinal + 1
    val fill = when (strength) {
        PasswordStrength.WEAK -> colors.statusDanger
        PasswordStrength.FAIR -> colors.statusWarning
        PasswordStrength.GOOD, PasswordStrength.STRONG -> colors.accentPrimary
    }
    Column(
        Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(4) { index ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (index < filled) fill else colors.bgInset),
                )
            }
        }
        LogItText(hint, LogItTheme.typography.caption, colors.textSecondary, Modifier.fillMaxWidth())
    }
}

/** Time for the keyboard to finish opening before the field is scrolled into view. */
private const val KEYBOARD_ANIMATION_MS = 300L

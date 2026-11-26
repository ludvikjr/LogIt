package com.logit.app.designsystem.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.theme.LogItTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource

/**
 * Field with a sentence-case label and an icon tile (Figma 149:10856, invite form): radius 16,
 * 14 dp padding, 28 dp `accent/primary-soft` tile with a 15 dp icon. Focused: 1.5 dp accent
 * border; error (derived state, 001 research R12): 1.5 dp `status/danger` border, danger tile and
 * the message below.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TileTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    icon: DrawableResource,
    modifier: Modifier = Modifier,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
    contentType: ContentType? = null,
) {
    val colors = LogItTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(16.dp)
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(focused, error != null) {
        if (focused) {
            delay(300)
            bringIntoView.bringIntoView()
        }
    }
    val (borderWidth, borderColor) = when {
        error != null -> 1.5.dp to colors.statusDanger
        focused -> 1.5.dp to colors.accentPrimary
        else -> 1.dp to colors.borderSubtle
    }
    val (tileBackground, tileTint) = if (error != null) {
        colors.statusDangerSoft to colors.statusDanger
    } else {
        colors.accentPrimarySoft to colors.accentPrimary
    }

    Column(modifier.fillMaxWidth().bringIntoViewRequester(bringIntoView), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LogItText(label, LogItTheme.typography.captionStrong, colors.textSecondary, Modifier.padding(horizontal = 4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = LogItTheme.typography.body.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accentPrimary),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization,
                autoCorrectEnabled = false,
                imeAction = imeAction,
            ),
            keyboardActions = onImeAction?.let { action -> KeyboardActions(onAny = { action() }) } ?: KeyboardActions.Default,
            interactionSource = interaction,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (contentType != null) Modifier.semantics { this.contentType = contentType } else Modifier),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(colors.bgSurface)
                        .border(borderWidth, borderColor, shape)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconTile(icon, tileTint, tileBackground, size = 28.dp, iconSize = 15.dp, radius = 9.dp)
                    Box(Modifier.weight(1f)) { inner() }
                }
            },
        )
        error?.let { FieldMessage(it, isError = true) }
    }
}

enum class BannerTone { PRIMARY, SECONDARY, TERTIARY, DANGER }

/**
 * Note with an icon on a soft accent background (Figma 149:10871 primary, 149:10956 secondary):
 * radius 16, 14/12 dp padding, 18 dp icon, caption text in the accent color.
 */
@Composable
fun InfoBanner(text: String, icon: DrawableResource, modifier: Modifier = Modifier, tone: BannerTone = BannerTone.PRIMARY) {
    val colors = LogItTheme.colors
    val (background, content) = when (tone) {
        BannerTone.PRIMARY -> colors.accentPrimarySoft to colors.accentPrimary
        BannerTone.SECONDARY -> colors.accentSecondarySoft to colors.accentSecondary
        BannerTone.TERTIARY -> colors.accentTertiarySoft to colors.accentTertiary
        BannerTone.DANGER -> colors.statusDangerSoft to colors.statusDanger
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogItIcon(icon, content, Modifier.size(18.dp))
        LogItText(text, LogItTheme.typography.caption, content, Modifier.weight(1f))
    }
}

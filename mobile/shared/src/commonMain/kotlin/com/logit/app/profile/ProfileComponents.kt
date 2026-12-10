package com.logit.app.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.logit.app.designsystem.components.DetailRow
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.LogItDivider
import com.logit.app.designsystem.components.LogItIcon
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.ScreenHeading
import com.logit.app.designsystem.components.StatusChip
import com.logit.app.designsystem.components.initialsOf
import com.logit.app.designsystem.theme.LogItEffects.cardShadow
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.designsystem.components.ListSection
import com.logit.app.resources.ic_cake_18
import com.logit.app.resources.ic_chevron_right_18
import com.logit.app.resources.ic_lock_18
import com.logit.app.resources.ic_mail_18
import com.logit.app.resources.ic_phone_18
import com.logit.app.resources.ic_ruler_18
import com.logit.app.resources.ic_weight_20
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.DrawableResource

/** Texts of the profile (009). */
object ProfileTexts {
    const val LOAD_FAILED = "Can't load your profile. Check your connection and try again."
    const val NO_PLAN = "No plan"
    private val MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    /** "Client since July 2026" (FR-001, FR-004). */
    fun since(role: String, date: LocalDate) = "$role since ${MONTHS[date.month.ordinal]} ${date.year}"
}

/** The scrolling column of a profile with the "Account" / "Profile" heading (Figma 129:9631). */
@Composable
fun ProfileLayout(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        ScreenHeading(overline = "Account", title = "Profile", modifier = Modifier.padding(top = 4.dp))
        content()
    }
}

/**
 * The card of the profile (Figma 129:9635, 202:12538): the avatar with the ring, the name, the
 * "since" chip once loaded and optional content below (the coach's tiles).
 */
@Composable
fun ProfileCard(
    name: String,
    initial: String,
    since: String?,
    sinceIcon: DrawableResource,
    content: (@Composable () -> Unit)? = null,
    /** The client's card has 4 dp more above the name (Figma 129:9638). */
    extraSpace: Boolean = false,
) {
    val colors = LogItTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier.fillMaxWidth().cardShadow(shape).clip(shape).background(colors.bgSurface)
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(84.dp).clip(CircleShape).background(colors.accentPrimary).border(4.dp, colors.accentSecondary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            LogItText(initial, LogItTheme.typography.displayL, colors.textOnAccent)
        }
        if (extraSpace) Spacer(Modifier.height(4.dp))
        LogItText(name, LogItTheme.typography.title1, colors.textPrimary, textAlign = TextAlign.Center)
        since?.let { StatusChip(it, colors.accentPrimarySoft, colors.accentPrimary, sinceIcon) }
        content?.invoke()
    }
}

/** The tiles of the coach's card (Figma 202:12549): "Clients", "Blocks running", "Reviewed". */
@Composable
fun ProfileStats(stats: List<Pair<Int, String>>) {
    val colors = LogItTheme.colors
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        stats.forEach { (value, label) ->
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(colors.bgInset).padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                LogItText("$value", LogItTheme.typography.numberM, colors.textPrimary)
                LogItText(label, LogItTheme.typography.caption, colors.textSecondary, textAlign = TextAlign.Center)
            }
        }
    }
}

/**
 * The section "Privacy" of both profiles (Figma 425:16408, 425:16429; 009 FR-006a): the row
 * "Privacy policy" opening the policy the user confirmed at signup or activation.
 */
@Composable
fun PrivacySection(onOpenPrivacy: () -> Unit) {
    ListSection("Privacy") {
        ProfileRow(Res.drawable.ic_lock_18, "Privacy policy", onClick = onOpenPrivacy, subtitle = "How LogIt processes your data")
    }
}

/** A row of a profile section (Figma 129:9680, 202:12586): icon tile, title, value and chevron; tappable when [onClick] is set. */
@Composable
fun ProfileRow(icon: DrawableResource, title: String, value: String? = null, onClick: (() -> Unit)? = null, subtitle: String? = null) {
    val colors = LogItTheme.colors
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, colors.accentPrimary, colors.accentPrimarySoft, 40.dp, 20.dp, 12.dp)
        if (subtitle == null) {
            LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary, Modifier.weight(1f))
        } else {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                LogItText(title, LogItTheme.typography.bodyStrong, colors.textPrimary)
                LogItText(subtitle, LogItTheme.typography.caption, colors.textSecondary)
            }
        }
        value?.let { LogItText(it, LogItTheme.typography.caption, colors.textSecondary) }
        if (onClick != null) LogItIcon(Res.drawable.ic_chevron_right_18, colors.textTertiary, Modifier.size(18.dp))
    }
}

/**
 * The rows of the client's details (Figma 421:16207, 421:16627; 012 FR-001, FR-006): optional
 * "Email", "Date of birth", "Height", "Weight" and "Phone", separated by dividers. Read-only.
 */
@Composable
fun ClientDetailsRows(details: ClientDetails, today: LocalDate, withEmail: Boolean) {
    if (withEmail) {
        DetailRow(Res.drawable.ic_mail_18, "Email", details.email)
        LogItDivider()
    }
    DetailRow(Res.drawable.ic_cake_18, "Date of birth", ClientDetailsTexts.dateOfBirth(details.dateOfBirth, today))
    LogItDivider()
    DetailRow(Res.drawable.ic_ruler_18, "Height", ClientDetailsTexts.height(details.heightCm))
    LogItDivider()
    DetailRow(Res.drawable.ic_weight_20, "Weight", ClientDetailsTexts.weight(details.weightKg))
    LogItDivider()
    DetailRow(Res.drawable.ic_phone_18, "Phone", ClientDetailsTexts.phone(details.phone))
}

/** First initial of a name for the profile avatar. */
fun profileInitial(firstName: String) = initialsOf(firstName, "")

package com.logit.app.export

import com.logit.app.designsystem.components.LoadingIndicator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.logit.app.core.format.Dates
import com.logit.app.designsystem.components.Avatar
import com.logit.app.designsystem.components.DateField
import com.logit.app.designsystem.components.DividedItems
import com.logit.app.designsystem.components.FormatCard
import com.logit.app.designsystem.components.IconTile
import com.logit.app.designsystem.components.InfoBanner
import com.logit.app.designsystem.components.ListSection
import com.logit.app.designsystem.components.LogItButton
import com.logit.app.designsystem.components.LogItSheet
import com.logit.app.designsystem.components.LoadingOverlay
import com.logit.app.designsystem.components.LogItSwitch
import com.logit.app.designsystem.components.LogItText
import com.logit.app.designsystem.components.PlatformDatePicker
import com.logit.app.designsystem.components.RadioRow
import com.logit.app.designsystem.components.initialsOf
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.resources.Res
import com.logit.app.resources.ic_chart_20
import com.logit.app.resources.ic_check_18
import com.logit.app.resources.ic_table_20
import com.logit.app.resources.ic_upload_20
import com.logit.app.resources.ic_users_22
import kotlinx.datetime.LocalDate

private val CONTENT_TITLES = listOf(
    ExportContent.SETS to "Sets, reps & weights",
    ExportContent.RPE to "RPE & exercise ratings",
    ExportContent.COMMENTS to "Comments & check-ins",
    ExportContent.VIDEOS to "Video links",
)

/**
 * "Export results" (Figma 184:11927, 407:15872, 407:15999, 407:16107, 407:16247, 418:15993,
 * 415:15884; 011 FR-002 – FR-017): the client or all clients, the period with the custom range, the
 * content switches, the format cards and the export button with the 6a message above it; dimmed
 * while the file is created; after the file was sent or saved, the confirmation and "Done".
 */
@Composable
fun ExportSheet(viewModel: ExportViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    val colors = LogItTheme.colors
    val summary = state.summary
    val choices = state.choices
    var picking by remember { mutableStateOf<Boolean?>(null) } // true = start date, false = end date

    // FR-017: the sheet is dimmed while the file is created.
    Box(Modifier.fillMaxSize()) {
        LogItSheet(
            title = "Export results",
            onClose = onClose,
            footer = if (choices == null) null else {
                {
                    val exported = state.exported
                    if (exported != null) {
                        InfoBanner(ExportRules.exported(exported), Res.drawable.ic_check_18)
                        LogItButton(ExportRules.DONE, onClick = onClose)
                    } else {
                        state.message?.let { LogItText(it, LogItTheme.typography.caption, colors.statusDanger, Modifier.fillMaxWidth()) }
                        LogItButton(
                            ExportRules.buttonLabel(choices.format),
                            onClick = viewModel::export,
                            icon = Res.drawable.ic_upload_20,
                            enabled = ExportRules.canExport(choices),
                            loading = state.exporting,
                        )
                        LogItText(
                            ExportRules.SHARE_NOTE,
                            LogItTheme.typography.caption,
                            colors.textTertiary,
                            Modifier.fillMaxWidth(),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            },
        ) {
            if (state.loadFailed) LogItText(ExportRules.LOAD_FAILED, LogItTheme.typography.caption, colors.statusDanger)
            if (summary == null || choices == null) {
                if (!state.loadFailed) LoadingIndicator()
                return@LogItSheet
            }
            val allClients = viewModel.allClients

            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (allClients) {
                    IconTile(Res.drawable.ic_users_22, colors.textOnAccent, colors.accentPrimary, 44.dp, 22.dp, 22.dp)
                } else {
                    val name = summary.clientName.orEmpty()
                    Avatar(initialsOf(name.substringBefore(' '), ""), colors.accentPrimary, colors.textOnAccent)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    LogItText(if (allClients) "All clients" else summary.clientName.orEmpty(), LogItTheme.typography.bodyStrong, colors.textPrimary)
                    LogItText(ExportRules.headerLine(summary, allClients), LogItTheme.typography.caption, colors.textSecondary)
                }
            }

            ListSection("Period") {
                DividedItems(ExportRules.periods(summary)) { period ->
                    RadioRow(
                        ExportRules.title(period),
                        ExportRules.subtitle(period, summary, allClients, choices),
                        selected = choices.period == period,
                        onClick = { viewModel.selectPeriod(period) },
                    )
                }
                if (choices.period == ExportPeriod.RANGE) {
                    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateField("From", choices.from?.let(Dates::long).orEmpty(), onClick = { picking = true }, modifier = Modifier.weight(1f))
                        DateField("To", choices.to?.let(Dates::long).orEmpty(), onClick = { picking = false }, modifier = Modifier.weight(1f))
                    }
                }
            }

            ListSection("Include") {
                DividedItems(CONTENT_TITLES) { (content, title) ->
                    val checked = content in choices.content
                    Row(
                        Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = { viewModel.toggle(content) }).padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LogItText(title, LogItTheme.typography.body, colors.textPrimary, Modifier.weight(1f))
                        LogItSwitch(checked)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LogItText("FORMAT", LogItTheme.typography.overline, colors.textSecondary, Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp))
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FormatCard(
                        Res.drawable.ic_table_20, "Excel (XLSX)", "Formatted sheets for Excel or Numbers",
                        selected = choices.format == ExportFormat.XLSX, onClick = { viewModel.selectFormat(ExportFormat.XLSX) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    FormatCard(
                        Res.drawable.ic_chart_20, "CSV data", "Plain values for any spreadsheet",
                        selected = choices.format == ExportFormat.CSV, onClick = { viewModel.selectFormat(ExportFormat.CSV) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
        LoadingOverlay(state.exporting)
    }

    picking?.let { start ->
        val c = choices ?: return@let
        val today = remember { c.to ?: c.from }
        val initial = (if (start) c.from else c.to) ?: today ?: LocalDate(2026, 1, 1)
        PlatformDatePicker(
            initial = initial,
            maxDate = LocalDate(2100, 12, 31),
            onPicked = { date ->
                if (start) viewModel.setFrom(date) else viewModel.setTo(date)
                picking = null
            },
            onDismiss = { picking = null },
            minDate = LocalDate(2000, 1, 1),
            title = if (start) "Start date" else "End date",
        )
    }
}

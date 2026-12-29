package to.wim.snoozer.ui.settings

import android.app.StatusBarManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import to.wim.snoozer.R
import to.wim.snoozer.bedtime.BedtimeMonitor
import to.wim.snoozer.data.Appearance
import to.wim.snoozer.data.ThemeMode
import to.wim.snoozer.tile.SnoozeTileService
import to.wim.snoozer.ui.SettingsPage
import to.wim.snoozer.ui.theme.AppearanceSettings
import to.wim.snoozer.ui.theme.ExpandableSetting
import to.wim.snoozer.ui.theme.MainSwitch
import to.wim.snoozer.ui.theme.QuickSettingsIllustration
import to.wim.snoozer.ui.theme.SettingItem
import to.wim.snoozer.ui.theme.SettingsBlock
import to.wim.snoozer.ui.theme.SettingsFooter
import to.wim.snoozer.ui.theme.SettingsInfo
import to.wim.snoozer.ui.theme.SettingsNotice
import to.wim.snoozer.ui.theme.SettingsScaffold
import to.wim.snoozer.ui.theme.SettingsSection
import to.wim.snoozer.ui.theme.SwitchSetting
import to.wim.snoozer.ui.theme.TileDefaults
import to.wim.snoozer.ui.theme.rememberAppVersion
import to.wim.snoozer.ui.guide.ButtonIconSpacing
import to.wim.snoozer.ui.guide.NumberedSteps
import android.graphics.drawable.Icon as PlatformIcon

private const val TASKER_PACKAGE = "net.dinglisch.android.taskerm"

/**
 * Settings: a short list of pages when [page] is null, otherwise that page with the settings of
 * one subject.
 */
@Composable
fun SettingsScreen(
    page: SettingsPage?,
    onOpenPage: (SettingsPage) -> Unit,
    state: SettingsState,
    actions: SettingsActions,
    onBack: () -> Unit,
) {
    if (page == null) {
        SettingsList(state = state, onOpenPage = onOpenPage, onBack = onBack)
    } else {
        SettingsPageScreen(page = page, state = state, actions = actions, onBack = onBack)
    }
}

@Composable
private fun SettingsList(
    state: SettingsState,
    onOpenPage: (SettingsPage) -> Unit,
    onBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(R.string.menu_settings),
        backLabel = stringResource(R.string.action_back),
        onBack = onBack,
    ) {
        item(key = "snoozing") {
            SettingsSection(title = null) {
                PageRow(SettingsPage.Snoozing, state, onOpenPage)
                PageRow(SettingsPage.Mode, state, onOpenPage)
                PageRow(SettingsPage.Bedtime, state, onOpenPage)
            }
        }
        item(key = "automation") {
            SettingsSection(title = null) {
                PageRow(SettingsPage.Shortcuts, state, onOpenPage)
                PageRow(SettingsPage.Tasker, state, onOpenPage)
            }
        }
        item(key = "app") {
            SettingsSection(title = null) {
                PageRow(SettingsPage.Appearance, state, onOpenPage)
            }
        }
        item(key = "footer") {
            SettingsFooter("${stringResource(R.string.app_name)} ${rememberAppVersion()}")
        }
    }
}

@Composable
private fun PageRow(
    page: SettingsPage,
    state: SettingsState,
    onOpenPage: (SettingsPage) -> Unit,
) {
    SettingItem(
        title = stringResource(page.titleRes()),
        summary = pageSummary(page, state)?.let { summaryText(it) },
        icon = painterResource(page.iconRes()),
        onClick = { onOpenPage(page) },
    )
}

@Composable
private fun SettingsPageScreen(
    page: SettingsPage,
    state: SettingsState,
    actions: SettingsActions,
    onBack: () -> Unit,
) {
    SettingsScaffold(
        title = stringResource(page.titleRes()),
        backLabel = stringResource(R.string.action_back),
        onBack = onBack,
    ) {
        item(key = page.name) {
            when (page) {
                SettingsPage.Snoozing -> SnoozingPage(state, actions)
                SettingsPage.Mode -> ModePage(state, actions)
                SettingsPage.Bedtime -> BedtimePage(state, actions)
                SettingsPage.Shortcuts -> ShortcutsPage()
                SettingsPage.Tasker -> TaskerPage()
                SettingsPage.Appearance -> AppearancePage(state, actions)
            }
        }
    }
}

private fun pageSummary(
    page: SettingsPage,
    state: SettingsState,
): PageSummary? =
    when (page) {
        SettingsPage.Snoozing -> PageSummary.forSnoozing(state.toastEnabled, state.indicatorEnabled, state.toastBlocked || state.indicatorBlocked)
        SettingsPage.Mode -> PageSummary.forMode(state.modeSupported, state.modeEnabled, state.modeBlocked)
        SettingsPage.Bedtime -> PageSummary.forBedtime(state.followBedtime, state.bedtimeReady)
        SettingsPage.Appearance -> PageSummary.forAppearance(state.appearance.themeMode)
        SettingsPage.Shortcuts, SettingsPage.Tasker -> null
    }

@Composable
private fun summaryText(summary: PageSummary): String =
    when (summary) {
        PageSummary.On -> stringResource(R.string.tile_subtitle_on)
        PageSummary.Off -> stringResource(R.string.tile_subtitle_off)
        PageSummary.SetupNeeded -> stringResource(R.string.tile_subtitle_setup)
        PageSummary.Unsupported -> stringResource(R.string.setting_mode_unsupported)
        is PageSummary.Count -> stringResource(R.string.setting_state_count, summary.on, summary.total)
        is PageSummary.Theme -> stringResource(summary.mode.labelRes())
    }

@StringRes
private fun SettingsPage.titleRes(): Int =
    when (this) {
        SettingsPage.Snoozing -> R.string.section_snoozing
        SettingsPage.Mode -> R.string.section_mode
        SettingsPage.Bedtime -> R.string.section_bedtime
        SettingsPage.Shortcuts -> R.string.guide_shortcuts_title
        SettingsPage.Tasker -> R.string.guide_tasker_title
        SettingsPage.Appearance -> R.string.section_appearance
    }

@DrawableRes
private fun SettingsPage.iconRes(): Int =
    when (this) {
        SettingsPage.Snoozing -> R.drawable.ic_notifications_paused
        SettingsPage.Mode -> R.drawable.ic_do_not_disturb_on
        SettingsPage.Bedtime -> R.drawable.ic_bedtime
        SettingsPage.Shortcuts -> R.drawable.ic_widgets
        SettingsPage.Tasker -> R.drawable.ic_bolt
        SettingsPage.Appearance -> R.drawable.ic_palette
    }

data class SettingsState(
    val toastEnabled: Boolean,
    val toastBlocked: Boolean,
    val indicatorEnabled: Boolean,
    val indicatorBlocked: Boolean,
    val modeSupported: Boolean,
    val modeEnabled: Boolean,
    val modeBlocked: Boolean,
    val modeName: String,
    val followBedtime: Boolean,
    val bedtimeReady: Boolean,
    val bedtimeStatus: BedtimeMonitor.Status?,
    val appearance: Appearance,
)

class SettingsActions(
    val onToastEnabledChange: (Boolean) -> Unit,
    val onIndicatorEnabledChange: (Boolean) -> Unit,
    val onModeEnabledChange: (Boolean) -> Unit,
    val onModeNameSave: (String) -> Unit,
    val onOpenModeSettings: () -> Unit,
    val onFollowBedtimeChange: (Boolean) -> Unit,
    val onBedtimeCheckNow: () -> Unit,
    val onThemeModeChange: (ThemeMode) -> Unit,
    val onDynamicColorChange: (Boolean) -> Unit,
)

@Composable
private fun AppearancePage(
    state: SettingsState,
    actions: SettingsActions,
) {
    SettingsSection(title = null) {
        AppearanceSettings(
            themeLabel = stringResource(R.string.setting_theme_title),
            themeOptions = ThemeMode.entries.map { stringResource(it.labelRes()) },
            selectedTheme = state.appearance.themeMode.ordinal,
            onThemeSelect = { actions.onThemeModeChange(ThemeMode.entries[it]) },
            dynamicColorTitle = stringResource(R.string.setting_dynamic_color_title),
            dynamicColorSummary = stringResource(R.string.setting_dynamic_color_summary),
            dynamicColor = state.appearance.dynamicColor,
            onDynamicColorChange = actions.onDynamicColorChange,
            dynamicColorSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        )
    }
}

@StringRes
private fun ThemeMode.labelRes(): Int =
    when (this) {
        ThemeMode.System -> R.string.theme_system
        ThemeMode.Light -> R.string.theme_light
        ThemeMode.Dark -> R.string.theme_dark
    }

/** What Snoozer shows while it is snoozing. */
@Composable
private fun SnoozingPage(
    state: SettingsState,
    actions: SettingsActions,
) {
    SettingsSection(title = null) {
        SwitchSetting(
            title = stringResource(R.string.setting_toast_title),
            summary = null,
            checked = state.toastEnabled,
            onCheckedChange = actions.onToastEnabledChange,
            warning = if (state.toastBlocked) stringResource(R.string.setting_indicator_blocked) else null,
            onWarningClick = { actions.onToastEnabledChange(true) },
        )
        SwitchSetting(
            title = stringResource(R.string.setting_indicator_title),
            summary = null,
            checked = state.indicatorEnabled,
            onCheckedChange = actions.onIndicatorEnabledChange,
            warning = if (state.indicatorBlocked) stringResource(R.string.setting_indicator_blocked) else null,
            onWarningClick = { actions.onIndicatorEnabledChange(true) },
        )
    }
}

/** The page is about one switch (the mode on or off); its name and the link depend on it. */
@Composable
private fun ModePage(
    state: SettingsState,
    actions: SettingsActions,
) {
    val appName = stringResource(R.string.app_name)
    val displayName = state.modeName.ifBlank { appName }
    MainSwitch(
        title = stringResource(R.string.setting_mode_title),
        summary =
            stringResource(
                if (state.modeSupported) R.string.setting_mode_summary else R.string.setting_mode_unsupported,
            ),
        checked = state.modeSupported && state.modeEnabled,
        enabled = state.modeSupported,
        onCheckedChange = actions.onModeEnabledChange,
        modifier = Modifier.padding(top = 12.dp),
    )
    if (state.modeSupported && state.modeBlocked) {
        SettingsNotice(
            icon = painterResource(R.drawable.ic_info),
            title = stringResource(R.string.setting_mode_blocked),
            text = null,
            onClick = { actions.onModeEnabledChange(true) },
            modifier = Modifier.padding(top = 12.dp),
        )
    }
    if (state.modeSupported) {
        SettingsSection(title = null) {
            SettingsBlock {
                ModeNameField(current = displayName, onSave = actions.onModeNameSave)
            }
            if (state.modeEnabled && !state.modeBlocked) {
                SettingItem(
                    title = stringResource(R.string.setting_mode_open),
                    summary = null,
                    onClick = actions.onOpenModeSettings,
                    trailing = { OpensElsewhereIcon() },
                )
            }
        }
        SettingsInfo(stringResource(R.string.setting_mode_details))
    }
}

@Composable
private fun ModeNameField(
    current: String,
    onSave: (String) -> Unit,
) {
    var text by rememberSaveable(current) { mutableStateOf(current) }
    val changed = text.isNotBlank() && text.trim() != current
    val field: @Composable (Modifier) -> Unit = { modifier ->
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(MAX_MODE_NAME_LENGTH) },
            label = { Text(stringResource(R.string.setting_mode_name_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                    onDone = {
                        if (changed) onSave(text.trim())
                        defaultKeyboardAction(ImeAction.Done) // Closes the keyboard.
                    },
                ),
            modifier = modifier,
        )
    }
    val save: @Composable () -> Unit = {
        TextButton(onClick = { onSave(text.trim()) }, shapes = ButtonDefaults.shapes(), enabled = changed) {
            Text(stringResource(R.string.action_save))
        }
    }
    // With large text the button would leave the field too narrow to read, so it goes below.
    if (LocalDensity.current.fontScale >= 1.3f) {
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            field(Modifier.fillMaxWidth())
            save()
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            field(Modifier.weight(1f))
            save()
        }
    }
}

private const val MAX_MODE_NAME_LENGTH = 40

@Composable
private fun BedtimePage(
    state: SettingsState,
    actions: SettingsActions,
) {
    val context = LocalContext.current
    val commands = BedtimeMonitor.adbCommands(context.packageName).joinToString("\n")
    InfoBanner(
        text = stringResource(R.string.bedtime_experimental),
        modifier = Modifier.padding(start = TileDefaults.Margin, end = TileDefaults.Margin, top = 12.dp),
    )
    SettingsSection(title = null) {
        SwitchSetting(
            title = stringResource(R.string.setting_bedtime_title),
            summary = null,
            checked = state.followBedtime,
            onCheckedChange = actions.onFollowBedtimeChange,
            // Needs the adb permissions first; switching off always stays possible.
            enabled = state.bedtimeReady || state.followBedtime,
        )
        SettingsBlock {
            state.bedtimeStatus?.let { status ->
                Text(
                    text = stringResource(bedtimeStatusText(status)),
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                        when (status) {
                            BedtimeMonitor.Status.NeedsSetup, BedtimeMonitor.Status.Unreadable -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.primary
                        },
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            OutlinedButton(onClick = actions.onBedtimeCheckNow, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.bedtime_check_now))
            }
        }
        ExpandableSetting(
            key = "bedtime-setup",
            title = stringResource(R.string.bedtime_setup_title),
            initiallyExpanded = !state.bedtimeReady,
        ) {
            NumberedSteps(
                listOf(
                    stringResource(R.string.bedtime_step1),
                    stringResource(R.string.bedtime_step2),
                    stringResource(R.string.bedtime_step3),
                    stringResource(R.string.bedtime_step4),
                    stringResource(R.string.bedtime_step5),
                ),
            )
            SelectionContainer {
                // One line per command, scrolled sideways: wrapped, the long names broke mid-word.
                Text(
                    text = commands,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    softWrap = false,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.medium)
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                )
            }
            FilledTonalButton(onClick = { copyToClipboard(context, commands) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.bedtime_copy))
            }
            SectionText(stringResource(R.string.bedtime_setup))
        }
    }
}

@StringRes
internal fun bedtimeStatusText(status: BedtimeMonitor.Status): Int =
    when (status) {
        BedtimeMonitor.Status.NeedsSetup -> R.string.bedtime_status_needs_setup
        BedtimeMonitor.Status.Unreadable -> R.string.bedtime_status_unreadable
        BedtimeMonitor.Status.On -> R.string.bedtime_status_on
        BedtimeMonitor.Status.Off -> R.string.bedtime_status_off
    }

private fun copyToClipboard(
    context: Context,
    text: String,
) {
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("adb", text))
    // Android 13 and later show what was copied by themselves.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(context, R.string.bedtime_copied, Toast.LENGTH_SHORT).show()
}

@Composable
private fun ShortcutsPage() {
    val context = LocalContext.current
    val appName = stringResource(R.string.app_name)
    val tileName = stringResource(R.string.tile_label)
    val shortcutName = stringResource(R.string.shortcut_toggle_short)
    var addResult by rememberSaveable { mutableStateOf<Int?>(null) }

    QuickSettingsIllustration(icon = painterResource(R.drawable.ic_tile))
    SettingsSection(title = null) {
        SettingsBlock { SectionText(stringResource(R.string.guide_shortcuts_intro)) }
        ExpandableSetting(key = "shortcuts-tile", title = stringResource(R.string.guide_tile_title)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SectionText(stringResource(R.string.guide_tile_quick_add_body))
                Button(
                    onClick = { requestAddTile(context) { addResult = it } },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Text(
                        text = stringResource(R.string.guide_tile_quick_add_button),
                        modifier = Modifier.padding(start = ButtonIconSpacing),
                    )
                }
                addResult?.let { result ->
                    Text(
                        text = stringResource(tileResultMessage(result)),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
            NumberedSteps(
                listOf(
                    stringResource(R.string.guide_tile_step1),
                    stringResource(R.string.guide_tile_step2),
                    stringResource(R.string.guide_tile_step3, tileName),
                    stringResource(R.string.guide_tile_step4),
                ),
            )
        }
        ExpandableSetting(key = "shortcuts-launcher", title = stringResource(R.string.guide_shortcut_title)) {
            NumberedSteps(
                listOf(
                    stringResource(R.string.guide_shortcut_step1, appName),
                    stringResource(R.string.guide_shortcut_step2, shortcutName),
                    stringResource(R.string.guide_shortcut_step3),
                ),
            )
        }
    }
}

@Composable
private fun TaskerPage() {
    val context = LocalContext.current
    val appName = stringResource(R.string.app_name)
    var taskerLaunchIntent by remember { mutableStateOf(context.packageManager.getLaunchIntentForPackage(TASKER_PACKAGE)) }
    LifecycleResumeEffect(Unit) {
        // Tasker may have been installed meanwhile.
        taskerLaunchIntent = context.packageManager.getLaunchIntentForPackage(TASKER_PACKAGE)
        onPauseOrDispose { }
    }

    SettingsSection(title = null) {
        SettingsBlock {
            SectionText(stringResource(R.string.guide_tasker_intro, appName))
        }
        SettingItem(
            title = stringResource(if (taskerLaunchIntent != null) R.string.guide_tasker_open else R.string.guide_tasker_get),
            summary = null,
            onClick = {
                taskerLaunchIntent?.let { safeStart(context, it) } ?: openStoreListing(context)
            },
            trailing = { OpensElsewhereIcon() },
        )
        ExpandableSetting(key = "tasker-steps", title = stringResource(R.string.guide_tasker_steps_title)) {
            NumberedSteps(
                listOf(
                    stringResource(R.string.guide_tasker_step1),
                    stringResource(R.string.guide_tasker_step2, appName),
                    stringResource(R.string.guide_tasker_step3),
                    stringResource(R.string.guide_tasker_step4),
                ),
            )
        }
        ExpandableSetting(key = "tasker-other", title = stringResource(R.string.guide_tasker_other_title)) {
            SectionText(stringResource(R.string.guide_tasker_other_body))
        }
    }
}

/** Trailing icon of a row that opens another app or system settings. */
@Composable
private fun OpensElsewhereIcon() {
    Icon(painterResource(R.drawable.ic_open_in_new), contentDescription = null)
}

private fun requestAddTile(
    context: Context,
    onResult: (Int) -> Unit,
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    requestAddTileApi33(context, onResult)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun requestAddTileApi33(
    context: Context,
    onResult: (Int) -> Unit,
) {
    val statusBarManager = context.getSystemService(StatusBarManager::class.java) ?: return
    try {
        statusBarManager.requestAddTileService(
            ComponentName(context, SnoozeTileService::class.java),
            context.getString(R.string.tile_label),
            PlatformIcon.createWithResource(context, R.drawable.ic_tile),
            ContextCompat.getMainExecutor(context),
        ) { result -> onResult(result) }
    } catch (_: RuntimeException) {
        // Some launchers / OEM System UIs do not support the request.
        onResult(TILE_REQUEST_FAILED)
    }
}

/** Local marker for "the request could not even be made"; all platform error codes are > 2. */
private const val TILE_REQUEST_FAILED = -1

@StringRes
private fun tileResultMessage(result: Int): Int =
    when (result) {
        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> R.string.guide_tile_result_added
        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> R.string.guide_tile_result_already
        StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> R.string.guide_tile_result_not_added
        else -> R.string.guide_tile_result_error
    }

private fun openStoreListing(context: Context) {
    val market = Intent(Intent.ACTION_VIEW, "market://details?id=$TASKER_PACKAGE".toUri())
    val web = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$TASKER_PACKAGE".toUri())
    if (!safeStart(context, market)) safeStart(context, web)
}

private fun safeStart(
    context: Context,
    intent: Intent,
): Boolean =
    try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

package to.wim.snoozer.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import to.wim.snoozer.bedtime.BedtimeMonitor
import to.wim.snoozer.data.Appearance
import to.wim.snoozer.service.NotificationAccess
import to.wim.snoozer.service.SnoozeIndicator
import to.wim.snoozer.service.SnoozeMode
import to.wim.snoozer.snoozerApp
import to.wim.snoozer.ui.guide.AccessGuideScreen
import to.wim.snoozer.ui.home.HomeScreen
import to.wim.snoozer.ui.settings.SettingsActions
import to.wim.snoozer.ui.settings.SettingsScreen
import to.wim.snoozer.ui.settings.SettingsState
import to.wim.snoozer.ui.settings.bedtimeStatusText
import to.wim.snoozer.ui.theme.Motion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import to.wim.snoozer.ui.theme.OnResumeOrFocus

private val BackStackSaver =
    listSaver<SnapshotStateList<Screen>, String>(
        save = { stack -> stack.map { it.encode() } },
        restore = { texts -> Screen.decodeStack(texts).toMutableStateList() },
    )

@Composable
fun SnoozerNavigation(
    requested: Destination?,
    onRequestHandled: () -> Unit,
) {
    val app = LocalContext.current.snoozerApp
    val repository = app.repository
    val snoozed by repository.snoozeEnabled.collectAsStateWithLifecycle()
    val toastEnabled by repository.toastEnabled.collectAsStateWithLifecycle()
    val indicatorEnabled by repository.indicatorEnabled.collectAsStateWithLifecycle()
    val modeEnabled by repository.modeEnabled.collectAsStateWithLifecycle()
    val modeName by repository.modeName.collectAsStateWithLifecycle()
    val followBedtime by repository.followBedtime.collectAsStateWithLifecycle()
    val bedtimeStatus by BedtimeMonitor.status.collectAsStateWithLifecycle()
    val appearance by repository.appearance.collectAsStateWithLifecycle()
    val accessGranted = rememberNotificationAccessGranted()
    val context = LocalContext.current
    val activity = LocalActivity.current
    var canPostNotifications by remember { mutableStateOf(SnoozeIndicator.canPost(context)) }
    var canShowIndicator by remember { mutableStateOf(SnoozeIndicator.canShow(context)) }
    var hasPolicyAccess by remember { mutableStateOf(SnoozeMode.hasAccess(context)) }
    var bedtimeReady by remember { mutableStateOf(BedtimeMonitor.hasPermissions(context)) }
    OnResumeOrFocus {
        // Permission or access may have changed in Settings while we were away.
        app.refreshSnoozeCues()
        canPostNotifications = SnoozeIndicator.canPost(context)
        canShowIndicator = SnoozeIndicator.canShow(context)
        hasPolicyAccess = SnoozeMode.hasAccess(context)
        bedtimeReady = BedtimeMonitor.hasPermissions(context)
    }

    // Android 13+ needs the notification permission for the persistent notification and the toasts.
    var asking by remember { mutableStateOf(false) }
    var openSettingsIfDenied by remember { mutableStateOf(false) }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            asking = false
            canPostNotifications = SnoozeIndicator.canPost(context)
            canShowIndicator = SnoozeIndicator.canShow(context)
            app.refreshSnoozeCues()
            // The system stops showing the dialog after two refusals; then only Settings can help.
            val canAskAgain =
                activity != null &&
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
            if (!granted && openSettingsIfDenied && !canAskAgain) openAppNotificationSettings(context)
        }

    fun ensureCanPostNotifications(fromSettingsItem: Boolean) {
        if (SnoozeIndicator.canPost(context)) return
        val permissionMissing =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        if (permissionMissing) {
            // Android answers a second request at once with a refusal, over the dialog that is still open.
            if (asking) return
            asking = true
            openSettingsIfDenied = fromSettingsItem
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (fromSettingsItem) {
            // Permission granted but notifications switched off for the app in Settings.
            openAppNotificationSettings(context)
        }
    }

    val scope = rememberCoroutineScope()
    val backStack = rememberSaveable(saver = BackStackSaver) { mutableStateListOf(Screen.Home) }

    // Each screen keeps its scroll position while another one is on top of it.
    val screenStates = rememberSaveableStateHolder()

    fun push(screen: Screen) {
        if (backStack.last() != screen) backStack.add(screen)
    }

    fun pop() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    LaunchedEffect(requested) {
        if (requested != null) {
            if (requested == Destination.Home) {
                while (backStack.size > 1) pop()
            } else {
                push(Screen(requested))
            }
            onRequestHandled()
        }
    }

    BackHandler(enabled = backStack.size > 1) { pop() }

    val axisOffset = with(LocalDensity.current) { 30.dp.roundToPx() }
    AnimatedContent(
        targetState = backStack.last(),
        // Between two screens nothing covers the window, whose color follows the phone's theme, not the app's.
        modifier = Modifier.background(MaterialTheme.colorScheme.surface),
        transitionSpec = {
            Motion.sharedAxisX(forward = targetState.depth > initialState.depth, offsetPx = axisOffset)
        },
        label = "screen",
    ) { screen ->
        // A second tap would land on the screen that is still coming in, on whatever is under the finger.
        val settled = transition.currentState == transition.targetState
        DisposableEffect(screen) {
            // Closed for good, not just covered or rotated: next time it starts fresh.
            onDispose { if (screen !in backStack) screenStates.removeState(screen.encode()) }
        }
        Box(if (settled) Modifier else Modifier.ignoreTouches()) {
            screenStates.SaveableStateProvider(screen.encode()) {
                when (screen.destination) {
                    Destination.Home -> {
                        HomeScreen(
                            snoozed = snoozed == true,
                            accessGranted = accessGranted,
                            onSnoozeChange = { enabled ->
                                app.appScope.launch { repository.setSnoozeEnabled(enabled) }
                                if (enabled && indicatorEnabled) ensureCanPostNotifications(fromSettingsItem = false)
                            },
                            onOpenAccessGuide = { push(Screen(Destination.AccessGuide)) },
                            onOpenSettings = { push(Screen.Settings) },
                        )
                    }

                    Destination.AccessGuide -> {
                        AccessGuideScreen(accessGranted = accessGranted, onBack = ::pop)
                    }

                    Destination.Settings -> {
                        // One fresh Bedtime reading so the status line is current.
                        LifecycleResumeEffect(Unit) {
                            app.appScope.launch { BedtimeMonitor.read(app) }
                            onPauseOrDispose { }
                        }
                        SettingsScreen(
                            page = screen.page,
                            onOpenPage = { push(Screen.page(it)) },
                            state =
                                SettingsState(
                                    toastEnabled = toastEnabled,
                                    toastBlocked = toastEnabled && !canPostNotifications,
                                    indicatorEnabled = indicatorEnabled,
                                    indicatorBlocked = indicatorEnabled && !canShowIndicator,
                                    modeSupported = SnoozeMode.isSupported(),
                                    modeEnabled = modeEnabled,
                                    modeBlocked = modeEnabled && !hasPolicyAccess,
                                    modeName = modeName,
                                    followBedtime = followBedtime,
                                    bedtimeReady = bedtimeReady,
                                    bedtimeStatus = bedtimeStatus,
                                    appearance = appearance ?: Appearance(),
                                ),
                            actions =
                                SettingsActions(
                                    onToastEnabledChange = { enabled ->
                                        app.appScope.launch { repository.setToastEnabled(enabled) }
                                        // Android shows no toasts from an app in the background without it.
                                        if (enabled) ensureCanPostNotifications(fromSettingsItem = true)
                                    },
                                    onIndicatorEnabledChange = { enabled ->
                                        app.appScope.launch { repository.setIndicatorEnabled(enabled) }
                                        if (enabled) ensureCanPostNotifications(fromSettingsItem = true)
                                        if (enabled && SnoozeIndicator.canPost(context) && !SnoozeIndicator.canShow(context)) {
                                            openNotificationSettings(context, SnoozeIndicator.channelSettings(context))
                                        }
                                    },
                                    onModeEnabledChange = { enabled ->
                                        app.appScope.launch {
                                            repository.setModeEnabled(enabled)
                                            if (!enabled) {
                                                // Wait until everyone sees "off", so nothing recreates the mode.
                                                repository.cueSettings.first { it?.mode == false }
                                                SnoozeMode.remove(app)
                                                app.refreshSnoozeCues() // In case it was switched on again meanwhile.
                                            }
                                        }
                                        // Normally already granted together with notification access.
                                        if (enabled && !SnoozeMode.hasAccess(context)) openPolicyAccessSettings(context)
                                    },
                                    onModeNameSave = { name ->
                                        app.appScope.launch {
                                            repository.setModeName(name)
                                            SnoozeMode.rename(app, name)
                                            app.refreshSnoozeCues()
                                        }
                                    },
                                    onOpenModeSettings = { SnoozeMode.openSettings(context) },
                                    onFollowBedtimeChange = { enabled ->
                                        app.appScope.launch {
                                            repository.setFollowBedtime(enabled)
                                            BedtimeMonitor.read(app)
                                        }
                                    },
                                    onBedtimeCheckNow = {
                                        bedtimeReady = BedtimeMonitor.hasPermissions(context)
                                        scope.launch {
                                            // Also when the answer is the same as before: something has to happen on a tap.
                                            val status = BedtimeMonitor.read(app)
                                            Toast.makeText(context, bedtimeStatusText(status), Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onThemeModeChange = { mode -> app.appScope.launch { repository.setThemeMode(mode) } },
                                    onDynamicColorChange = { enabled -> app.appScope.launch { repository.setDynamicColor(enabled) } },
                                ),
                            onBack = ::pop,
                        )
                    }
                }
            }
        }
    }
}

/** Swallows every touch before the content sees it. */
private fun Modifier.ignoreTouches(): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }

private fun openPolicyAccessSettings(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        NotificationAccess.openAppInfo(context)
    }
}

private fun openAppNotificationSettings(context: Context) =
    openNotificationSettings(
        context,
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
    )

private fun openNotificationSettings(
    context: Context,
    intent: Intent,
) {
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        NotificationAccess.openAppInfo(context)
    }
}

/** Re-checked every time the app comes back, e.g. when returning from the system settings. */
@Composable
fun rememberNotificationAccessGranted(): Boolean {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(NotificationAccess.isGranted(context)) }
    OnResumeOrFocus { granted = NotificationAccess.isGranted(context) }
    return granted
}

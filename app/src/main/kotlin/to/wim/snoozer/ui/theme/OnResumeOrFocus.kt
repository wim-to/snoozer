package to.wim.snoozer.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Runs [check] each time the app comes back: from the system settings, or next to them on a split
 * screen, where the app never pauses but does get the focus again.
 */
@Composable
fun OnResumeOrFocus(check: () -> Unit) {
    val focused = LocalWindowInfo.current.isWindowFocused
    LifecycleResumeEffect(focused) {
        check()
        onPauseOrDispose { }
    }
}

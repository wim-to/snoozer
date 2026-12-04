package to.wim.snoozer.shortcut

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import to.wim.snoozer.R
import to.wim.snoozer.service.NotificationAccess
import to.wim.snoozer.snoozerApp
import to.wim.snoozer.ui.Destination
import to.wim.snoozer.ui.MainActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Invisible activity behind the launcher (long-press) shortcut. It toggles snoozing, confirms
 * with a toast and finishes immediately (it uses Theme.NoDisplay, so it must finish in onCreate).
 */
class ShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == ACTION_TOGGLE) {
            if (NotificationAccess.isGranted(this)) {
                toggle()
            } else {
                startActivity(
                    MainActivity.intent(this, Destination.AccessGuide).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
        finish()
    }

    private fun toggle() {
        val app = snoozerApp
        app.appScope.launch {
            val snoozed = app.repository.toggleSnooze()
            withContext(Dispatchers.Main) {
                Toast
                    .makeText(
                        app,
                        if (snoozed) R.string.feedback_snoozed else R.string.feedback_unsnoozed,
                        Toast.LENGTH_SHORT,
                    ).show()
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "to.wim.snoozer.action.TOGGLE"
    }
}

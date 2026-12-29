package to.wim.snoozer.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import to.wim.snoozer.ui.theme.SnoozerAppTheme

class MainActivity : ComponentActivity() {
    /** A screen requested through an intent (tile, shortcut), consumed by the UI once shown. */
    private val requestedDestination = mutableStateOf<Destination?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) requestedDestination.value = destinationFrom(intent)

        setContent {
            SnoozerAppTheme {
                SnoozerNavigation(
                    requested = requestedDestination.value,
                    onRequestHandled = { requestedDestination.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedDestination.value = destinationFrom(intent)
    }

    companion object {
        private const val EXTRA_DESTINATION = "to.wim.snoozer.extra.DESTINATION"

        /** NotificationManager.ACTION_AUTOMATIC_ZEN_RULE (constant inlined; class is API 24+). */
        private const val ACTION_AUTOMATIC_ZEN_RULE = "android.app.action.AUTOMATIC_ZEN_RULE"

        fun intent(
            context: Context,
            destination: Destination,
        ): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_DESTINATION, destination.name)
                // Also when a page of Android's settings is on top: back to this copy, not a second one.
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        private fun destinationFrom(intent: Intent?): Destination? {
            // Settings › Modes › Snoozer opens the app through this action.
            if (intent?.action == ACTION_AUTOMATIC_ZEN_RULE) return Destination.Settings
            // Any app can start this screen; extras it packed badly throw when they are read.
            val name = runCatching { intent?.getStringExtra(EXTRA_DESTINATION) }.getOrNull() ?: return null
            return Destination.entries.firstOrNull { it.name == name }
        }
    }
}

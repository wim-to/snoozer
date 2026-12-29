package to.wim.snoozer.service

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import to.wim.snoozer.R

/**
 * Shows "Notification from {app} snoozed" toasts. Bursts (for example when snoozing is switched
 * on with many notifications present) are collected first and shown as one toast: Android refuses
 * a fourth toast within 20 seconds, also when the earlier ones were replaced at once.
 *
 * Must be used from the main thread.
 */
class SnoozeToaster(
    private val context: Context,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val burst = ToastBurst()
    private var toast: Toast? = null

    fun announce(
        packageName: String,
        appName: CharSequence,
    ) {
        if (burst.add(packageName, appName)) handler.postDelayed(::show, COLLECT_MS)
    }

    private fun show() {
        val text =
            when (val content = burst.take()) {
                null -> return
                is ToastBurst.OneApp -> context.getString(R.string.toast_snoozed_from_app, content.name)
                is ToastBurst.Apps -> context.resources.getQuantityString(R.plurals.toast_snoozed_apps, content.count, content.count)
            }
        toast?.cancel()
        toast = Toast.makeText(context, text, Toast.LENGTH_SHORT).also { it.show() }
    }

    fun cancel() {
        handler.removeCallbacksAndMessages(null)
        burst.take()
        toast?.cancel()
        toast = null
    }

    private companion object {
        const val COLLECT_MS = 500L
    }
}

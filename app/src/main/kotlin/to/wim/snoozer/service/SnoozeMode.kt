package to.wim.snoozer.service

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.Condition
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import to.wim.snoozer.R
import to.wim.snoozer.ui.MainActivity

/**
 * Optional Android 15+ "mode" (an AutomaticZenRule owned by Snoozer) that is switched on while
 * snoozing. Snoozer creates it with Android's defaults and never changes what it does: the user
 * configures it under Settings › Modes (dim wallpaper, dark theme, who may interrupt, …) and can
 * combine it with other modes. Only the name is managed here. Only [remove], called when the user
 * switches the setting off, deletes it: a setting that merely reads as "off" (a damaged or restored
 * settings file) must not throw away what the user set up in the mode.
 */
object SnoozeMode {
    // Kept from the first version so modes created back then keep working.
    private val CONDITION_ID: Uri = "snoozer://mode/dim".toUri()

    @Volatile private var lastRuleId: String? = null

    @Volatile private var lastActive: Boolean? = null

    fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

    /** Managing modes needs notification policy ("Do Not Disturb") access. */
    fun hasAccess(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true

    /** Creates and (de)activates the mode so it matches the current state. Never deletes it. */
    @Synchronized
    fun apply(
        context: Context,
        enabled: Boolean,
        active: Boolean,
        name: String,
    ) {
        if (!isSupported()) return
        applyApi35(context, enabled, active, name.ifBlank { context.getString(R.string.app_name) })
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun applyApi35(
        context: Context,
        enabled: Boolean,
        active: Boolean,
        name: String,
    ) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!manager.isNotificationPolicyAccessGranted) return
        try {
            // Only rules owned by this app are returned.
            val existingId = manager.automaticZenRules.keys.firstOrNull()
            val id =
                existingId
                    ?: (if (enabled) manager.addAutomaticZenRule(buildRule(context, name)) else null)
                    ?: return
            // Every write changes the Do Not Disturb configuration (and wakes automation apps
            // watching it), so only send the state when it actually changes.
            val on = enabled && active
            val state = if (on) Condition.STATE_TRUE else Condition.STATE_FALSE
            // Android forgets the state when the user edits the mode or switches it off and on, so ask.
            // A mode the user stopped by hand stays stopped: Android keeps that until the state is false.
            if (id == lastRuleId && on == lastActive && manager.getAutomaticZenRuleState(id) == state) return
            manager.setAutomaticZenRuleState(
                id,
                Condition(CONDITION_ID, context.getString(R.string.mode_trigger_description), state),
            )
            lastRuleId = id
            lastActive = on
        } catch (error: RuntimeException) {
            // OEM builds or user-managed modes can refuse changes; the mode is a nice-to-have.
            Log.w("Snoozer", "Could not update the Snoozer mode", error)
        }
    }

    /** Deletes the mode with everything the user set up in it. */
    @Synchronized
    fun remove(context: Context) {
        if (!isSupported()) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!manager.isNotificationPolicyAccessGranted) return
        try {
            manager.automaticZenRules.keys.forEach(manager::removeAutomaticZenRule)
            lastRuleId = null
        } catch (error: RuntimeException) {
            Log.w("Snoozer", "Could not remove the Snoozer mode", error)
        }
    }

    /** Opens this mode's own page in Android's settings, or the Modes overview as a fallback. */
    fun openSettings(context: Context) {
        val ruleId =
            if (isSupported() && hasAccess(context)) {
                try {
                    context
                        .getSystemService(NotificationManager::class.java)
                        ?.automaticZenRules
                        ?.keys
                        ?.firstOrNull()
                } catch (_: RuntimeException) {
                    null
                }
            } else {
                null
            }
        val candidates =
            buildList {
                if (ruleId != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    add(
                        Intent(Settings.ACTION_AUTOMATIC_ZEN_RULE_SETTINGS)
                            .putExtra(Settings.EXTRA_AUTOMATIC_ZEN_RULE_ID, ruleId),
                    )
                }
                add(Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS))
                add(Intent(Settings.ACTION_SETTINGS))
            }
        for (intent in candidates) {
            try {
                if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // Try the next, more general, screen.
            }
        }
    }

    /**
     * Renames the mode. Called only when the user saves a new name in Snoozer; Android keeps a
     * name the user set in Settings › Modes, in which case this has no effect. Follow it with [apply].
     */
    @Synchronized
    fun rename(
        context: Context,
        name: String,
    ) {
        if (!isSupported()) return
        renameApi35(context, name.ifBlank { context.getString(R.string.app_name) })
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun renameApi35(
        context: Context,
        name: String,
    ) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!manager.isNotificationPolicyAccessGranted) return
        try {
            val (id, rule) = manager.automaticZenRules.entries.firstOrNull() ?: return
            if (rule.name != name) {
                manager.updateAutomaticZenRule(id, AutomaticZenRule.Builder(rule).setName(name).build())
                // Android switches a mode off when its app changes it, so the next [apply] sends the state again.
                lastActive = null
            }
        } catch (error: RuntimeException) {
            Log.w("Snoozer", "Could not rename the Snoozer mode", error)
        }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun buildRule(
        context: Context,
        name: String,
    ): AutomaticZenRule =
        // Android's defaults on purpose: no interruption filter or device effects of our own.
        // Android's default filter lets only priority calls and messages through.
        AutomaticZenRule
            .Builder(name, CONDITION_ID)
            .setType(AutomaticZenRule.TYPE_OTHER)
            .setConfigurationActivity(ComponentName(context, MainActivity::class.java))
            .setIconResId(R.drawable.ic_tile)
            .setTriggerDescription(context.getString(R.string.mode_trigger_description))
            .setManualInvocationAllowed(false)
            .build()
}

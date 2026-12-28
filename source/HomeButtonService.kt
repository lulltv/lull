package app.lull.launcher.home

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import app.lull.launcher.MainActivity
import app.lull.launcher.data.LauncherPrefs

/**
 * Sends the remote's Home button to Lull.
 *
 * Two mechanisms, because firmware differs:
 *  1. Key filtering: swallow KEYCODE_HOME and open Lull instead.
 *  2. Fallback: if the stock launcher still comes to the front (boot, or a build where
 *     Home isn't delivered to accessibility key filters), open Lull right after it.
 *
 * The fallback rests while the user is visiting the TV's own home screen on purpose
 * (Settings › Home button, [visiting]). The visit is over when an app is opened from there:
 * Home then leads back to Lull as usual. It cannot end on a Home press on that home screen
 * itself: on the Shield that press arrives neither as a key nor as a window change.
 */
class HomeButtonService : AccessibilityService() {

    private val prefs by lazy { LauncherPrefs(this) }
    private var lastLaunch = 0L

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME || !prefs.homeOverride) return false
        if (event.action == KeyEvent.ACTION_UP) { visiting = false; openLull() }
        return true // consume down and up so the stock launcher never opens
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!prefs.homeOverride) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val front = event.packageName?.toString() ?: return
        if (visiting) {
            // Still there, or one of the system's own panels over it: let it be. Anything else is an app.
            if (front !in STOCK_LAUNCHERS && front !in SYSTEM_PANELS && front != packageName) visiting = false
            return
        }
        if (front in STOCK_LAUNCHERS) openLull()
    }

    override fun onInterrupt() = Unit

    private fun openLull() {
        val now = SystemClock.uptimeMillis()
        if (now - lastLaunch < 600) return // debounce: key + window event arrive together
        lastLaunch = now
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_HOME, true)
        )
    }

    companion object {
        private val STOCK_LAUNCHERS = setOf(
            "com.google.android.tvlauncher",         // Android TV home (Shield)
            "com.google.android.leanbacklauncher",   // older Android TV
            "com.google.android.apps.tv.launcherx",  // Google TV
        )

        /** Windows that open over a home screen without leaving it: the system, its settings panel */
        private val SYSTEM_PANELS = setOf("android", "com.android.systemui", "com.android.tv.settings")

        /**
         * The user asked for the TV's own home screen: leave it alone until Lull shows again.
         * Kept in memory only, so a restart of Lull puts the rule back.
         */
        @Volatile var visiting = false

        /** The TV's own home screen, if this TV has one Lull knows: the intent that opens it. */
        fun stockHome(context: Context): Intent? = STOCK_LAUNCHERS.firstNotNullOfOrNull { name ->
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(name)
                .takeIf { context.packageManager.resolveActivity(it, 0) != null }
        }

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val me = ComponentName(context, HomeButtonService::class.java)
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}

package com.dero.juststudykorean

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.meaning.MeaningIndex
import com.dero.juststudykorean.nlp.NlpClient
import com.dero.juststudykorean.reminders.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class JustStudyApp : Application() {
    // dagger.Lazy: the :nlp process runs this class too, and must build none of them (D021-17)
    @Inject lateinit var prefs: dagger.Lazy<UserPrefs>
    @Inject lateinit var reminders: dagger.Lazy<ReminderScheduler>
    @Inject lateinit var nlp: dagger.Lazy<NlpClient>
    @Inject lateinit var meaningIndex: dagger.Lazy<MeaningIndex>

    private val main by lazy { Handler(Looper.getMainLooper()) }
    private val releaseKiwi = Runnable { releaseModels() }
    private val index = Runnable { meaningIndex.get().syncInBackground() }

    /** D021-15, D021-17: ends the :nlp process (Kiwi and the meaning model, with all their memory); it starts again when needed. */
    private fun releaseModels() = nlp.get().release()
    private var started = 0
    private var indexScheduled = false // each open checks (the model loads only for what has no vector yet); hidden, it stops

    override fun onCreate() {
        super.onCreate()
        if (getProcessName().endsWith(":nlp")) return // NlpService's own process: nothing of the app's start
        // D021-15, D021-17: the :nlp process ends after 1 minute in the background (it starts again when a screen needs it).
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) { if (started++ == 0) main.removeCallbacks(releaseKiwi) }
            override fun onActivityStopped(activity: Activity) {
                if (--started == 0) {
                    // D0211-3: the minute does not count while the phone sleeps (Handler uptime); screen off, it ends now
                    if (getSystemService(PowerManager::class.java).isInteractive) main.postDelayed(releaseKiwi, KIWI_IDLE_MS) else releaseModels()
                    // D0211-3: the background sync stops when the app is hidden, else its next batch binds :nlp again after the
                    // release (screen off, nobody using it); what it embedded stays and the rest goes on at the next open.
                    if (indexScheduled && !activity.isChangingConfigurations) { main.removeCallbacks(index); meaningIndex.get().stopBackground(); indexScheduled = false }
                }
            }
            override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) {
                // D021-17: the vectors of your notes, in the background, 10 s after the first frame (never in the start)
                if (!indexScheduled) { indexScheduled = true; activity.window.decorView.post { if (indexScheduled) main.postDelayed(index, INDEX_DELAY_MS) } }
            }
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        // D0211-3: the screen goes off with the app hidden: :nlp ends now. Still bound, Android would start it again if it
        // killed it while the phone sleeps.
        ContextCompat.registerReceiver(this, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { if (started == 0) { main.removeCallbacks(releaseKiwi); releaseModels() } }
        }, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
        // D11-7: without RECEIVE_BOOT_COMPLETED a reboot drops the alarm; opening the app once sets it again.
        // Main: DataStore reads off the main thread on its own; the alarm is set on main, never racing another caller.
        CoroutineScope(Dispatchers.Main).launch { reminders.get().schedule(prefs.get().reminder.first()) }
    }

    @Suppress("DEPRECATION") // TRIM_MEMORY_BACKGROUND: still what Android sends a backgrounded app under pressure
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND && !getProcessName().endsWith(":nlp")) releaseModels()
    }

    private companion object {
        const val KIWI_IDLE_MS = 60_000L
        const val INDEX_DELAY_MS = 10_000L
    }
}

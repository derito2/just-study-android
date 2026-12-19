package com.dero.juststudykorean

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks2
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.meaning.MeaningIndex
import com.dero.juststudykorean.kiwi.KiwiHolder
import com.dero.juststudykorean.meaning.MeaningModel
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread
import com.dero.juststudykorean.reminders.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class JustStudyApp : Application() {
    @Inject lateinit var prefs: UserPrefs
    @Inject lateinit var reminders: ReminderScheduler
    @Inject lateinit var kiwi: KiwiHolder
    @Inject lateinit var meaning: MeaningModel
    @Inject lateinit var meaningIndex: MeaningIndex

    private val main by lazy { Handler(Looper.getMainLooper()) }
    private val releaseKiwi = Runnable { releaseModels() }

    /** D021-15, D021-17: Kiwi and the meaning model, freed together; each loads again when it is needed. */
    private fun releaseModels() = thread(name = "models-release") { kiwi.release(); runBlocking { meaning.release() } }
    private var started = 0

    override fun onCreate() {
        super.onCreate()
        // D021-15, D021-17: Kiwi and the meaning model are freed after 1 minute in the background (it loads again when a screen needs it).
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) { if (started++ == 0) main.removeCallbacks(releaseKiwi) }
            override fun onActivityStopped(activity: Activity) { if (--started == 0) main.postDelayed(releaseKiwi, KIWI_IDLE_MS) }
            override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        // D021-17: the vectors of your notes, in the background and after the start (the first open of 0.21 indexes them all;
        // later opens only check that every fragment has one: the model does not load for that).
        main.postDelayed({ meaningIndex.syncInBackground() }, INDEX_DELAY_MS)
        // D11-7: without RECEIVE_BOOT_COMPLETED a reboot drops the alarm; opening the app once sets it again.
        // Main: DataStore reads off the main thread on its own; the alarm is set on main, never racing another caller.
        CoroutineScope(Dispatchers.Main).launch { reminders.schedule(prefs.reminder.first()) }
    }

    @Suppress("DEPRECATION") // TRIM_MEMORY_BACKGROUND: still what Android sends a backgrounded app under pressure
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) releaseModels()
    }

    private companion object {
        const val KIWI_IDLE_MS = 60_000L
        const val INDEX_DELAY_MS = 10_000L
    }
}

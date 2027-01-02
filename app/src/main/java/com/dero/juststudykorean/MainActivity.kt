package com.dero.juststudykorean

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import com.dero.juststudykorean.ai.AppForeground
import com.dero.juststudykorean.ai.NanoState
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.lifecycleScope
import com.dero.juststudykorean.data.prefs.ThemeMode
import com.dero.juststudykorean.data.documents.DocumentIndexer
import com.dero.juststudykorean.data.processing.ProcessingQueue
import com.dero.juststudykorean.processing.ProcessingService
import com.dero.juststudykorean.data.prefs.UserPrefs
import com.dero.juststudykorean.data.flashcards.FlashcardRepository
import com.dero.juststudykorean.data.progress.WordProgress
import com.dero.juststudykorean.ui.navigation.AppScaffold
import com.dero.juststudykorean.ui.splash.SplashOverlay
import com.dero.juststudykorean.ui.splash.SplashPreload
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.korean.READER_VERSION
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var prefs: UserPrefs
    @Inject lateinit var queue: ProcessingQueue
    @Inject lateinit var indexer: DocumentIndexer
    @Inject lateinit var nano: NanoState
    @Inject lateinit var words: WordProgress
    @Inject lateinit var flashcards: FlashcardRepository

    /** The Daily Reminder was touched: open All decks' session once (not again when the activity is recreated). */
    private var studyAll by mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == ACTION_STUDY_ALL) studyAll = true
    }

    override fun onStart() {
        super.onStart()
        AppForeground.started()
        nano.refresh() // AICore's state may have changed while the app was away (never starts a download)
    }

    override fun onStop() {
        AppForeground.stopped()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) SplashPreload.start(this) // after a rotation the splash is not shown again
        if (savedInstanceState == null && intent?.action == ACTION_STUDY_ALL) studyAll = true
        // A PDF left half processed (ColorOS closed the app): go on from its last saved stage.
        // Phase 11 (H-03 B): the first open on v6 writes word_state once, off the main thread (until then: on the fly).
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            words.ensureBuilt()
            // D021-14: the first open on 0.21 writes fsrs_state once from the whole history (due_at stays as it was).
            if (!prefs.fsrsBuilt.first()) { flashcards.rebuildFsrs(); prefs.setFsrsBuilt(true) }
        }
        lifecycleScope.launch {
            indexer.finishDeletes() // a PDF deleted just as the app was closed: its files go too (D0240-6)
            indexer.ensureIndex()
            if (prefs.readerVersion.first() < READER_VERSION) {
                indexer.settleDeleted() // what PDFs deleted before had left (D0240-7)
                indexer.topicsByDocument(); queue.readAgain(); prefs.setReaderVersion(READER_VERSION)
                words.rebuildWordState()
            }
            if (queue.hasWork()) ProcessingService.start(this@MainActivity)
        }
        setContent {
            // null until DataStore answers: the window background shows meanwhile (no flash of the wrong theme).
            val mode by prefs.themeMode.collectAsState(initial = null)
            val dark = when (mode ?: return@setContent) {
                ThemeMode.System -> isSystemInDarkTheme()
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
            }
            // Android keeps it: from the next launch the window before the first frame has the app's colour, not the system's.
            LaunchedEffect(mode) {
                getSystemService(android.app.UiModeManager::class.java).setApplicationNightMode(
                    when (mode) {
                        ThemeMode.Light -> android.app.UiModeManager.MODE_NIGHT_NO
                        ThemeMode.Dark -> android.app.UiModeManager.MODE_NIGHT_YES
                        else -> android.app.UiModeManager.MODE_NIGHT_AUTO
                    },
                )
            }
            // Also waited for: the bar comes out in the owner's order from its first frame (D022-15).
            val barOrder = prefs.barOrder.collectAsState(initial = null).value ?: return@setContent
            val scope = rememberCoroutineScope()
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    // Status bar icons follow the app theme, not only the system one.
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    // The bottom bar (`action`) goes under the system buttons: white buttons, no contrast scrim.
                    navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                )
                window.isNavigationBarContrastEnforced = false
                onDispose {}
            }
            JustStudyTheme(darkTheme = dark) {
                Box {
                    AppScaffold(
                        darkMode = dark,
                        onDarkMode = { on -> scope.launch { prefs.setThemeMode(if (on) ThemeMode.Dark else ThemeMode.Light) } },
                        studyAll = studyAll,
                        onStudyAllOpened = { studyAll = false },
                        barOrder = barOrder,
                        onBarOrder = { order -> scope.launch { prefs.setBarOrder(order) } },
                    )
                    SplashOverlay(dark)
                }
            }
        }
    }

    companion object {
        /** Only the reminder's explicit PendingIntent sets it; at most it opens a study session. */
        const val ACTION_STUDY_ALL = "com.dero.juststudykorean.action.STUDY_ALL"
    }
}

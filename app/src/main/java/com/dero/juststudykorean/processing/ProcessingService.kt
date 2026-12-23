package com.dero.juststudykorean.processing

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.dero.juststudykorean.MainActivity
import com.dero.juststudykorean.R
import com.dero.juststudykorean.data.documents.STAGE_CHUNKING
import com.dero.juststudykorean.data.documents.STAGE_EXTRACTING
import com.dero.juststudykorean.data.documents.STAGE_INDEXING
import com.dero.juststudykorean.data.documents.STAGE_PARSING
import com.dero.juststudykorean.data.meaning.MeaningIndex
import com.dero.juststudykorean.data.processing.ProcessingQueue
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Processes the queue in a foreground service (type dataSync) with a progress notification, one PDF at a time.
 * If ColorOS kills the app, the queue is still in Room: the next time the app opens it goes on from the last saved stage.
 * Without POST_NOTIFICATIONS the PDF is processed the same, without the notification.
 */
@AndroidEntryPoint
class ProcessingService : Service() {
    @Inject lateinit var queue: ProcessingQueue
    @Inject lateinit var meaning: MeaningIndex

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, notification(getString(R.string.processing_starting), 0), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        // Every start does its own run (D0213-6): a PDF uploaded while an earlier one prepares the search by meaning is
        // processed now. The queue and the index take one run at a time, and only the last start stops the service.
        scope.launch {
            try {
                do {
                    queue.runAll { _, stage ->
                        val step = STEPS.indexOf(stage).coerceAtLeast(0)
                        getSystemService(NotificationManager::class.java)
                            .notify(NOTIFICATION_ID, notification(getString(STAGE_NAMES.getValue(stage)), (step + 1) * 100 / STEPS.size))
                    }
                } while (queue.hasWork()) // a PDF queued while the last one finished
                // D021-17: one more stage, the vectors of the new fragments (nothing without the model)
                runCatching { meaning.sync() }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            } finally {
                if (stopSelfResult(startId)) stopForeground(STOP_FOREGROUND_REMOVE)
            }
        }
        return START_NOT_STICKY // the queue is in Room: the app starts it again when it opens
    }

    /** Android 15+: the daily dataSync time is used up. Stop now; the queue is in Room and goes on when the app opens. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        scope.coroutineContext.cancelChildren()
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    /** Touching the notification brings the app back (explicit and immutable, like the launcher's own intent). */
    private val open by lazy {
        val intent = Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    /** No file names or note text: the stage and how far it is. */
    private fun notification(text: String, percent: Int) = NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat_processing)
        .setContentIntent(open)
        .setContentTitle(getString(R.string.processing_title))
        .setContentText(text)
        .setProgress(100, percent, percent == 0)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .build()

    companion object {
        private const val CHANNEL = "processing"
        private const val NOTIFICATION_ID = 4
        private val STEPS = listOf(STAGE_EXTRACTING, STAGE_PARSING, STAGE_CHUNKING, STAGE_INDEXING)
        private val STAGE_NAMES = mapOf(
            STAGE_EXTRACTING to R.string.stage_extracting, STAGE_PARSING to R.string.stage_parsing,
            STAGE_CHUNKING to R.string.stage_chunking, STAGE_INDEXING to R.string.stage_indexing,
        )

        /** Starts processing what is queued; only from the foreground (an upload, Reprocess, or opening the app). */
        fun start(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.processing_channel), NotificationManager.IMPORTANCE_LOW))
            try {
                ContextCompat.startForegroundService(context, Intent(context, ProcessingService::class.java))
            } catch (e: IllegalStateException) {
                // Already in the background (ForegroundServiceStartNotAllowedException): the queue stays in Room and
                // starts the next time the app opens.
            }
        }
    }
}

package com.gar.galacticcapital.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Retires jobs installed by older builds. The ViewModel applies catch-up under its save lock. */
class OfflineSimulationWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = Result.success()
}

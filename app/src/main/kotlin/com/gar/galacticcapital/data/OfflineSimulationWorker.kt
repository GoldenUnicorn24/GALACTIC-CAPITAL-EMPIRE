package com.gar.galacticcapital.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.gar.galacticcapital.sim.engine.SimulationEngine
import com.gar.galacticcapital.sim.model.SimulationSpeed

/**
 * Optional background progression worker (WorkManager) when app is closed.
 * Advances the latest save slot ONLY if allowOfflineProgression is enabled by the player.
 */
class OfflineSimulationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val db = GameDatabase.getInstance(applicationContext)
        val repo = GameRepository(db.saveSlotDao())
        val slots = repo.getAllSlots()
        val latest = slots.firstOrNull() ?: return Result.success()
        val state = runCatching { SimulationEngine.importFromJson(latest.stateJson) }.getOrNull()
            ?: return Result.success()
        if (!state.allowOfflineProgression) return Result.success()

        val elapsed = System.currentTimeMillis() - state.lastSavedEpochMs
        val updated = SimulationEngine.applyOfflineElapsedTime(state, elapsed, SimulationSpeed.X1)
        repo.saveState(latest.slotId, updated)
        return Result.success()
    }
}

package com.studioao.imagen.data.queue

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.studioao.imagen.StudioAoImagenApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ImageGenerationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext as StudioAoImagenApp
        val queueDao = app.database.queueDao()
        val providerManager = app.providerManager

        // Verificar batería y estado térmico
        val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val batteryStatus = applicationContext.registerReceiver(null, batteryFilter)
        val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
        val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: 100
        val batteryPct = level * 100 / scale.toFloat()

        if (batteryPct < 15) {
            // Reintentar cuando tenga más batería para proteger el dispositivo
            return@withContext Result.retry()
        }

        val pendingTasks = queueDao.getPendingTasks()
        if (pendingTasks.isEmpty()) {
            return@withContext Result.success()
        }

        for (task in pendingTasks) {
            queueDao.updateTask(task.copy(status = "PROCESSING"))
            val genResult = providerManager.generateTextToImage(task.prompt)
            if (genResult.success && genResult.bitmap != null) {
                app.cacheManager.saveToCache(task.prompt, genResult.bitmap)
                queueDao.updateTask(task.copy(status = "COMPLETED"))
            } else {
                if (task.retryCount < 3) {
                    queueDao.updateTask(task.copy(status = "PENDING", retryCount = task.retryCount + 1))
                } else {
                    queueDao.updateTask(task.copy(status = "FAILED"))
                }
            }
        }

        Result.success()
    }
}

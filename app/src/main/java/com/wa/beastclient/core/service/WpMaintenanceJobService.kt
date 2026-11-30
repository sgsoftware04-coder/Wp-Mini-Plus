package com.wa.beastclient.core.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.wa.beastclient.domain.accounts.BackupCenterManager
import com.wa.beastclient.domain.storage.StoragePerformanceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Native Android JobScheduler worker handling scheduled cache maintenance
 * and automatic local backup snapshots.
 */
class WpMaintenanceJobService : JobService() {

    override fun onStartJob(params: JobParameters?): Boolean {
        val jobId = params?.jobId ?: return false
        val appCtx = applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (jobId) {
                    MAINTENANCE_JOB_ID -> {
                        StoragePerformanceManager.init(appCtx)
                        if (StoragePerformanceManager.perfConfig.value.autoCachePurgeEnabled) {
                            val freed = StoragePerformanceManager.runCacheAndMemoryClean(appCtx)
                            Log.i(TAG, "Scheduled cache maintenance freed $freed bytes")
                        }
                    }
                    BACKUP_JOB_ID -> {
                        BackupCenterManager.init(appCtx)
                        val res = BackupCenterManager.createLocalSnapshot(appCtx, triggerType = "AUTO")
                        Log.i(TAG, "Scheduled backup result=${res.isSuccess}")
                    }
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = false

    companion object {
        private const val TAG = "WpMaintenanceJob"
        private const val MAINTENANCE_JOB_ID = 42101
        private const val BACKUP_JOB_ID = 42102

        fun scheduleMaintenance(context: Context, intervalHours: Int) {
            val appCtx = context.applicationContext
            val scheduler = appCtx.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val intervalMs = (intervalHours.coerceIn(6, 168).toLong()) * 3_600_000L
            val job = JobInfo.Builder(
                MAINTENANCE_JOB_ID,
                ComponentName(appCtx, WpMaintenanceJobService::class.java)
            )
                .setPersisted(true)
                .setRequiresBatteryNotLow(true)
                .setPeriodic(intervalMs)
                .build()
            runCatching { scheduler.schedule(job) }
        }

        fun cancelMaintenance(context: Context) {
            val scheduler = context.applicationContext
                .getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            runCatching { scheduler.cancel(MAINTENANCE_JOB_ID) }
        }

        fun scheduleBackup(context: Context, intervalHours: Int) {
            val appCtx = context.applicationContext
            val scheduler = appCtx.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val intervalMs = (intervalHours.coerceIn(24, 168).toLong()) * 3_600_000L
            val job = JobInfo.Builder(
                BACKUP_JOB_ID,
                ComponentName(appCtx, WpMaintenanceJobService::class.java)
            )
                .setPersisted(true)
                .setRequiresBatteryNotLow(true)
                .setPeriodic(intervalMs)
                .build()
            runCatching { scheduler.schedule(job) }
        }

        fun cancelBackup(context: Context) {
            val scheduler = context.applicationContext
                .getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            runCatching { scheduler.cancel(BACKUP_JOB_ID) }
        }
    }
}

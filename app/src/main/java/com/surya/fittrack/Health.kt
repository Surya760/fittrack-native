package com.surya.fittrack

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

data class HealthSnapshot(
    val steps: Int, val kcal: Int, val hr: Int, val sleepMin: Int, val weightKg: Double?
)

/** Reads step/calorie/heart-rate/sleep/weight data from Health Connect (fed by Fitbit, Samsung Health, etc.). */
object Health {
    val permissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class)
    )

    fun available(ctx: Context): Boolean =
        HealthConnectClient.getSdkStatus(ctx) == HealthConnectClient.SDK_AVAILABLE

    suspend fun readToday(ctx: Context): HealthSnapshot = withContext(Dispatchers.IO) {
        val client = HealthConnectClient.getOrCreate(ctx)
        val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        val now = Instant.now()
        val range = TimeRangeFilter.between(start, now)
        val full = setOf(StepsRecord.COUNT_TOTAL, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL, HeartRateRecord.BPM_AVG)
        // One missing permission fails the whole aggregate, so fall back to steps+calories only.
        val agg = try { client.aggregate(AggregateRequest(full, range)) }
            catch (e: Exception) {
                client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL), range))
            }
        val steps = (agg[StepsRecord.COUNT_TOTAL] ?: 0L).toInt()
        val kcal = (agg[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0).toInt()
        val hr = (agg[HeartRateRecord.BPM_AVG] ?: 0L).toInt()

        val dayAgo = now.minus(Duration.ofHours(24))
        val sleepMin = runCatching {
            client.readRecords(ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(dayAgo, now)))
                .records.sumOf { Duration.between(it.startTime, it.endTime).toMinutes() }.toInt()
        }.getOrDefault(0)

        val monthAgo = now.minus(Duration.ofDays(30))
        val weightKg = runCatching {
            client.readRecords(ReadRecordsRequest(WeightRecord::class, TimeRangeFilter.between(monthAgo, now)))
                .records.maxByOrNull { it.time }?.weight?.inKilograms
        }.getOrNull()

        HealthSnapshot(steps, kcal, hr, sleepMin, weightKg)
    }

    fun scheduleSync(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<HealthSyncWorker>(3, TimeUnit.HOURS).build()
        WorkManager.getInstance(ctx)
            .enqueueUniquePeriodicWork("fittrack_health_sync", ExistingPeriodicWorkPolicy.KEEP, req)
    }
}

class HealthSyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        if (Health.available(applicationContext)) {
            Store(applicationContext).syncHealth(Health.readToday(applicationContext))
        }
        Result.success()
    } catch (e: Exception) {
        Result.retry()
    }
}

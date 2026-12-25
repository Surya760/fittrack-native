package com.surya.fittrack

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/** Reads step + active-calorie totals from Health Connect (fed by Fitbit, Samsung Health, etc.). */
object Health {
    val permissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    )

    fun available(ctx: Context): Boolean =
        HealthConnectClient.getSdkStatus(ctx) == HealthConnectClient.SDK_AVAILABLE

    /** Today's (steps, active kcal) from Health Connect. */
    suspend fun readToday(ctx: Context): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val client = HealthConnectClient.getOrCreate(ctx)
        val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        val now = java.time.Instant.now()
        val res = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(start, now)
            )
        )
        val steps = (res[StepsRecord.COUNT_TOTAL] ?: 0L).toInt()
        val kcal = (res[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories ?: 0.0).toInt()
        steps to kcal
    }
}

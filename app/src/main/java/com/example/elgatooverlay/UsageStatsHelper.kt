package com.example.elgatooverlay

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Process
import java.util.Calendar

data class RecentAppInfo(
    val packageName: String,
    val appName: String,
    val appIcon: Drawable?,
    val launchIntent: Intent?
)

data class AppUsageStat(
    val packageName: String,
    val appName: String,
    val appIcon: Drawable?,
    val durationMs: Long
) {
    fun formattedDuration(): String {
        val totalSecs = durationMs / 1000
        val hours = totalSecs / 3600
        val mins = (totalSecs % 3600) / 60
        return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    }
}

data class WellbeingStats(
    val totalScreenTimeMs: Long,
    val topApps: List<AppUsageStat>
) {
    fun formattedTotalTime(): String {
        val totalSecs = totalScreenTimeMs / 1000
        val hours = totalSecs / 3600
        val mins = (totalSecs % 3600) / 60
        return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    }
}

object UsageStatsHelper {

    fun hasUsagePermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun getMostRecentApp(context: Context): RecentAppInfo? {
        if (!hasUsagePermission(context)) return getFallbackAppInfo(context)

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return getFallbackAppInfo(context)

        val endTime = System.currentTimeMillis()
        val startTime = endTime - (1000 * 60 * 60 * 24) // 24 hours ago

        val usageStatsList = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        )

        if (usageStatsList.isNullOrEmpty()) {
            return getFallbackAppInfo(context)
        }

        val packageManager = context.packageManager

        val mostRecent = usageStatsList
            .filter { it.packageName != context.packageName }
            .filter {
                try {
                    val intent = packageManager.getLaunchIntentForPackage(it.packageName)
                    intent != null
                } catch (_: Exception) {
                    false
                }
            }
            .maxByOrNull { it.lastTimeUsed }

        if (mostRecent == null) return getFallbackAppInfo(context)

        return try {
            val appInfo = packageManager.getApplicationInfo(mostRecent.packageName, 0)
            val appName = packageManager.getApplicationLabel(appInfo).toString()
            val appIcon = packageManager.getApplicationIcon(appInfo)
            val launchIntent = packageManager.getLaunchIntentForPackage(mostRecent.packageName)
            RecentAppInfo(mostRecent.packageName, appName, appIcon, launchIntent)
        } catch (_: Exception) {
            getFallbackAppInfo(context)
        }
    }

    fun getTodayWellbeingStats(context: Context): WellbeingStats {
        if (!hasUsagePermission(context)) {
            return WellbeingStats(0L, emptyList())
        }

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return WellbeingStats(0L, emptyList())

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val usageStatsList = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            startTime,
            endTime
        ) ?: emptyList()

        val pm = context.packageManager

        val validStats = usageStatsList
            .filter { it.totalTimeInForeground > 0 }
            .filter { it.packageName != context.packageName }
            .groupBy { it.packageName }
            .mapValues { entry -> entry.value.sumOf { it.totalTimeInForeground } }

        val totalTime = validStats.values.sum()

        val topAppsList = validStats.entries
            .sortedByDescending { it.value }
            .take(3)
            .mapNotNull { entry ->
                try {
                    val appInfo = pm.getApplicationInfo(entry.key, 0)
                    val label = pm.getApplicationLabel(appInfo).toString()
                    val icon = pm.getApplicationIcon(appInfo)
                    AppUsageStat(entry.key, label, icon, entry.value)
                } catch (_: Exception) {
                    null
                }
            }

        return WellbeingStats(totalTime, topAppsList)
    }

    private fun getFallbackAppInfo(context: Context): RecentAppInfo? {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
        val target = resolveInfos.firstOrNull { it.activityInfo.packageName != context.packageName }
            ?: return null

        val pkgName = target.activityInfo.packageName
        val label = target.loadLabel(pm).toString()
        val icon = target.loadIcon(pm)
        val launchIntent = pm.getLaunchIntentForPackage(pkgName)
        return RecentAppInfo(pkgName, label, icon, launchIntent)
    }
}

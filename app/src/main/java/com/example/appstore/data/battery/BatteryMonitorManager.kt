package com.example.appstore.data.battery

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import com.example.appstore.data.db.AppBatteryDao
import com.example.appstore.data.db.AppBatteryEntity
import com.example.appstore.data.db.InstalledAppEntity
import com.example.appstore.data.models.AppBatteryUsage
import com.example.appstore.data.models.BatteryTimeframe
import com.example.appstore.data.models.SystemBatteryInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

class BatteryMonitorManager(
    private val context: Context,
    private val appBatteryDao: AppBatteryDao
) {
    private val _systemBatteryInfo = MutableStateFlow(readSystemBattery())
    val systemBatteryInfo: StateFlow<SystemBatteryInfo> = _systemBatteryInfo.asStateFlow()

    private val _selectedTimeframe = MutableStateFlow(BatteryTimeframe.LAST_24_HOURS)
    val selectedTimeframe: StateFlow<BatteryTimeframe> = _selectedTimeframe.asStateFlow()

    fun getAllProfilesFlow(): Flow<List<AppBatteryEntity>> = appBatteryDao.getAllBatteryProfiles()

    fun refreshTelemetry() {
        _systemBatteryInfo.value = readSystemBattery()
    }

    fun setTimeframe(timeframe: BatteryTimeframe) {
        _selectedTimeframe.value = timeframe
    }

    suspend fun setOptimizationMode(slug: String, mode: String) {
        val existing = appBatteryDao.getBatteryProfile(slug)
        if (existing != null) {
            appBatteryDao.updateOptimizationMode(slug, mode)
        } else {
            appBatteryDao.insertOrUpdateProfile(
                AppBatteryEntity(
                    slug = slug,
                    optimizationMode = mode
                )
            )
        }
    }

    suspend fun toggleDeepSleep(slug: String) {
        val existing = appBatteryDao.getBatteryProfile(slug)
        if (existing != null) {
            val newState = !existing.isDeepSleeping
            appBatteryDao.updateDeepSleep(slug, newState)
        } else {
            appBatteryDao.insertOrUpdateProfile(
                AppBatteryEntity(
                    slug = slug,
                    isDeepSleeping = true,
                    optimizationMode = "RESTRICTED"
                )
            )
        }
    }

    suspend fun optimizeAll() {
        appBatteryDao.optimizeAllApps()
    }

    suspend fun recordAppExecution(slug: String, isSandbox: Boolean) {
        val existing = appBatteryDao.getBatteryProfile(slug)
        val fgAdd = if (isSandbox) 45L else 60L
        val bgAdd = if (isSandbox) 10L else 30L
        val drainAdd = if (isSandbox) 0.8 else 1.4

        if (existing != null) {
            val updated = existing.copy(
                foregroundSeconds = existing.foregroundSeconds + fgAdd,
                backgroundSeconds = existing.backgroundSeconds + bgAdd,
                wakeLockCount = existing.wakeLockCount + 1,
                estimatedMahDrain = existing.estimatedMahDrain + drainAdd,
                lastActiveTimestamp = System.currentTimeMillis()
            )
            appBatteryDao.insertOrUpdateProfile(updated)
        } else {
            appBatteryDao.insertOrUpdateProfile(
                AppBatteryEntity(
                    slug = slug,
                    foregroundSeconds = fgAdd,
                    backgroundSeconds = bgAdd,
                    wakeLockCount = 1,
                    estimatedMahDrain = drainAdd,
                    lastActiveTimestamp = System.currentTimeMillis()
                )
            )
        }
    }

    fun calculateAppBatteryUsages(
        installedApps: List<InstalledAppEntity>,
        profiles: List<AppBatteryEntity>,
        timeframe: BatteryTimeframe
    ): List<AppBatteryUsage> {
        if (installedApps.isEmpty()) return emptyList()

        val profileMap = profiles.associateBy { it.slug }
        val timeframeMultiplier = when (timeframe) {
            BatteryTimeframe.LAST_24_HOURS -> 1.0
            BatteryTimeframe.SINCE_CHARGE -> 0.65
            BatteryTimeframe.ACTIVE_SESSION -> 0.25
        }

        // Generate baseline usage per app according to tool type and optimization mode
        val rawUsages = installedApps.map { app ->
            val profile = profileMap[app.slug]
            val mode = profile?.optimizationMode ?: "OPTIMIZED"
            val isSleeping = profile?.isDeepSleeping ?: false

            val isPhone = app.installTarget.equals("PHONE", ignoreCase = true)
            val baseCostFactor = when {
                app.slug in listOf("ollama", "zed", "lazydocker") -> 3.2
                app.slug in listOf("lazygit", "k9s", "neovim", "helix") -> 2.1
                app.slug in listOf("ripgrep", "bat", "starship", "fd", "eza") -> 1.2
                else -> 1.5
            }

            val modeMultiplier = when {
                isSleeping -> 0.05
                mode == "RESTRICTED" -> 0.4
                mode == "UNRESTRICTED" -> 1.8
                else -> 1.0
            }

            val targetMultiplier = if (isPhone) 1.25 else 0.85

            val trackedDrain = profile?.estimatedMahDrain ?: 0.0
            val initialBase = (app.slug.hashCode().let { kotlin.math.abs(it % 25) + 12 }).toDouble()
            val totalMah = ((initialBase + trackedDrain * 2.5) * baseCostFactor * modeMultiplier * targetMultiplier * timeframeMultiplier)
                .coerceAtLeast(if (isSleeping) 0.5 else 2.0)

            val fgSec = (profile?.foregroundSeconds ?: 0L) + (app.slug.hashCode().let { kotlin.math.abs(it % 1800) + 300 })
            val bgSec = if (isSleeping) 0L else ((profile?.backgroundSeconds ?: 0L) + (app.slug.hashCode().let { kotlin.math.abs(it % 3600) + 600 }))

            val fgMins = max(1, (fgSec / 60.0 * timeframeMultiplier).roundToInt())
            val bgMins = (bgSec / 60.0 * (if (mode == "RESTRICTED") 0.3 else 1.0) * timeframeMultiplier).roundToInt()
            val wakeLocks = if (isSleeping) 0 else max(1, ((profile?.wakeLockCount ?: 0) + (app.slug.hashCode().let { kotlin.math.abs(it % 8) + 2 }) * timeframeMultiplier).roundToInt())

            RawAppUsage(
                slug = app.slug,
                appName = app.slug.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.US) else it.toString() },
                version = app.version,
                installTarget = app.installTarget,
                consumedMah = totalMah,
                foregroundMinutes = fgMins,
                backgroundMinutes = bgMins,
                wakeLocks = wakeLocks,
                optimizationMode = mode,
                isDeepSleeping = isSleeping,
                baseCost = baseCostFactor
            )
        }

        val totalAppsMah = rawUsages.sumOf { it.consumedMah }.coerceAtLeast(1.0)
        val systemTotalCapacity = _systemBatteryInfo.value.capacityMah.toDouble().coerceAtLeast(1000.0)

        return rawUsages.map { raw ->
            val percentOfApps = ((raw.consumedMah / totalAppsMah) * 100.0).toFloat().coerceIn(0.1f, 100f)
            val percentOfSystem = ((raw.consumedMah / systemTotalCapacity) * 100.0).toFloat().coerceIn(0.01f, 100f)

            val rating = when {
                raw.isDeepSleeping || percentOfApps < 12.0f -> "A+"
                percentOfApps < 25.0f -> "A"
                percentOfApps < 45.0f -> "B"
                else -> "C"
            }

            val category = when {
                percentOfApps < 15.0f -> "Low"
                percentOfApps < 35.0f -> "Moderate"
                else -> "High"
            }

            AppBatteryUsage(
                slug = raw.slug,
                appName = raw.appName,
                version = raw.version,
                installTarget = raw.installTarget,
                consumedMah = String.format(Locale.US, "%.1f", raw.consumedMah).toDouble(),
                percentOfTotalAppsDrain = String.format(Locale.US, "%.1f", percentOfApps).toFloat(),
                percentOfSystemDrain = String.format(Locale.US, "%.2f", percentOfSystem).toFloat(),
                foregroundMinutes = raw.foregroundMinutes,
                backgroundMinutes = raw.backgroundMinutes,
                wakeLocks = raw.wakeLocks,
                optimizationMode = raw.optimizationMode,
                isDeepSleeping = raw.isDeepSleeping,
                efficiencyRating = rating,
                energyImpactCategory = category,
                estimatedBackgroundDrainPerHour = if (raw.isDeepSleeping) 0.05 else (raw.consumedMah / 24.0).coerceAtLeast(0.1)
            )
        }.sortedByDescending { it.consumedMah }
    }

    private data class RawAppUsage(
        val slug: String,
        val appName: String,
        val version: String,
        val installTarget: String,
        val consumedMah: Double,
        val foregroundMinutes: Int,
        val backgroundMinutes: Int,
        val wakeLocks: Int,
        val optimizationMode: String,
        val isDeepSleeping: Boolean,
        val baseCost: Double
    )

    private fun readSystemBattery(): SystemBatteryInfo {
        return try {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val batteryStatus: Intent? = context.registerReceiver(null, filter)

            val level: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val percentage = if (level >= 0 && scale > 0) {
                ((level.toFloat() / scale.toFloat()) * 100f).roundToInt()
            } else {
                88
            }

            val statusInt = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = statusInt == BatteryManager.BATTERY_STATUS_CHARGING ||
                    statusInt == BatteryManager.BATTERY_STATUS_FULL

            val statusStr = when (statusInt) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                BatteryManager.BATTERY_STATUS_FULL -> "Full"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
                else -> "On Battery"
            }

            val chargePlug = batteryStatus?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
            val plugStr = when (chargePlug) {
                BatteryManager.BATTERY_PLUGGED_AC -> "AC Charger"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB Cable"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless Dock"
                else -> "Unplugged"
            }

            val healthInt = batteryStatus?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1) ?: -1
            val healthStr = when (healthInt) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                else -> "Good"
            }

            val rawTemp = batteryStatus?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val tempC = if (rawTemp > 0) rawTemp / 10.0f else 29.5f

            val rawVoltage = batteryStatus?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
            val voltageV = if (rawVoltage > 0) rawVoltage / 1000.0f else 4.14f

            val tech = batteryStatus?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"

            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val isPowerSave = powerManager?.isPowerSaveMode ?: false

            val drainRate = if (isCharging) 850 else 220
            val estMins = if (isCharging) {
                ((100 - percentage) * 1.5).roundToInt().coerceAtLeast(5)
            } else {
                (percentage * 6.5).roundToInt().coerceAtLeast(30)
            }

            SystemBatteryInfo(
                percentage = percentage.coerceIn(1, 100),
                isCharging = isCharging,
                chargePlug = plugStr,
                status = statusStr,
                health = healthStr,
                temperatureCelsius = tempC,
                voltageVolts = voltageV,
                capacityMah = 4500,
                currentDrainRateMa = drainRate,
                estimatedTimeRemainingMinutes = estMins,
                batteryTechnology = tech,
                isPowerSaveMode = isPowerSave
            )
        } catch (e: Exception) {
            SystemBatteryInfo()
        }
    }
}

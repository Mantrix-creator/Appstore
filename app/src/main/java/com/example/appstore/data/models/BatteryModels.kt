package com.example.appstore.data.models

data class SystemBatteryInfo(
    val percentage: Int = 100,
    val isCharging: Boolean = false,
    val chargePlug: String = "None", // AC, USB, Wireless, None
    val status: String = "Discharging", // Charging, Discharging, Full, Not Charging
    val health: String = "Good", // Good, Overheat, Dead, Over Voltage, Cold, Unknown
    val temperatureCelsius: Float = 28.5f,
    val voltageVolts: Float = 4.12f,
    val capacityMah: Int = 4500,
    val currentDrainRateMa: Int = 210,
    val estimatedTimeRemainingMinutes: Int = 480,
    val batteryTechnology: String = "Li-ion",
    val isPowerSaveMode: Boolean = false
)

data class AppBatteryUsage(
    val slug: String,
    val appName: String,
    val version: String,
    val installTarget: String, // "SANDBOX" or "PHONE"
    val consumedMah: Double,
    val percentOfTotalAppsDrain: Float,
    val percentOfSystemDrain: Float,
    val foregroundMinutes: Int,
    val backgroundMinutes: Int,
    val wakeLocks: Int,
    val optimizationMode: String = "OPTIMIZED", // OPTIMIZED, RESTRICTED, UNRESTRICTED
    val isDeepSleeping: Boolean = false,
    val efficiencyRating: String = "A", // A+, A, B, C
    val energyImpactCategory: String = "Low", // Low, Moderate, High
    val estimatedBackgroundDrainPerHour: Double = 0.5
)

enum class BatteryTimeframe(val id: String, val title: String, val subtitle: String) {
    LAST_24_HOURS("24h", "Last 24 Hours", "Past day of usage"),
    SINCE_CHARGE("since_charge", "Since Last Charge", "Current discharge cycle"),
    ACTIVE_SESSION("active", "Real-Time Session", "Live process activity")
}

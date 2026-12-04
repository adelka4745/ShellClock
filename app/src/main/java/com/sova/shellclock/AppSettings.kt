package com.sova.shellclock

enum class ThemeStyle(val label: String) {
    AUTO("Авто (по системе)"),
    LIGHT("Светлая"),
    CLASSIC_DARK("Классическая тёмная"),
    OLED_BLACK("Глубокая чёрная (OLED)"),
    AURORA("Северное сияние"),
    SUNSET("Закат"),
    NEON("Неон"),
    FOREST("Лесная"),
    ROSE("Розовая"),
    MATERIAL_BLUE("Классический синий"),
    SEA_WAVE("Морская волна"),
    RETRO("Ретро-неон"),
    COSMOS("Космос"),
    MATERIAL_LIGHT("Material Light"),
    NEW_YEAR("Новый год")
}

enum class AppIconStyle(val label: String, val alias: String, val drawableRes: Int) {
    CLASSIC("Классическая", "LauncherClassic", R.drawable.ic_launcher_s),
    CLOCK("Обычные часы", "LauncherClock", R.drawable.ic_app_clock),
    NEW_YEAR_CLOCK("Новогодние часы", "LauncherNewYearClock", R.drawable.ic_app_newyear_clock),
    NEW_YEAR_CLASSIC("Классическая новогодняя", "LauncherNewYearClassic", R.drawable.ic_app_newyear_classic);

    companion object {
        fun fromOrdinal(value: Int): AppIconStyle = entries.getOrElse(value) { CLASSIC }

        // Иконка меняется переключением activity-alias: включаем выбранный и отключаем остальные
        fun apply(context: android.content.Context, style: AppIconStyle) {
            val pm = context.packageManager
            entries.forEach { entry ->
                val state = if (entry == style) android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                pm.setComponentEnabledSetting(
                    android.content.ComponentName(context, "com.sova.shellclock.${entry.alias}"),
                    state,
                    android.content.pm.PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}

enum class SortType(val label: String) {
    BY_NAME("По названию городов (А-Я)"),
    BY_TIMEZONE("По названию часовых поясов"),
    BY_UTC_OFFSET("По смещению UTC")
}

data class AppSettings(
    val themeStyle: ThemeStyle = ThemeStyle.AUTO,
    val sizeMultiplier: Float = 1.0f,
    val timeFormat: Int = 24,
    val showSeconds: Boolean = true,
    val sortType: SortType = SortType.BY_NAME,
    val showDateUnderClock: Boolean = false,
    val hideEmptyRegions: Boolean = true,
    val showTimezoneName: Boolean = false,
    val isDeveloperMode: Boolean = false,
    val customColor: Int? = null,
    val mainCityName: String? = null,
    val appLanguage: String = "ru",
    val timeZoneId: String? = null,
    val hourlyChime: Boolean = false
) {
    companion object {
        val DEFAULT = AppSettings()
        fun clampSize(value: Float): Float =
            if (value.isNaN() || value.isInfinite()) 1.0f else value.coerceIn(0.8f, 1.5f)
    }
    fun normalized(): AppSettings = copy(sizeMultiplier = clampSize(sizeMultiplier))
}

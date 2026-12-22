package com.sova.shellclock

// hue — цветовая группа для списка выбора: 0 красный … 10 чёрный; -1 для системных и светлых тем
enum class ThemeStyle(val label: String, val hue: Int) {
    AUTO("Авто (по системе)", -1),
    LIGHT("Светлая", -1),
    MATERIAL_LIGHT("Material Light", -1),
    NEW_YEAR("Новый год", 0),
    RUBY("Рубин — Красный", 0),
    SUNSET("Закат", 1),
    HALLOWEEN("Хэллоуин — Оранжевый", 1),
    SUMMER("Лето — Жёлтый", 2),
    AMBER("Янтарь — Жёлтый", 2),
    RETRO("Ретро-неон", 2),
    FOREST("Лесная", 3),
    SPRING("Весна — Зелёный", 3),
    MINT("Мята — Зелёный", 3),
    LIME("Лайм — Зелёный", 3),
    SEA_WAVE("Морская волна", 4),
    TURQUOISE("Бирюза — Бирюзовый", 4),
    CLASSIC_DARK("Классическая тёмная", 5),
    MATERIAL_BLUE("Классический синий", 5),
    AURORA("Северное сияние", 5),
    MIDNIGHT("Полночь — Синий", 5),
    OCEAN("Океан — Синий", 5),
    NEON("Неон", 6),
    COSMOS("Космос", 6),
    DUSK("Сумерки — Фиолетовый", 6),
    ULTRAVIOLET("Ультрафиолет — Фиолетовый", 6),
    ROSE("Розовая", 7),
    SAKURA("Сакура — Розовый", 7),
    FUCHSIA("Фуксия — Розовый", 7),
    AUTUMN("Осень — Коричневый", 8),
    CHOCOLATE("Шоколад — Коричневый", 8),
    COFFEE("Кофе — Коричневый", 8),
    GRAPHITE("Графит — Серый", 9),
    STEEL("Сталь — Серый", 9),
    CHARCOAL("Уголь — Серый", 9),
    OLED_BLACK("Глубокая чёрная (OLED)", 10),
    NIGHT_BLACK("Ночь — Чёрный", 10)
}

enum class AppIconStyle(val label: String, val alias: String, val drawableRes: Int) {
    CLASSIC("Классическая", "LauncherClassic", R.drawable.ic_launcher_s),
    CLOCK("Обычные часы", "LauncherClock", R.drawable.ic_app_clock),
    NEW_YEAR_CLOCK("Новогодние часы", "LauncherNewYearClock", R.drawable.ic_app_newyear_clock),
    NEW_YEAR_CLASSIC("Классическая новогодняя", "LauncherNewYearClassic", R.drawable.ic_app_newyear_classic),
    HALLOWEEN_CLASSIC("Хэллоуинская классика", "LauncherHalloweenClassic", R.drawable.ic_app_halloween_classic),
    HALLOWEEN_CLOCK("Хэллоуинские часы", "LauncherHalloweenClock", R.drawable.ic_app_halloween_clock),
    SUMMER_CLOCK("Летние часы", "LauncherSummerClock", R.drawable.ic_app_summer_clock),
    SPRING_CLASSIC("Весенняя классика", "LauncherSpringClassic", R.drawable.ic_app_spring_classic),
    SPRING_CLOCK("Весенние часы", "LauncherSpringClock", R.drawable.ic_app_spring_clock),
    AUTUMN_CLASSIC("Осенняя классика", "LauncherAutumnClassic", R.drawable.ic_app_autumn_classic),
    AUTUMN_CLOCK("Осенние часы", "LauncherAutumnClock", R.drawable.ic_app_autumn_clock),
    SUMMER_CLASSIC("Летняя классика", "LauncherSummerClassic", R.drawable.ic_app_summer_classic);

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

fun currentAiBrand(context: android.content.Context): AiBrand = AiBrand.fromOrdinal(
    context.getSharedPreferences("shellclock_prefs", android.content.Context.MODE_PRIVATE).getInt("ai_brand", 0)
)

enum class AiBrand(val label: String, val alias: String) {
    SOVA("SovaAI", "LauncherSovaAi"),
    ZED("ZedAI", "LauncherZedAi");

    companion object {
        fun fromOrdinal(value: Int): AiBrand = entries.getOrElse(value) { SOVA }

        // Включаем один из двух activity-alias, второй отключаем
        fun apply(context: android.content.Context, brand: AiBrand) {
            val pm = context.packageManager
            entries.forEach { entry ->
                val state = if (entry == brand) android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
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

// Заготовка иконки: классический силуэт "S" или циферблат часов
enum class IconTemplate(val label: String) {
    CLASSIC("Классический силуэт"),
    CLOCK("Часы")
}

enum class IconShapeType { CIRCLE, SQUARE, TRIANGLE, STAR, DIAMOND }

// x, y — центр фигурки в долях иконки (0..1); size — доля от стороны иконки (0..1)
data class IconShape(val type: IconShapeType, val x: Float, val y: Float, val size: Float, val color: Int) {
    fun encode(): String = "${type.name},$x,$y,$size,$color"

    companion object {
        fun decode(text: String): IconShape? {
            val parts = text.split(',')
            if (parts.size != 5) return null
            val type = IconShapeType.entries.firstOrNull { it.name == parts[0] } ?: return null
            return IconShape(
                type = type,
                x = parts[1].toFloatOrNull()?.coerceIn(0f, 1f) ?: return null,
                y = parts[2].toFloatOrNull()?.coerceIn(0f, 1f) ?: return null,
                size = parts[3].toFloatOrNull()?.coerceIn(0.05f, 0.5f) ?: return null,
                color = parts[4].toIntOrNull() ?: return null
            )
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
    val hourlyChime: Boolean = false,
    val autoThemeEnabled: Boolean = false,
    val dayTheme: ThemeStyle = ThemeStyle.AUTO,
    val nightTheme: ThemeStyle = ThemeStyle.CLASSIC_DARK,
    val dayStartHour: Int = 7,
    val nightStartHour: Int = 22,
    val widgetOpacity: Int = 100,
    val widgetShowDate: Boolean = true,
    val widgetBorderWidth: Int = 0,
    val widgetBorderColor: Int? = null,
    val widgetBackgroundColor: Int? = null,
    val iconBackgroundColor: Int? = null,
    val iconFaceColor: Int? = null,
    val iconHandColor: Int? = null,
    val iconAccentColor: Int? = null,
    val iconTemplate: IconTemplate = IconTemplate.CLOCK,
    val iconShapes: List<IconShape> = emptyList()
) {
    fun isNightAt(hour: Int): Boolean =
        if (nightStartHour > dayStartHour) hour >= nightStartHour || hour < dayStartHour
        else hour >= nightStartHour && hour < dayStartHour

    fun themeAt(hour: Int): ThemeStyle = when {
        !autoThemeEnabled -> themeStyle
        isNightAt(hour) -> nightTheme
        else -> dayTheme
    }

    companion object {
        val DEFAULT = AppSettings()
        fun clampSize(value: Float): Float =
            if (value.isNaN() || value.isInfinite()) 1.0f else value.coerceIn(0.8f, 1.5f)
    }
    fun normalized(): AppSettings = copy(sizeMultiplier = clampSize(sizeMultiplier))
}

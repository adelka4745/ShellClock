package com.sova.shellclock

import android.Manifest
import android.R
import android.app.AlarmManager
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sova.shellclock.ui.theme.ShellClockTheme
import com.sova.shellclock.ui.theme.schemeFor
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class Screen(val label: String, val icon: ImageVector) {
    Clock("Часы", Icons.Filled.Home),
    World("Мир", Icons.AutoMirrored.Filled.List),
    Alarm("Будильник", Icons.Filled.Alarm),
    Stopwatch("Секундомер", Icons.Filled.PlayArrow),
    Timer("Таймер", Icons.Filled.Build)
}

// Мастер показывается заново при обновлении до версии с этим номером (versionCode 16 = v10)
private const val FIRST_RUN_VERSION = 16

class MainActivity : ComponentActivity() {

    private val newYearDialogRequested = mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("open_new_year_dialog", false)) {
            newYearDialogRequested.value = true
            intent.removeExtra("open_new_year_dialog")
        }
    }

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("shellclock_prefs", MODE_PRIVATE)
        val locale = localeForLanguage(prefs.getString("app_language", "ru"))
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra("open_new_year_dialog", false) == true) {
            newYearDialogRequested.value = true
            intent.removeExtra("open_new_year_dialog")
        }
        AiLocalizedKeys.install(this)
        enableEdgeToEdge()
        val sharedPreferences = getSharedPreferences("shellclock_prefs", MODE_PRIVATE)

        setContent {
            var appSettings by remember { mutableStateOf(loadSettings(sharedPreferences)) }
            var currentScreen by remember {
                mutableStateOf(Screen.entries.getOrElse(sharedPreferences.getInt("current_screen", 0)) { Screen.Clock })
            }
            val context = LocalContext.current
            val alarmManager = context.getSystemService(ALARM_SERVICE) as AlarmManager
            var showFullScreenPrompt by remember { mutableStateOf(!AlarmService.canShowFullScreenAlarm(context)) }
            val vrHeadset = remember { isVrHeadset(context) }
            var forcePhoneUi by remember { mutableStateOf(sharedPreferences.getBoolean("vr_force_phone_ui", false)) }

            // Состояния навигации
            var showSettings by remember { mutableStateOf(false) }
            var showAiSettings by remember { mutableStateOf(false) }
            var showDescription by remember { mutableStateOf(false) }
            var showDeveloperMode by remember { mutableStateOf(false) }
            var showHelp by remember { mutableStateOf(false) }
            var showLicense by remember { mutableStateOf(false) }
            var showUtils by remember { mutableStateOf(false) }
            var showDeskClock by remember { mutableStateOf(false) }
            val firstInstallTime = remember {
                runCatching { context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime }.getOrDefault(0L)
            }
            var firstRunDone by remember {
                mutableStateOf(
                    sharedPreferences.getInt("first_run_version", 0) >= FIRST_RUN_VERSION &&
                        sharedPreferences.getLong("first_run_install_time", 0L) == firstInstallTime
                )
            }
            var showBrandIntro by remember { mutableStateOf(false) }

            fun updateSettings(newSettings: AppSettings) {
                val languageChanged = newSettings.appLanguage != appSettings.appLanguage
                appSettings = newSettings
                saveSettings(sharedPreferences, newSettings)
                ShellClockWidget.updateAll(this@MainActivity)
                if (languageChanged) recreate()
            }

            LaunchedEffect(appSettings.autoThemeEnabled, appSettings.dayStartHour, appSettings.nightStartHour, appSettings.dayTheme, appSettings.nightTheme, appSettings.themeStyle) {
                while (true) {
                    val target = appSettings.themeAt(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
                    if (target != appSettings.themeStyle) updateSettings(appSettings.copy(themeStyle = target))
                    delay(60000L)
                }
            }

            // Уведомления о батарее
            LaunchedEffect(Unit) {
                val batteryManager = context.getSystemService(BATTERY_SERVICE) as BatteryManager
                var lastNotifiedState = 0
                while (true) {
                    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                    val rawLevel = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                    val capacity = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    val level = when {
                        rawLevel >= 0 && scale > 0 -> rawLevel * 100 / scale
                        capacity in 0..100 -> capacity
                        else -> -1
                    }
                    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                    val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
                    val isCharging = plugged != 0 ||
                        status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL ||
                        batteryManager.isCharging
                    val state = when {
                        level in 0..15 && !isCharging -> 15
                        level >= 100 && isCharging -> 100
                        else -> 0
                    }
                    if (state != 0 && state != lastNotifiedState) {
                        val notificationManager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                        val channelId = "battery_channel"
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val channel =
                                NotificationChannel(channelId, "Battery", NotificationManager.IMPORTANCE_DEFAULT)
                            notificationManager.createNotificationChannel(channel)
                        }
                        val title = if (state == 100) "Battery Charged" else "Low Battery"
                        val text = if (state == 100) "Battery level reached 100%" else "Battery level dropped to 15% or less"
                        val notification = NotificationCompat.Builder(context, channelId)
                            .setContentTitle(title).setContentText(text)
                            .setSmallIcon(R.drawable.ic_dialog_info)
                            .setAutoCancel(true)
                            .setPriority(NotificationCompat.PRIORITY_DEFAULT).build()
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                            notificationManager.notify(1, notification)
                            lastNotifiedState = state
                        }
                    } else if (state == 0) {
                        lastNotifiedState = 0
                    }
                    delay(15000L)
                }
            }

            // Уведомление с Новым годом 31 декабря — 1 января
            val newYearTitle = tr("С Новым годом!")
            val newYearText = tr("ShellClock поздравляет вас с Новым годом!")
            LaunchedEffect(Unit) {
                while (true) {
                    val now = Calendar.getInstance()
                    val month = now.get(Calendar.MONTH)
                    val day = now.get(Calendar.DAY_OF_MONTH)
                    val isHoliday = (month == Calendar.DECEMBER && day == 31) ||
                        (month == Calendar.JANUARY && day == 1)
                    if (isHoliday) {
                        val holidayYear = if (month == Calendar.DECEMBER) now.get(Calendar.YEAR) + 1 else now.get(Calendar.YEAR)
                        if (sharedPreferences.getInt("new_year_notified_year", 0) != holidayYear) {
                            val notificationManager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                            val channelId = "holiday_channel"
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val channel = NotificationChannel(channelId, "Holidays", NotificationManager.IMPORTANCE_DEFAULT)
                                notificationManager.createNotificationChannel(channel)
                            }
                            val notification = NotificationCompat.Builder(context, channelId)
                                .setContentTitle(newYearTitle).setContentText(newYearText)
                                .setSmallIcon(R.drawable.ic_dialog_info)
                                .setContentIntent(
                                    PendingIntent.getActivity(
                                        context,
                                        2,
                                        Intent(context, MainActivity::class.java).apply {
                                            action = "com.sova.shellclock.action.NEW_YEAR"
                                            putExtra("open_new_year_dialog", true)
                                            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                        },
                                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                                    )
                                )
                                .setAutoCancel(true)
                                .setPriority(NotificationCompat.PRIORITY_DEFAULT).build()
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                                notificationManager.notify(2, notification)
                                sharedPreferences.edit().putInt("new_year_notified_year", holidayYear).apply()
                            }
                        }
                    }
                    delay(60000L)
                }
            }

            val customScheme = appSettings.customColor?.let { colorInt ->
                val c = Color(colorInt)
                val baseScheme = schemeFor(appSettings.themeStyle)
                baseScheme.copy(primary = c, secondary = c.copy(alpha = 0.7f), tertiary = c.copy(alpha = 0.5f))
            }

            ShellClockTheme(themeStyle = appSettings.themeStyle, customColorScheme = customScheme) {
                if (newYearDialogRequested.value) {
                    NewYearDialog(onDismiss = { newYearDialogRequested.value = false })
                }
                if (!firstRunDone) {
                    FirstRunScreen(
                        settings = appSettings,
                        onLanguageSelected = { code -> updateSettings(appSettings.copy(appLanguage = code)) },
                        onCountrySelected = { country ->
                            updateSettings(appSettings.copy(timeZoneId = country.zone, mainCityName = country.capital))
                        },
                        onCitySelected = { city ->
                            updateSettings(appSettings.copy(timeZoneId = city.timezone, mainCityName = city.name))
                        },
                        onThemeSelected = { style ->
                            updateSettings(appSettings.copy(themeStyle = style, dayTheme = style, autoThemeEnabled = false))
                        },
                        onFinish = {
                            sharedPreferences.edit()
                                .putInt("first_run_version", FIRST_RUN_VERSION)
                                .putLong("first_run_install_time", firstInstallTime)
                                .apply()
                            firstRunDone = true
                            showBrandIntro = true
                        }
                    )
                    return@ShellClockTheme
                }
                if (showBrandIntro) {
                    AiBrandIntroScreen(onDone = { showBrandIntro = false })
                    return@ShellClockTheme
                }
                val currentOverlay = when {
                    showDeskClock -> "desk"
                    showDeveloperMode -> "dev"
                    showLicense -> "license"
                    showSettings -> "settings"
                    showAiSettings -> "ai_settings"
                    showDescription -> "description"
                    showHelp -> "help"
                    showUtils -> "utils"
                    else -> null
                }

                AnimatedContent(targetState = currentOverlay, transitionSpec = {
                    (fadeIn(tween(300)) + slideInHorizontally(initialOffsetX = { it / 4 })).togetherWith(fadeOut(tween(300)) + slideOutHorizontally(targetOffsetX = { -it / 4 }))
                }, label = "Menu") { overlay ->
                    when (overlay) {
                        "desk" -> DeskClockScreen(onBack = { showDeskClock = false })
                        "dev" -> DeveloperModeScreen(settings = appSettings, onSettingsChange = ::updateSettings, onBack = { showDeveloperMode = false }, onExit = { showDeveloperMode = false; showSettings = false }, onShowNewYear = { newYearDialogRequested.value = true })
                        "settings" -> SettingsScreen(settings = appSettings, onSettingsChange = ::updateSettings, onBack = { showSettings = false }, onOpenDeveloperMode = { showDeveloperMode = true }, onOpenLicense = { showLicense = true })
                        "ai_settings" -> AiSettingsScreen(onBack = { showAiSettings = false })
                        "description" -> DescriptionScreen(sizeMultiplier = appSettings.sizeMultiplier, onBack = { showDescription = false })
                        "help" -> HelpScreen(onBack = { showHelp = false })
                        "license" -> LicenseScreen(sizeMultiplier = appSettings.sizeMultiplier, onBack = { showLicense = false })
                        "utils" -> UtilsScreen(
                            scaleMultiplier = appSettings.sizeMultiplier,
                            onBack = { showUtils = false },
                            onOpenAi = {},
                            onOpenScreen = { screen ->
                                currentScreen = screen
                                sharedPreferences.edit().putInt("current_screen", screen.ordinal).apply()
                                showUtils = false
                            },
                            onOpenSettings = {
                                showAiSettings = true
                                showUtils = false
                            },
                            timeZone = appSettings.timeZoneId?.let { TimeZone.getTimeZone(it) } ?: TimeZone.getDefault(),
                            timeZoneLabel = (appSettings.timeZoneId ?: TimeZone.getDefault().id).substringAfterLast('/').replace('_', ' ')
                        )

                        else -> {
                            val activity = context as Activity
                            LaunchedEffect(Unit) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                    activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
                                }
                            }
                            if (showFullScreenPrompt) {
                                AlertDialog(
                                    onDismissRequest = { showFullScreenPrompt = false },
                                    text = { Text(tr("Для полноэкранного будильника разрешите полноэкранные уведомления")) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            showFullScreenPrompt = false
                                            context.startActivity(AlarmService.fullScreenSettingsIntent(context))
                                        }) { Text(tr("Открыть настройки")) }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { showFullScreenPrompt = false }) { Text(tr("Позже")) }
                                    }
                                )
                            }
                            if (vrHeadset && !forcePhoneUi) {
                                VrInterface(
                                    settings = appSettings,
                                    onSettingsChange = ::updateSettings,
                                    onOpenSettings = { showSettings = true },
                                    onOpenUtils = { showUtils = true },
                                    onOpenHelp = { showHelp = true },
                                    onOpenDeskClock = { showDeskClock = true },
                                    onSwitchToNormal = {
                                        sharedPreferences.edit().putBoolean("vr_force_phone_ui", true).apply()
                                        forcePhoneUi = true
                                    }
                                )
                            } else {
                            Scaffold(
                                modifier = Modifier.fillMaxSize(),
                                containerColor = MaterialTheme.colorScheme.background,
                                bottomBar = {
                                    Surface(
                                        tonalElevation = 6.dp,
                                        shadowElevation = 8.dp,
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        NavigationBar(
                                            modifier = Modifier.height(84.dp),
                                            containerColor = Color.Transparent,
                                            tonalElevation = 0.dp
                                        ) {
                                            Screen.entries.forEach { screen ->
                                                val isSelected = currentScreen == screen
                                                NavigationBarItem(
                                                    icon = {
                                                        Icon(
                                                            imageVector = screen.icon,
                                                            contentDescription = screen.label,
                                                            modifier = Modifier.size((26 * appSettings.sizeMultiplier).dp)
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = tr(screen.label),
                                                            fontSize = (12 * appSettings.sizeMultiplier).sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    selected = isSelected,
                                                    alwaysShowLabel = true,
                                                    onClick = {
                                                        currentScreen = screen
                                                        sharedPreferences.edit().putInt("current_screen", screen.ordinal).apply()
                                                    },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                Surface(modifier = Modifier.padding(innerPadding), color = MaterialTheme.colorScheme.background) {
                                    AnimatedContent(targetState = currentScreen, transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) }, label = "Screen") { targetScreen ->
                                        when (targetScreen) {
                                            Screen.Clock -> ClockScreen(
                                                settings = appSettings,
                                                onOpenSettings = { showSettings = true },
                                                onOpenDescription = { showDescription = true },
                                                onOpenHelp = { showHelp = true },
                                                onOpenUtils = { showUtils = true },
                                                onOpenDeskClock = { showDeskClock = true },
                                                onOpenGitHub = {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/adelka4745/ShellClock"))
                                                    context.startActivity(intent)
                                                }
                                            )
                                            Screen.World -> WorldClockScreen(
                                                showSeconds = appSettings.showSeconds,
                                                use24HourFormat = appSettings.timeFormat == 24,
                                                sortType = appSettings.sortType.ordinal,
                                                hideEmptyRegions = appSettings.hideEmptyRegions,
                                                showTimezoneName = appSettings.showTimezoneName,
                                                mainCityName = appSettings.mainCityName,
                                                timeZoneId = appSettings.timeZoneId,
                                                onMainCityChange = { cityName ->
                                                    val zone = citiesList.firstOrNull { it.name == cityName }?.timezone
                                                    updateSettings(appSettings.copy(mainCityName = cityName, timeZoneId = zone))
                                                }
                                            )
                                            Screen.Alarm -> AlarmScreen(scaleMultiplier = appSettings.sizeMultiplier)
                                            Screen.Stopwatch -> StopwatchScreen()
                                            Screen.Timer -> TimerScreen()
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun loadSettings(prefs: SharedPreferences): AppSettings {
        return AppSettings(
            themeStyle = ThemeStyle.entries.getOrElse(prefs.getInt("theme_style", 0)) { ThemeStyle.AUTO },
            dayTheme = ThemeStyle.entries.getOrElse(prefs.getInt("day_theme", prefs.getInt("theme_style", 0))) { ThemeStyle.AUTO },
            sortType = SortType.entries.getOrElse(prefs.getInt("sort_type", 0)) { SortType.BY_NAME },
            sizeMultiplier = prefs.getFloat("size_scale", 1.0f), showSeconds = prefs.getBoolean("show_seconds", true),
            timeFormat = prefs.getInt("time_format", 24), showDateUnderClock = prefs.getBoolean("show_date", false),
            hideEmptyRegions = prefs.getBoolean("hide_empty", true), showTimezoneName = prefs.getBoolean("show_tz_name", false),
            isDeveloperMode = prefs.getBoolean("dev_mode", false),
            customColor = if (prefs.contains("custom_color")) prefs.getInt("custom_color", -1) else null,
            mainCityName = prefs.getString("main_city", null),
            appLanguage = prefs.getString("app_language", "ru") ?: "ru",
            timeZoneId = prefs.getString("time_zone", null),
            hourlyChime = prefs.getBoolean("hourly_chime", false),
            autoThemeEnabled = prefs.getBoolean("auto_theme", false),
            nightTheme = ThemeStyle.entries.getOrElse(prefs.getInt("night_theme", AppSettings.DEFAULT.nightTheme.ordinal)) { AppSettings.DEFAULT.nightTheme },
            dayStartHour = prefs.getInt("day_start_hour", AppSettings.DEFAULT.dayStartHour),
            nightStartHour = prefs.getInt("night_start_hour", AppSettings.DEFAULT.nightStartHour),
            widgetOpacity = prefs.getInt("widget_opacity", AppSettings.DEFAULT.widgetOpacity).coerceIn(20, 100),
            widgetShowDate = prefs.getBoolean("widget_show_date", AppSettings.DEFAULT.widgetShowDate),
            widgetBorderWidth = prefs.getInt("widget_border_width", AppSettings.DEFAULT.widgetBorderWidth).coerceIn(0, 8),
            widgetBorderColor = if (prefs.contains("widget_border_color")) prefs.getInt("widget_border_color", -1) else null,
            widgetBackgroundColor = if (prefs.contains("widget_background_color")) prefs.getInt("widget_background_color", -1) else null,
            iconTemplate = IconTemplate.entries.getOrElse(prefs.getInt("icon_template", IconTemplate.CLOCK.ordinal)) { IconTemplate.CLOCK },
            iconBackgroundColor = if (prefs.contains("icon_background_color")) prefs.getInt("icon_background_color", -1) else null,
            iconFaceColor = if (prefs.contains("icon_face_color")) prefs.getInt("icon_face_color", -1) else null,
            iconHandColor = if (prefs.contains("icon_hand_color")) prefs.getInt("icon_hand_color", -1) else null,
            iconAccentColor = if (prefs.contains("icon_accent_color")) prefs.getInt("icon_accent_color", -1) else null,
            iconShapes = prefs.getString("icon_shapes", null)?.split(';')?.mapNotNull { IconShape.decode(it) } ?: emptyList()
        ).let { it.copy(themeStyle = it.themeAt(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))) }
    }

    private fun saveSettings(prefs: SharedPreferences, settings: AppSettings) {
        prefs.edit().apply {
            putInt("theme_style", settings.themeStyle.ordinal); putInt("day_theme", settings.dayTheme.ordinal); putInt("sort_type", settings.sortType.ordinal)
            putBoolean("auto_theme", settings.autoThemeEnabled); putInt("night_theme", settings.nightTheme.ordinal)
            putInt("day_start_hour", settings.dayStartHour); putInt("night_start_hour", settings.nightStartHour)
            putInt("widget_opacity", settings.widgetOpacity)
            putBoolean("widget_show_date", settings.widgetShowDate)
            putInt("widget_border_width", settings.widgetBorderWidth)
            settings.widgetBorderColor?.let { putInt("widget_border_color", it) } ?: remove("widget_border_color")
            settings.widgetBackgroundColor?.let { putInt("widget_background_color", it) } ?: remove("widget_background_color")
            putInt("icon_template", settings.iconTemplate.ordinal)
            settings.iconBackgroundColor?.let { putInt("icon_background_color", it) } ?: remove("icon_background_color")
            settings.iconFaceColor?.let { putInt("icon_face_color", it) } ?: remove("icon_face_color")
            settings.iconHandColor?.let { putInt("icon_hand_color", it) } ?: remove("icon_hand_color")
            settings.iconAccentColor?.let { putInt("icon_accent_color", it) } ?: remove("icon_accent_color")
            putString("icon_shapes", settings.iconShapes.joinToString(";") { it.encode() })
            putFloat("size_scale", settings.sizeMultiplier); putBoolean("show_seconds", settings.showSeconds)
            putInt("time_format", settings.timeFormat); putBoolean("show_date", settings.showDateUnderClock)
            putBoolean("hide_empty", settings.hideEmptyRegions); putBoolean("show_tz_name", settings.showTimezoneName)
            putBoolean("dev_mode", settings.isDeveloperMode)
            putBoolean("hourly_chime", settings.hourlyChime)
            settings.customColor?.let { putInt("custom_color", it) } ?: remove("custom_color")
            settings.mainCityName?.let { putString("main_city", it) } ?: remove("main_city")
            putString("app_language", settings.appLanguage)
            settings.timeZoneId?.let { putString("time_zone", it) } ?: remove("time_zone")
            apply()
        }
    }
}

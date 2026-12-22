package com.sova.shellclock

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.sova.shellclock.ui.theme.ShellClockTheme
import com.sova.shellclock.ui.theme.schemeFor
import java.util.Locale
import java.util.TimeZone

class AiActivity : ComponentActivity() {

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
        AiLocalizedKeys.install(this)
        enableEdgeToEdge()
        val sharedPreferences = getSharedPreferences("shellclock_prefs", MODE_PRIVATE)

        setContent {
            val appSettings by remember {
                mutableStateOf(
                    AppSettings(
                        themeStyle = ThemeStyle.entries.getOrElse(sharedPreferences.getInt("theme_style", AppSettings.DEFAULT.themeStyle.ordinal)) { AppSettings.DEFAULT.themeStyle },
                        sizeMultiplier = sharedPreferences.getFloat("size_scale", 1.0f),
                        customColor = if (sharedPreferences.contains("custom_color")) sharedPreferences.getInt("custom_color", -1) else null,
                        appLanguage = sharedPreferences.getString("app_language", "ru") ?: "ru",
                        timeZoneId = sharedPreferences.getString("time_zone", null)
                    )
                )
            }

            val customScheme = appSettings.customColor?.let { colorInt ->
                val c = Color(colorInt)
                val baseScheme = schemeFor(appSettings.themeStyle)
                baseScheme.copy(primary = c, secondary = c.copy(alpha = 0.7f), tertiary = c.copy(alpha = 0.5f))
            }

            ShellClockTheme(themeStyle = appSettings.themeStyle, customColorScheme = customScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                        var showAiSettings by remember { mutableStateOf(false) }
                        if (showAiSettings) {
                            AiSettingsScreen(onBack = { showAiSettings = false })
                            return@Surface
                        }
                        AiScreenInternal(
                            onBack = { finish() },
                            // Экраны приложения живут в MainActivity: чат-лаунчер передаёт ей эстанту навигации.
                            onOpenScreen = { screen ->
                                sharedPreferences.edit().putInt("current_screen", screen.ordinal).apply()
                                startActivity(Intent(this@AiActivity, MainActivity::class.java))
                                finish()
                            },
                            onOpenUtility = { },
                            onOpenSettings = { showAiSettings = true },
                            timeZone = appSettings.timeZoneId?.let { TimeZone.getTimeZone(it) } ?: TimeZone.getDefault(),
                            timeZoneLabel = (appSettings.timeZoneId ?: TimeZone.getDefault().id).substringAfterLast('/').replace('_', ' ')
                        )
                }
            }
        }
    }
}

package com.sova.shellclock

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import kotlin.math.roundToInt
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sova.shellclock.ui.theme.schemeFor
import androidx.compose.ui.graphics.luminance
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    onOpenDeveloperMode: () -> Unit,
    onOpenLicense: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safe = remember(settings) { settings.normalized() }
    val scale = safe.sizeMultiplier
    val context = LocalContext.current

    var tabIndex by rememberSaveable { mutableIntStateOf(if (isVrHeadset(context)) 3 else 0) }
    var aboutScrollPending by rememberSaveable { mutableStateOf(isVrHeadset(context)) }
    var showResetAllDialog by remember { mutableStateOf(false) }
    var showImportError by remember { mutableStateOf(false) }

    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val devActivatedMessage = tr("Вы стали разработчиком!")
    val remainingPrefix = tr("Осталось")
    val remainingSuffix = tr("кликов до режима разработчика")

    fun update(transform: (AppSettings) -> AppSettings) {
        onSettingsChange(transform(safe).normalized())
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            snackbarMessage = null
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let {
            try {
                val settingsText = SettingsSerializer.serialize(safe)
                context.contentResolver.openOutputStream(it)?.use { stream ->
                    stream.write(settingsText.toByteArray())
                }
            } catch (_: Exception) { }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            try {
                val fullData = context.contentResolver.openInputStream(it)?.bufferedReader()?.use { reader ->
                    reader.readText()
                } ?: ""
                SettingsSerializer.deserialize(fullData)?.let { importedSettings ->
                    onSettingsChange(importedSettings)
                }
            } catch (_: Exception) {
                showImportError = true
            }
        }
    }

    val tabs = listOf(
        SettingsTab(tr("Вид"), Icons.Default.Palette),
        SettingsTab(tr("Время"), Icons.Default.Schedule),
        SettingsTab(tr("Города"), Icons.Default.Public),
        SettingsTab(tr("Данные"), Icons.Default.Storage)
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 40.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Назад"))
                }
                Text(text = tr("Настройки"), fontSize = (28 * scale).sp, fontWeight = FontWeight.Bold)
            }

            ScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { i, tab ->
                    Tab(
                        selected = tabIndex == i,
                        onClick = { tabIndex = i },
                        text = { Text(text = tab.title, fontSize = (13 * scale).sp) },
                        icon = { Icon(tab.icon, contentDescription = tab.title) }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (tabIndex) {
                    0 -> AppearanceTab(safe, scale, ::update)
                    1 -> TimeTab(safe, scale, ::update)
                    2 -> CitiesTab(safe, scale, ::update)
                    3 -> DataTab(
                        settings = safe,
                        scale = scale,
                        onUpdate = ::update,
                        appVersion = BuildConfig.VERSION_NAME,
                        onExport = { exportLauncher.launch("my_backup.scs") },
                        onImport = { importLauncher.launch(arrayOf("text/plain", "*/*")) },
                        onOpenLicense = onOpenLicense,
                        onOpenDeveloperMode = onOpenDeveloperMode,
                        onDeveloperActivated = { snackbarMessage = devActivatedMessage },
                        onCountUpdate = { remaining -> snackbarMessage = "$remainingPrefix $remaining $remainingSuffix" },
                        scrollToAbout = aboutScrollPending,
                        onAboutScrolled = { aboutScrollPending = false },
                        onResetAll = { showResetAllDialog = true }
                    )
                }
            }
        }
    }

    if (showResetAllDialog) {
        AlertDialog(
            onDismissRequest = { showResetAllDialog = false },
            title = { Text(text = tr("Сброс настроек"), fontSize = (20 * scale).sp) },
            text = { Text(text = tr("Сбросить всё к заводским настройкам?"), fontSize = (15 * scale).sp) },
            confirmButton = {
                TextButton(onClick = { onSettingsChange(AppSettings.DEFAULT); showResetAllDialog = false }) {
                    Text(text = tr("Сбросить"), color = MaterialTheme.colorScheme.error, fontSize = (15 * scale).sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAllDialog = false }) {
                    Text(text = tr("Отмена"), fontSize = (15 * scale).sp)
                }
            }
        )
    }

    if (showImportError) {
        AlertDialog(
            onDismissRequest = { showImportError = false },
            title = { Text(text = tr("Ошибка"), fontSize = (20 * scale).sp) },
            text = { Text(text = tr("Не удалось прочитать файл. Возможно, он поврежден."), fontSize = (15 * scale).sp) },
            confirmButton = { TextButton(onClick = { showImportError = false }) { Text(text = tr("ОК"), fontSize = (15 * scale).sp) } }
        )
    }
}

@Composable
private fun AppearanceTab(settings: AppSettings, scale: Float, update: ((AppSettings) -> AppSettings) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("shellclock_prefs", android.content.Context.MODE_PRIVATE) }
    var iconStyle by remember { mutableStateOf(AppIconStyle.fromOrdinal(prefs.getInt("app_icon", 0))) }
    var showColorPicker by remember { mutableStateOf(false) }
    var red by remember { mutableFloatStateOf(1f) }
    var green by remember { mutableFloatStateOf(0.5f) }
    var blue by remember { mutableFloatStateOf(0.5f) }
    var vrInterface by remember { mutableStateOf(!prefs.getBoolean("vr_force_phone_ui", false)) }

    SettingsLazyList(scale) {
        if (isVrHeadset(context)) {
            item { SectionHeader(tr("VR-режим"), scale) }
            item {
                SwitchRow(
                    title = tr("VR-режим"),
                    subtitle = tr("Интерфейс адаптирован для VR-шлема"),
                    checked = vrInterface,
                    scale = scale,
                    onCheckedChange = { checked ->
                        vrInterface = checked
                        prefs.edit().putBoolean("vr_force_phone_ui", !checked).apply()
                        (context as? android.app.Activity)?.recreate()
                    }
                )
            }
        }
        item { SectionHeader(tr("Язык интерфейса"), scale) }
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth().clickable { update { it.copy(appLanguage = "auto") } }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = settings.appLanguage == "auto",
                        onClick = { update { it.copy(appLanguage = "auto") } }
                    )
                    Text(text = tr("Авто (по языку системы)"), fontSize = (15 * scale).sp)
                }
                APP_LANGUAGES.forEach { language ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { update { it.copy(appLanguage = language.code) } },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.appLanguage == language.code,
                            onClick = { update { it.copy(appLanguage = language.code) } }
                        )
                        Text(text = language.nativeName, fontSize = (15 * scale).sp, modifier = Modifier.weight(1f))
                        Text(text = language.flag, fontSize = 22.sp)
                    }
                }
            }
        }

        item { SectionHeader(tr("Иконка приложения"), scale) }
        items(AppIconStyle.entries.toList()) { style ->
            RadioRow(iconStyle == style, tr(style.label), scale, preview = { AppIconPreview(style) }) {
                iconStyle = style
                prefs.edit().putInt("app_icon", style.ordinal).apply()
                AppIconStyle.apply(context, style)
            }
        }

        item { SectionHeader(tr("Тема оформления"), scale) }
        items(sortedThemeStyles) { style ->
            RadioRow(settings.dayTheme == style, tr(style.label), scale, leading = { ThemePreview(style) }) { update { it.copy(themeStyle = style, dayTheme = style, autoThemeEnabled = false) } }
        }

        item { SwitchRow(tr("Автосмена темы по времени"), tr("Тема меняется по времени суток"), settings.autoThemeEnabled, scale) { v -> update { it.copy(autoThemeEnabled = v, themeStyle = it.dayTheme) } } }
        if (settings.autoThemeEnabled) {
            item { HourRow(tr("День начинается в"), settings.dayStartHour, scale) { h -> update { it.copy(dayStartHour = h) } } }
            item { HourRow(tr("Ночь начинается в"), settings.nightStartHour, scale) { h -> update { it.copy(nightStartHour = h) } } }
            item { SectionHeader(tr("Ночная тема"), scale) }
            items(sortedThemeStyles) { style ->
                RadioRow(settings.nightTheme == style, tr(style.label), scale, leading = { ThemePreview(style) }) { update { it.copy(nightTheme = style) } }
            }
        }

        item { SectionHeader(tr("Свой цвет акцента (RGB)"), scale) }
        item {
            Button(onClick = { showColorPicker = true }, modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.size(24.dp).background(Color(red, green, blue)))
                Spacer(Modifier.width(8.dp))
                Text(text = tr("Выбрать цвет"))
            }
            if (showColorPicker) {
                AlertDialog(
                    onDismissRequest = { showColorPicker = false },
                    title = { Text(text = tr("Выбор цвета")) },
                    text = {
                        Column {
                            Text(text = tr("Красный") + ": ${(red * 255).toInt()}")
                            Slider(value = red, onValueChange = { red = it })
                            Text(text = tr("Зеленый") + ": ${(green * 255).toInt()}")
                            Slider(value = green, onValueChange = { green = it })
                            Text(text = tr("Синий") + ": ${(blue * 255).toInt()}")
                            Slider(value = blue, onValueChange = { blue = it })
                            Box(modifier = Modifier.fillMaxWidth().height(50.dp).background(Color(red, green, blue)))
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            update { it.copy(customColor = Color(red, green, blue).toArgb()) }
                            showColorPicker = false
                        }) { Text(text = tr("Применить")) }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            update { it.copy(customColor = null) }
                            showColorPicker = false
                        }) { Text(text = tr("Сбросить")) }
                    }
                )
            }
        }

        item { SectionHeader(tr("Масштаб интерфейса"), scale) }
        item {
            Text(text = tr("Масштаб") + ": ${(settings.sizeMultiplier * 100).toInt()}%", fontSize = (14 * scale).sp)
            Slider(
                value = settings.sizeMultiplier,
                onValueChange = { newSize -> update { it.copy(sizeMultiplier = AppSettings.clampSize(newSize)) } },
                valueRange = 0.8f..1.5f, steps = 6,
                modifier = Modifier.fillMaxWidth()
            )
        }

    }
}

@Composable
private fun TimeTab(settings: AppSettings, scale: Float, update: ((AppSettings) -> AppSettings) -> Unit) {
    SettingsLazyList(scale) {
        item { SectionHeader(tr("Предпросмотр"), scale) }
        item { TimePreviewCard(settings = settings, scale = scale) }

        item { SectionHeader(tr("Формат времени"), scale) }
        item {
            Row(modifier = Modifier.fillMaxWidth().clickable { update { it.copy(timeFormat = 24) } }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = settings.timeFormat == 24, onClick = { update { it.copy(timeFormat = 24) } })
                Text(text = tr("24-часовой"), fontSize = (15 * scale).sp)
            }
            Row(modifier = Modifier.fillMaxWidth().clickable { update { it.copy(timeFormat = 12) } }, verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = settings.timeFormat == 12, onClick = { update { it.copy(timeFormat = 12) } })
                Text(text = tr("12-часовой"), fontSize = (15 * scale).sp)
            }
        }

        item { SectionHeader(tr("Элементы"), scale) }
        item { SwitchRow(tr("Показывать секунды"), "", settings.showSeconds, scale) { v -> update { it.copy(showSeconds = v) } } }
        item { SwitchRow(tr("Дата под часами"), "", settings.showDateUnderClock, scale) { v -> update { it.copy(showDateUnderClock = v) } } }
        item { SwitchRow(tr("Часовой пояс"), tr("Показывать название"), settings.showTimezoneName, scale) { v -> update { it.copy(showTimezoneName = v) } } }
    }
}

@Composable
private fun CitiesTab(settings: AppSettings, scale: Float, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    var showCityPicker by remember { mutableStateOf(false) }
    SettingsLazyList(scale) {
        item { SectionHeader(tr("Главный город"), scale) }
        item {
            OutlinedButton(onClick = { showCityPicker = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Public, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                val cityLabel = settings.mainCityName?.let { tr("Выбрать город") + ": " + tr(it) } ?: tr("Выбрать город")
                Text(text = cityLabel, fontSize = (15 * scale).sp)
            }
        }
        item { SectionHeader(tr("Сортировка"), scale) }
        items(SortType.entries.toList()) { s ->
            RadioRow(settings.sortType == s, tr(s.label), scale) { onUpdate { it.copy(sortType = s) } }
        }

        item { SectionHeader(tr("Отображение"), scale) }
        item { SwitchRow(tr("Скрывать пустые регионы"), "", settings.hideEmptyRegions, scale) { v -> onUpdate { it.copy(hideEmptyRegions = v) } } }

    }

    if (showCityPicker) {
        CityPickerDialog(
            selectedName = settings.mainCityName,
            onDismiss = { showCityPicker = false },
            onPick = { city ->
                onUpdate { it.copy(mainCityName = city.name, timeZoneId = city.timezone) }
                showCityPicker = false
            }
        )
    }
}

// Выбор главного города: все города мира с поиском по городу, стране и региону
@Composable
internal fun CityPickerDialog(selectedName: String?, onDismiss: () -> Unit, onPick: (CityTime) -> Unit) {
    var query by remember { mutableStateOf("") }
    val cities = remember(query, selectedName) {
        val q = query.trim()
        citiesList
            .filter { q.isBlank() || it.name.contains(q, true) || it.country.contains(q, true) || it.area.contains(q, true) }
            .sortedWith(compareBy<CityTime>({ it.name != selectedName }, { it.name }))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Выберите город")) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(tr("Поиск города...")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    items(cities, key = { it.name }) { city ->
                        val offset = java.util.TimeZone.getTimeZone(city.timezone).getOffset(System.currentTimeMillis()) / 60000
                        val offsetText = "UTC%s%02d:%02d".format(if (offset >= 0) "+" else "-", Math.abs(offset) / 60, Math.abs(offset) % 60)
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onPick(city) }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(city.name) + if (city.name == selectedName) " ✓" else "",
                                    fontSize = 15.sp,
                                    fontWeight = if (city.name == selectedName) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = "${tr(city.country)} · ${tr(city.area)}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(text = offsetText, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Закрыть")) } }
    )
}

@Composable
private fun DataTab(
    settings: AppSettings, scale: Float, onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    appVersion: String,
    onExport: () -> Unit, onImport: () -> Unit,
    onOpenLicense: () -> Unit, onOpenDeveloperMode: () -> Unit,
    onDeveloperActivated: () -> Unit, onCountUpdate: (Int) -> Unit,
    scrollToAbout: Boolean, onAboutScrolled: () -> Unit,
    onResetAll: () -> Unit
) {
    var clickCount by remember { mutableIntStateOf(0) }
    var lastClickTime by remember { mutableLongStateOf(0L) }

    fun handleVersionClick() {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastClickTime > 1500) clickCount = 0
        clickCount++
        lastClickTime = currentTime

        if (clickCount == 7) {
            clickCount = 0
            if (!settings.isDeveloperMode) {
                onUpdate { it.copy(isDeveloperMode = true) }
                onDeveloperActivated()
            }
        } else {
            onCountUpdate(7 - clickCount)
        }
    }

    val aboutListState = rememberLazyListState()
    LaunchedEffect(scrollToAbout) {
        if (scrollToAbout) {
            aboutListState.scrollToItem(ABOUT_ITEM_INDEX)
            onAboutScrolled()
        }
    }

    SettingsLazyList(scale, aboutListState) {
        item { SectionHeader(tr("Сброс настроек"), scale) }
        item {
            Button(
                onClick = onResetAll,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            ) {
                Text(text = tr("Сбросить все настройки"), fontSize = (16 * scale).sp, color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }

        item { SectionHeader(tr("Резервная копия"), scale) }
        item {
            Text(text = tr("Сохраните настройки в один файл."), fontSize = (12 * scale).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onExport, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text = tr("Экспорт"), fontSize = (14 * scale).sp)
                }
                Button(onClick = onImport, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text = tr("Импорт"), fontSize = (14 * scale).sp)
                }
            }
        }

        item { SectionHeader(tr("О приложении"), scale) }
        item {
            Column(modifier = Modifier.fillMaxWidth().clickable { handleVersionClick() }.padding(vertical = 8.dp)) {
                Text(text = tr("Версия:") + " $appVersion", fontSize = (14 * scale).sp)
            }
        }
        item {
            TextButton(onClick = onOpenLicense, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Info, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = tr("Лицензия GPLv3 (неофициальный перевод)"), fontSize = (15 * scale).sp)
            }
        }

        if (settings.isDeveloperMode) {
            item {
                Button(
                    onClick = onOpenDeveloperMode,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                ) {
                    Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = tr("Настройки разработчика"), fontSize = (15 * scale).sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }
        }
    }
}

private data class SettingsTab(val title: String, val icon: ImageVector)

private const val ABOUT_ITEM_INDEX = 4

@Composable
private fun SettingsLazyList(scale: Float, listState: LazyListState = rememberLazyListState(), content: LazyListScope.() -> Unit) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

@Composable
private fun SectionHeader(title: String, scale: Float) {
    Text(text = title, fontSize = (16 * scale).sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
}

@Composable
private fun RadioRow(selected: Boolean, label: String, scale: Float, leading: (@Composable () -> Unit)? = null, preview: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        leading?.invoke()
        Text(text = label, fontSize = (15 * scale).sp, modifier = Modifier.weight(1f).padding(start = if (leading != null) 8.dp else 0.dp))
        preview?.invoke()
    }
}

private val sortedThemeStyles = ThemeStyle.entries
    .filter { it != ThemeStyle.MATERIAL_LIGHT }
    .sortedWith(compareBy<ThemeStyle>({ it.hue }, { -schemeFor(it).primary.luminance() }))

@Composable
private fun HourRow(title: String, hour: Int, scale: Float, onHourChange: (Int) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text = title, fontSize = (15 * scale).sp, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = { onHourChange((hour + 23) % 24) }) { Text("−") }
        Text(text = String.format("%02d:00", hour), fontSize = (15 * scale).sp, modifier = Modifier.padding(horizontal = 8.dp))
        OutlinedButton(onClick = { onHourChange((hour + 1) % 24) }) { Text("+") }
    }
}

@Composable
internal fun ThemePreview(style: ThemeStyle) {
    val scheme = remember(style) { schemeFor(style) }
    Box(
        modifier = Modifier.size(22.dp).background(scheme.primary, CircleShape).border(1.dp, scheme.onBackground.copy(alpha = 0.4f), CircleShape)
    )
}

@Composable
private fun AppIconPreview(style: AppIconStyle) {
    Image(
        painter = painterResource(style.drawableRes),
        contentDescription = null,
        modifier = Modifier.padding(start = 8.dp).size(36.dp).clip(CircleShape)
    )
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, scale: Float, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = (15 * scale).sp)
            if (subtitle.isNotBlank()) {
                Text(text = subtitle, fontSize = (12 * scale).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TimePreviewCard(settings: AppSettings, scale: Float) {
    val now = remember { Date() }
    val timePattern = if (settings.timeFormat == 24) {
        if (settings.showSeconds) "HH:mm:ss" else "HH:mm"
    } else {
        if (settings.showSeconds) "hh:mm:ss a" else "hh:mm a"
    }
    val locale = if (settings.timeFormat == 12) Locale.US else Locale.getDefault()
    val timeText = remember(timePattern, locale) { SimpleDateFormat(timePattern, locale).format(now) }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = timeText, fontSize = (28 * scale).sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            if (settings.showDateUnderClock) {
                Text(text = "21 окт 2026", fontSize = (14 * scale).sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

object SettingsSerializer {
    fun serialize(s: AppSettings): String = buildString {
        append("theme=${s.themeStyle.name};")
        append("size=${s.sizeMultiplier};")
        append("timeFmt=${s.timeFormat};")
        append("seconds=${s.showSeconds};")
        append("sort=${s.sortType.name};")
        append("date=${s.showDateUnderClock};")
        append("hideEmpty=${s.hideEmptyRegions};")
        append("tzName=${s.showTimezoneName};")
        append("devMode=${s.isDeveloperMode};")
        append("customColor=${s.customColor ?: -1};")
        append("mainCity=${s.mainCityName ?: ""};")
        append("widgetDate=${s.widgetShowDate};")
        append("widgetBorder=${s.widgetBorderWidth};")
        append("widgetBorderColor=${s.widgetBorderColor ?: -1};")
        append("widgetBgColor=${s.widgetBackgroundColor ?: -1};")
        append("iconBgColor=${s.iconBackgroundColor ?: -1};")
        append("iconFaceColor=${s.iconFaceColor ?: -1};")
        append("iconHandColor=${s.iconHandColor ?: -1};")
        append("iconAccentColor=${s.iconAccentColor ?: -1};")
        append("iconShapes=${s.iconShapes.joinToString("|") { it.encode() }};")
        append("lang=${s.appLanguage}")
    }

    fun deserialize(text: String): AppSettings? {
        if (!text.contains('=')) return null
        val map = text.split(';').mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx <= 0) null else part.substring(0, idx) to part.substring(idx + 1)
        }.toMap()

        fun <T : Enum<T>> enumOr(key: String, values: Array<T>, default: T): T = map[key]?.let { name -> values.firstOrNull { it.name == name } } ?: default
        fun colorOf(key: String): Int? = map[key]?.toIntOrNull()?.takeIf { it != -1 }

        return try {
            AppSettings(
                themeStyle = enumOr("theme", ThemeStyle.entries.toTypedArray(), AppSettings.DEFAULT.themeStyle),
                sizeMultiplier = AppSettings.clampSize(map["size"]?.toFloatOrNull() ?: 1f),
                timeFormat = map["timeFmt"]?.toIntOrNull() ?: 24,
                showSeconds = map["seconds"]?.toBooleanStrictOrNull() ?: true,
                sortType = enumOr("sort", SortType.entries.toTypedArray(), AppSettings.DEFAULT.sortType),
                showDateUnderClock = map["date"]?.toBooleanStrictOrNull() ?: false,
                hideEmptyRegions = map["hideEmpty"]?.toBooleanStrictOrNull() ?: true,
                showTimezoneName = map["tzName"]?.toBooleanStrictOrNull() ?: false,
                isDeveloperMode = map["devMode"]?.toBooleanStrictOrNull() ?: false,
                customColor = map["customColor"]?.toIntOrNull()?.takeIf { it != -1 },
                mainCityName = map["mainCity"]?.takeIf { it.isNotBlank() },
                widgetShowDate = map["widgetDate"]?.toBooleanStrictOrNull() ?: AppSettings.DEFAULT.widgetShowDate,
                widgetBorderWidth = map["widgetBorder"]?.toIntOrNull()?.coerceIn(0, 8) ?: AppSettings.DEFAULT.widgetBorderWidth,
                widgetBorderColor = colorOf("widgetBorderColor"),
                widgetBackgroundColor = colorOf("widgetBgColor"),
                iconBackgroundColor = colorOf("iconBgColor"),
                iconFaceColor = colorOf("iconFaceColor"),
                iconHandColor = colorOf("iconHandColor"),
                iconAccentColor = colorOf("iconAccentColor"),
                iconShapes = map["iconShapes"]?.split('|')?.mapNotNull { IconShape.decode(it) } ?: emptyList(),
                appLanguage = map["lang"] ?: "ru"
            ).normalized()
        } catch (_: Exception) { null }
    }
}

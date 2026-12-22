package com.sova.shellclock

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WorldClockScreen(
    showSeconds: Boolean,
    use24HourFormat: Boolean,
    sortType: Int,
    hideEmptyRegions: Boolean = true,
    showTimezoneName: Boolean = false,
    mainCityName: String? = null,
    timeZoneId: String? = null,
    onMainCityChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("shellclock_prefs", Context.MODE_PRIVATE) }
    val cities = citiesList

    var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
    var searchQuery by remember { mutableStateOf("") }
    // Путь по каталогу: континент (вкладка) → страна → область/республика → города
    var selectedCountry by remember { mutableStateOf<String?>(null) }
    var selectedArea by remember { mutableStateOf<String?>(null) }

    fun toggleFavorite(cityName: String) {
        val newFavs = if (favorites.contains(cityName)) favorites - cityName else favorites + cityName
        favorites = newFavs
        prefs.edit().putStringSet("favorites", newFavs).apply()
    }

    val baseRegions = remember { cities.map { it.region }.distinct() }
    val favTitle = tr("Избранное")
    val regions = listOf("⭐ " + favTitle) + baseRegions.map { tr(it) }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(showSeconds) {
        while (true) {
            currentTime = System.currentTimeMillis()
            delay(if (showSeconds) 1_000L else 30_000L)
        }
    }

    val timePattern = if (use24HourFormat) "HH:mm" else "hh:mm a"
    val timeLocale = if (use24HourFormat) Locale.getDefault() else Locale.US

    val myTimeZone = remember(mainCityName, timeZoneId) {
        val zoneId = timeZoneId ?: cities.firstOrNull { it.name == mainCityName }?.timezone
        if (zoneId != null) TimeZone.getTimeZone(zoneId) else TimeZone.getDefault()
    }
    val myCityName = mainCityName ?: timeZoneId?.substringAfterLast('/') ?: "системный"

    val continent = if (selectedTabIndex > 0) baseRegions.getOrNull(selectedTabIndex - 1) else null
    val continentCities = remember(continent) { continent?.let { c -> cities.filter { it.region == c } } ?: emptyList() }
    val countries = remember(continent) { continentCities.map { it.country }.distinct().sorted() }
    val countryCities = remember(continent, selectedCountry) {
        selectedCountry?.let { country -> continentCities.filter { it.country == country } } ?: emptyList()
    }
    val areas = remember(countryCities) { countryCities.map { it.area }.distinct().sorted() }
    // Если у страны одна область (например, город федерального значения) — не гоним пользователя через лишний список
    val activeArea = when {
        selectedCountry == null -> null
        areas.size == 1 -> areas[0]
        else -> selectedArea
    }

    fun sortCities(list: List<CityTime>): List<CityTime> {
        val sorted = when (sortType) {
            0 -> list.sortedBy { it.name }
            1 -> list.sortedBy { it.timezone }
            2 -> list.sortedBy { TimeZone.getTimeZone(it.timezone).getOffset(currentTime) }
            else -> list
        }
        return sorted.sortedByDescending { it.name == mainCityName }
    }

    val trimmedQuery = searchQuery.trim()
    val searchResults = remember(trimmedQuery, sortType, currentTime, mainCityName) {
        if (trimmedQuery.isBlank()) emptyList()
        else sortCities(
            cities.filter {
                it.name.contains(trimmedQuery, ignoreCase = true) ||
                    it.country.contains(trimmedQuery, ignoreCase = true) ||
                    it.area.contains(trimmedQuery, ignoreCase = true)
            }
        )
    }

    val areaCities = remember(selectedCountry, activeArea, sortType, currentTime, mainCityName) {
        if (activeArea == null) emptyList()
        else sortCities(countryCities.filter { it.area == activeArea })
    }

    val favoriteCities = remember(selectedTabIndex, sortType, currentTime, favorites, mainCityName) {
        sortCities(cities.filter { favorites.contains(it.name) })
    }

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            tr("Мировое время"),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, top = 20.dp, end = 16.dp)
        )

        val myOffset = myTimeZone.getOffset(currentTime) / 60000
        val myOffsetSign = if (myOffset >= 0) "+" else "-"
        val myOffsetText = "UTC%s%02d:%02d".format(myOffsetSign, Math.abs(myOffset) / 60, Math.abs(myOffset) % 60)
        Text(
            "${tr("Ваш пояс")}: $myCityName · $myOffsetText",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 8.dp)
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text(tr("Поиск города...")) },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true
        )

        ScrollableTabRow(selectedTabIndex = selectedTabIndex, edgePadding = 16.dp, modifier = Modifier.padding(vertical = 8.dp)) {
            regions.forEachIndexed { index, region ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = {
                        selectedTabIndex = index
                        selectedCountry = null
                        selectedArea = null
                    },
                    text = { Text(region) }
                )
            }
        }

        // Хлебные крошки: страна → область/республика
        val countryCrumb = selectedCountry
        val areaCrumb = selectedArea
        if (trimmedQuery.isBlank() && continent != null && countryCrumb != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = {
                    selectedCountry = null
                    selectedArea = null
                }) { Text(tr(countryCrumb)) }
                if (areas.size > 1 && areaCrumb != null) {
                    Text("/", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { selectedArea = null }) { Text(tr(areaCrumb)) }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            when {
                trimmedQuery.isNotBlank() -> {
                    if (searchResults.isEmpty()) {
                        item { EmptyCities() }
                    } else {
                        items(searchResults, key = { it.name }) { city ->
                            CityRow(city, showCityContext = true, favorites, mainCityName,
                                myTimeZone, currentTime, timePattern, timeLocale, showTimezoneName,
                                onToggleFavorite = { toggleFavorite(city.name) }, onSetMain = { onMainCityChange(city.name) })
                        }
                    }
                }
                selectedTabIndex == 0 -> {
                    if (favoriteCities.isEmpty()) {
                        item { EmptyCities() }
                    } else {
                        items(favoriteCities, key = { it.name }) { city ->
                            CityRow(city, showCityContext = true, favorites, mainCityName,
                                myTimeZone, currentTime, timePattern, timeLocale, showTimezoneName,
                                onToggleFavorite = { toggleFavorite(city.name) }, onSetMain = { onMainCityChange(city.name) })
                        }
                    }
                }
                // Шаг 1: страны континента
                selectedCountry == null -> {
                    item {
                        Text(
                            tr("Выберите страну"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(countries, key = { it }) { country ->
                        val count = continentCities.count { it.country == country }
                        PickerRow(title = tr(country), subtitle = count.toString()) {
                            selectedCountry = country
                            selectedArea = null
                        }
                    }
                }
                // Шаг 2: области/республики страны
                activeArea == null -> {
                    item {
                        Text(
                            tr("Выберите регион"),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(areas, key = { it }) { area ->
                        val count = countryCities.count { it.area == area }
                        PickerRow(title = tr(area), subtitle = count.toString()) { selectedArea = area }
                    }
                }
                // Шаг 3: города выбранной области
                else -> {
                    if (areaCities.isEmpty()) {
                        item { EmptyCities() }
                    } else {
                        items(areaCities, key = { it.name }) { city ->
                            CityRow(city, showCityContext = false, favorites, mainCityName,
                                myTimeZone, currentTime, timePattern, timeLocale, showTimezoneName,
                                onToggleFavorite = { toggleFavorite(city.name) }, onSetMain = { onMainCityChange(city.name) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCities() {
    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(tr("Нет городов"), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PickerRow(title: String, subtitle: String, onClick: () -> Unit) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(text = subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun CityRow(
    city: CityTime,
    showCityContext: Boolean,
    favorites: Set<String>,
    mainCityName: String?,
    myTimeZone: TimeZone,
    currentTime: Long,
    timePattern: String,
    timeLocale: Locale,
    showTimezoneName: Boolean,
    onToggleFavorite: () -> Unit,
    onSetMain: () -> Unit
) {
    val sdf = remember(timePattern, city.timezone) {
        SimpleDateFormat(timePattern, timeLocale).apply { timeZone = TimeZone.getTimeZone(city.timezone) }
    }
    val isFav = favorites.contains(city.name)
    val isMain = city.name == mainCityName

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isMain) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = tr("Избранное"),
                        tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(onClick = onSetMain) {
                    Icon(
                        imageVector = if (isMain) Icons.Filled.Home else Icons.Outlined.Home,
                        contentDescription = tr("Главный"),
                        tint = if (isMain) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(city.name), fontSize = 18.sp, fontWeight = if (isMain) FontWeight.Bold else FontWeight.Medium)
                        if (isMain) {
                            Spacer(Modifier.width(6.dp))
                            Text(tr("(Главный)"), fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (showCityContext) {
                        Text(
                            "${tr(city.country)} · ${tr(city.area)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (showTimezoneName) {
                        Text(city.timezone, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val diffMinutes = (TimeZone.getTimeZone(city.timezone).getOffset(currentTime) - myTimeZone.getOffset(currentTime)) / 60000
                    if (!isMain && diffMinutes != 0) {
                        val sign = if (diffMinutes > 0) "+" else "−"
                        val absMinutes = Math.abs(diffMinutes)
                        val diffText = if (absMinutes % 60 == 0) "${absMinutes / 60} ч" else "${absMinutes} мин"
                        Text("$sign$diffText", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text(sdf.format(Date(currentTime)), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

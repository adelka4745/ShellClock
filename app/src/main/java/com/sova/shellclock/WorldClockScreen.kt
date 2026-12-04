package com.sova.shellclock

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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

data class CityTime(val name: String, val timezone: String, val region: String)

val citiesList: List<CityTime> = listOf(
    CityTime("Лондон", "Europe/London", "Европа"), CityTime("Париж", "Europe/Paris", "Европа"),
    CityTime("Берлин", "Europe/Berlin", "Европа"), CityTime("Рим", "Europe/Rome", "Европа"),
    CityTime("Мадрид", "Europe/Madrid", "Европа"), CityTime("Амстердам", "Europe/Amsterdam", "Европа"),
    CityTime("Афины", "Europe/Athens", "Европа"), CityTime("Москва", "Europe/Moscow", "Европа"),
    CityTime("Стамбул", "Europe/Istanbul", "Европа"), CityTime("Киев", "Europe/Kyiv", "Европа"),
    CityTime("Минск", "Europe/Minsk", "Европа"), CityTime("Вена", "Europe/Vienna", "Европа"),
    CityTime("Брюссель", "Europe/Brussels", "Европа"), CityTime("Будапешт", "Europe/Budapest", "Европа"),
    CityTime("Варшава", "Europe/Warsaw", "Европа"), CityTime("Копенгаген", "Europe/Copenhagen", "Европа"),
    CityTime("Лиссабон", "Europe/Lisbon", "Европа"), CityTime("Осло", "Europe/Oslo", "Европа"),
    CityTime("Прага", "Europe/Prague", "Европа"), CityTime("Стокгольм", "Europe/Stockholm", "Европа"),
    CityTime("Хельсинки", "Europe/Helsinki", "Европа"), CityTime("Дублин", "Europe/Dublin", "Европа"),
    CityTime("Цюрих", "Europe/Zurich", "Европа"), CityTime("Женева", "Europe/Zurich", "Европа"),
    CityTime("Мюнхен", "Europe/Berlin", "Европа"), CityTime("Гамбург", "Europe/Berlin", "Европа"),
    CityTime("Милан", "Europe/Rome", "Европа"), CityTime("Неаполь", "Europe/Rome", "Европа"),
    CityTime("Барселона", "Europe/Madrid", "Европа"), CityTime("Валенсия", "Europe/Madrid", "Европа"),
    CityTime("Эдинбург", "Europe/London", "Европа"), CityTime("Манчестер", "Europe/London", "Европа"),
    CityTime("Казань", "Europe/Moscow", "Европа"),
    CityTime("Дубай", "Asia/Dubai", "Азия"), CityTime("Екатеринбург", "Asia/Yekaterinburg", "Азия"),
    CityTime("Ташкент", "Asia/Tashkent", "Азия"), CityTime("Алматы", "Asia/Almaty", "Азия"),
    CityTime("Нью-Дели", "Asia/Kolkata", "Азия"), CityTime("Бангкок", "Asia/Bangkok", "Азия"),
    CityTime("Сингапур", "Asia/Singapore", "Азия"), CityTime("Шанхай", "Asia/Shanghai", "Азия"),
    CityTime("Гонконг", "Asia/Hong_Kong", "Азия"), CityTime("Токио", "Asia/Tokyo", "Азия"),
    CityTime("Сеул", "Asia/Seoul", "Азия"), CityTime("Владивосток", "Asia/Vladivostok", "Азия"),
    CityTime("Новосибирск", "Asia/Novosibirsk", "Азия"), CityTime("Иерусалим", "Asia/Jerusalem", "Азия"),
    CityTime("Абу-Даби", "Asia/Dubai", "Азия"), CityTime("Астана", "Asia/Qostanay", "Азия"),
    CityTime("Баку", "Asia/Baku", "Азия"), CityTime("Багдад", "Asia/Baghdad", "Азия"),
    CityTime("Бейрут", "Asia/Beirut", "Азия"), CityTime("Джакарта", "Asia/Jakarta", "Азия"),
    CityTime("Доха", "Asia/Qatar", "Азия"), CityTime("Ереван", "Asia/Yerevan", "Азия"),
    CityTime("Кабул", "Asia/Kabul", "Азия"), CityTime("Карачи", "Asia/Karachi", "Азия"),
    CityTime("Катманду", "Asia/Kathmandu", "Азия"), CityTime("Куала-Лумпур", "Asia/Kuala_Lumpur", "Азия"),
    CityTime("Манила", "Asia/Manila", "Азия"), CityTime("Маскат", "Asia/Muscat", "Азия"),
    CityTime("Омск", "Asia/Omsk", "Азия"), CityTime("Красноярск", "Asia/Krasnoyarsk", "Азия"),
    CityTime("Иркутск", "Asia/Irkutsk", "Азия"), CityTime("Эр-Рияд", "Asia/Riyadh", "Азия"),
    CityTime("Уфа", "Asia/Yekaterinburg", "Азия"), CityTime("Самара", "Europe/Samara", "Азия"),
    CityTime("Челябинск", "Asia/Yekaterinburg", "Азия"), CityTime("Пермь", "Asia/Yekaterinburg", "Азия"),
    CityTime("Хабаровск", "Asia/Vladivostok", "Азия"), CityTime("Якутск", "Asia/Yakutsk", "Азия"),
    CityTime("Магадан", "Asia/Magadan", "Азия"),
    CityTime("Гонолулу", "Pacific/Honolulu", "Америка"), CityTime("Лос-Анджелес", "America/Los_Angeles", "Америка"),
    CityTime("Денвер", "America/Denver", "Америка"), CityTime("Чикаго", "America/Chicago", "Америка"),
    CityTime("Нью-Йорк", "America/New_York", "Америка"), CityTime("Торонто", "America/Toronto", "Америка"),
    CityTime("Мехико", "America/Mexico_City", "Америка"), CityTime("Сан-Паулу", "America/Sao_Paulo", "Америка"),
    CityTime("Рио-де-Жанейро", "America/Sao_Paulo", "Америка"), CityTime("Буэнос-Айрес", "America/Argentina/Buenos_Aires", "Америка"),
    CityTime("Сантьяго", "America/Santiago", "Америка"), CityTime("Анкоридж", "America/Anchorage", "Америка"),
    CityTime("Богота", "America/Bogota", "Америка"), CityTime("Бостон", "America/New_York", "Америка"),
    CityTime("Вашингтон", "America/New_York", "Америка"), CityTime("Ванкувер", "America/Vancouver", "Америка"),
    CityTime("Гавана", "America/Havana", "Америка"), CityTime("Каракас", "America/Caracas", "Америка"),
    CityTime("Лима", "America/Lima", "Америка"), CityTime("Майами", "America/New_York", "Америка"),
    CityTime("Монреаль", "America/Toronto", "Америка"), CityTime("Панама", "America/Panama", "Америка"),
    CityTime("Сан-Франциско", "America/Los_Angeles", "Америка"), CityTime("Сиэтл", "America/Los_Angeles", "Америка"),
    CityTime("Филадельфия", "America/New_York", "Америка"), CityTime("Хьюстон", "America/Chicago", "Америка"),
    CityTime("Даллас", "America/Chicago", "Америка"), CityTime("Сан-Диего", "America/Los_Angeles", "Америка"),
    CityTime("Оттава", "America/Toronto", "Америка"), CityTime("Калгари", "America/Edmonton", "Америка"),
    CityTime("Монтевидео", "America/Montevideo", "Америка"), CityTime("Кито", "America/Guayaquil", "Америка"),
    CityTime("Каир", "Africa/Cairo", "Африка"), CityTime("Йоханнесбург", "Africa/Johannesburg", "Африка"),
    CityTime("Найроби", "Africa/Nairobi", "Африка"), CityTime("Лагос", "Africa/Lagos", "Африка"),
    CityTime("Касабланка", "Africa/Casablanca", "Африка"), CityTime("Аддис-Абеба", "Africa/Addis_Ababa", "Африка"),
    CityTime("Алжир", "Africa/Algiers", "Африка"), CityTime("Аккра", "Africa/Accra", "Африка"),
    CityTime("Дакар", "Africa/Dakar", "Африка"), CityTime("Киншаса", "Africa/Kinshasa", "Африка"),
    CityTime("Луанда", "Africa/Luanda", "Африка"), CityTime("Мапуту", "Africa/Maputo", "Африка"),
    CityTime("Рабат", "Africa/Casablanca", "Африка"), CityTime("Тунис", "Africa/Tunis", "Африка"),
    CityTime("Хартум", "Africa/Khartoum", "Африка"), CityTime("Дар-эс-Салам", "Africa/Dar_es_Salaam", "Африка"),
    CityTime("Сидней", "Australia/Sydney", "Австралия и Океания"), CityTime("Мельбурн", "Australia/Melbourne", "Австралия и Океания"),
    CityTime("Перт", "Australia/Perth", "Австралия и Океания"), CityTime("Окленд", "Pacific/Auckland", "Австралия и Океания"),
    CityTime("Сува", "Pacific/Fiji", "Австралия и Океания"), CityTime("Брисбен", "Australia/Brisbane", "Австралия и Океания"),
    CityTime("Аделаида", "Australia/Cen. Australia", "Австралия и Океания"), CityTime("Веллингтон", "Pacific/Auckland", "Австралия и Океания"),
    CityTime("Хобарт", "Australia/Hobart", "Австралия и Океания"), CityTime("Дарвин", "Australia/Darwin", "Австралия и Океания"),
    CityTime("Порт-Морсби", "Pacific/Port_Moresby", "Австралия и Океания")
)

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

    val filteredCities = remember(selectedTabIndex, sortType, regions, currentTime, searchQuery, favorites, mainCityName) {
        val regionCities = if (selectedTabIndex == 0) cities.filter { favorites.contains(it.name) }
        else if (selectedTabIndex - 1 in baseRegions.indices) cities.filter { it.region == baseRegions[selectedTabIndex - 1] }
        else emptyList()

        val searched = if (searchQuery.isBlank()) regionCities else regionCities.filter { it.name.contains(searchQuery, ignoreCase = true) }

        val sorted = when (sortType) {
            0 -> searched.sortedBy { it.name }
            1 -> searched.sortedBy { it.timezone }
            2 -> searched.sortedBy { TimeZone.getTimeZone(it.timezone).getOffset(currentTime) }
            else -> searched
        }

        sorted.sortedByDescending { it.name == mainCityName }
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
                Tab(selected = selectedTabIndex == index, onClick = { selectedTabIndex = index }, text = { Text(region) })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            if (filteredCities.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(tr("Нет городов"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(filteredCities, key = { it.name }) { city ->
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
                                IconButton(onClick = { toggleFavorite(city.name) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                        contentDescription = tr("Избранное"),
                                        tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                IconButton(onClick = { onMainCityChange(city.name) }) {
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
            }
        }
    }
}

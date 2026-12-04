package com.sova.shellclock

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.math.MathContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit
import kotlin.random.Random

private class ConverterGroup(val title: String, val units: List<String>, val toBase: Map<String, Double>?)

private val converterGroups = listOf(
    ConverterGroup("Длина", listOf("mm", "cm", "m", "km", "in", "ft", "mi"),
        mapOf("mm" to 0.001, "cm" to 0.01, "m" to 1.0, "km" to 1000.0, "in" to 0.0254, "ft" to 0.3048, "mi" to 1609.344)),
    ConverterGroup("Масса", listOf("mg", "g", "kg", "t", "oz", "lb"),
        mapOf("mg" to 1e-6, "g" to 0.001, "kg" to 1.0, "t" to 1000.0, "oz" to 0.028349523125, "lb" to 0.45359237)),
    ConverterGroup("Объём", listOf("ml", "l", "gal"),
        mapOf("ml" to 0.001, "l" to 1.0, "gal" to 3.785411784)),
    ConverterGroup("Температура", listOf("°C", "°F", "K"), null)
)

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT)

private fun parseDate(text: String): LocalDate? = try {
    LocalDate.parse(text.trim(), dateFormatter)
} catch (e: DateTimeParseException) {
    null
}

private fun convertTemperature(value: Double, from: String, to: String): Double {
    val celsius = when (from) {
        "°F" -> (value - 32) * 5 / 9
        "K" -> value - 273.15
        else -> value
    }
    return when (to) {
        "°F" -> celsius * 9 / 5 + 32
        "K" -> celsius + 273.15
        else -> celsius
    }
}

private fun ConverterGroup.convert(value: Double, from: String, to: String): Double {
    val factors = toBase ?: return convertTemperature(value, from, to)
    return value * factors.getValue(from) / factors.getValue(to)
}

private fun formatNumber(value: Double): String =
    if (value.isNaN() || value.isInfinite()) "—"
    else BigDecimal(value).round(MathContext(8)).stripTrailingZeros().toPlainString()

@Composable
internal fun UnitConverterScreen() {
    var groupIndex by remember { mutableIntStateOf(0) }
    var fromIndex by remember { mutableIntStateOf(0) }
    var toIndex by remember { mutableIntStateOf(1) }
    var input by remember { mutableStateOf("1") }

    val group = converterGroups[groupIndex]
    val from = group.units[fromIndex]
    val to = group.units[toIndex]
    val number = input.replace(',', '.').toDoubleOrNull()

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(converterGroups) { index, item ->
                FilterChip(
                    selected = index == groupIndex,
                    onClick = { groupIndex = index; fromIndex = 0; toIndex = 1 },
                    label = { Text(tr(item.title)) }
                )
            }
        }

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(tr("Значение")) },
            singleLine = true,
            isError = number == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )

        Text(tr("Из"), fontWeight = FontWeight.Bold)
        UnitChips(group.units, fromIndex) { fromIndex = it }
        Text(tr("В"), fontWeight = FontWeight.Bold)
        UnitChips(group.units, toIndex) { toIndex = it }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                val result = number?.let { formatNumber(group.convert(it, from, to)) + " " + to }
                Text(result ?: tr("Введите число"), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun UnitChips(units: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(units) { index, unit ->
            FilterChip(selected = index == selectedIndex, onClick = { onSelect(index) }, label = { Text(unit) })
        }
    }
}

@Composable
internal fun DateToolsScreen() {
    val today = LocalDate.now()
    val newYear = LocalDate.of(today.year + 1, 1, 1)
    var eventText by remember { mutableStateOf("") }
    var firstText by remember { mutableStateOf("") }
    var secondText by remember { mutableStateOf("") }

    val eventDate = parseDate(eventText)
    val firstDate = parseDate(firstText)
    val secondDate = parseDate(secondText)

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("До Нового года"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(tr("Дней осталось:") + " " + ChronoUnit.DAYS.between(today, newYear), fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Отсчёт до события"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = eventText,
                    onValueChange = { eventText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(tr("Дата (дд.мм.гггг)")) },
                    singleLine = true,
                    isError = eventText.isNotBlank() && eventDate == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                eventDate?.let { date ->
                    val days = ChronoUnit.DAYS.between(today, date)
                    Text(
                        when {
                            days > 0 -> tr("До события осталось:") + " $days"
                            days < 0 -> tr("Прошло дней:") + " ${-days}"
                            else -> tr("Событие сегодня")
                        },
                        fontSize = 20.sp
                    )
                }
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Разница между датами"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = firstText,
                    onValueChange = { firstText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(tr("Первая дата (дд.мм.гггг)")) },
                    singleLine = true,
                    isError = firstText.isNotBlank() && firstDate == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = secondText,
                    onValueChange = { secondText = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(tr("Вторая дата (дд.мм.гггг)")) },
                    singleLine = true,
                    isError = secondText.isNotBlank() && secondDate == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                if (firstDate != null && secondDate != null) {
                    val days = ChronoUnit.DAYS.between(firstDate, secondDate)
                    Text(tr("Разница:") + " ${kotlin.math.abs(days)} " + tr("дн."), fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
internal fun RandomPickerScreen() {
    val heads = tr("Орёл")
    val tails = tr("Решка")
    var coin by remember { mutableStateOf<String?>(null) }
    var minText by remember { mutableStateOf("1") }
    var maxText by remember { mutableStateOf("100") }
    var number by remember { mutableStateOf<Int?>(null) }

    val min = minText.toIntOrNull()
    val max = maxText.toIntOrNull()
    val range = if (min != null && max != null && min <= max) min..max else null

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Монетка"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                coin?.let { Text(it, fontSize = 36.sp, fontWeight = FontWeight.Bold) }
                Button(onClick = { coin = if (Random.nextBoolean()) heads else tails }) {
                    Text(tr("Подбросить монетку"))
                }
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Случайное число"), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text(tr("От")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = maxText,
                        onValueChange = { maxText = it },
                        modifier = Modifier.weight(1f),
                        label = { Text(tr("До")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                number?.let { Text(it.toString(), fontSize = 36.sp, fontWeight = FontWeight.Bold) }
                Button(enabled = range != null, onClick = { number = range!!.random() }) {
                    Text(tr("Выбрать число"))
                }
            }
        }
    }
}

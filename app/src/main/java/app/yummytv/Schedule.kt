package app.yummytv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Расписание онгоингов: GET anime/schedule.
 * Каждая карточка — одно аниме; время следующей серии лежит в CardData.added (unix-секунды),
 * подпись под постером — «18:30 · серия 5».
 */
suspend fun loadSchedule(): List<CardData> {
    val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    return Net.api.schedule().response.orEmpty().mapNotNull { s ->
        val e = s.episodes ?: return@mapNotNull null
        val next = e.next_date ?: return@mapNotNull null
        if (next <= 0L) return@mapNotNull null
        val time = timeFmt.format(Date(next * 1000))
        val sub = e.aired?.let { "$time · серия ${it + 1}" } ?: time
        CardData(
            animeId = s.anime_id,
            title = s.title ?: "—",
            subtitle = sub,
            poster = s.poster?.medium.fixUrl(),
            url = s.anime_url ?: s.anime_id.toString(),
            added = next
        )
    }
}

private fun midnight(millis: Long): Long =
    Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

/** 7 дней, начиная с сегодняшнего, и «Позже» для серий дальше недели */
private fun buildDays(all: List<CardData>): List<Pair<String, List<CardData>>> {
    val start = midnight(System.currentTimeMillis())
    val buckets = Array(8) { ArrayList<CardData>() }
    for (c in all) {
        val d = Math.round((midnight(c.added * 1000) - start) / 86_400_000.0).toInt()
        if (d < 0) continue // уже вышло раньше — в расписании не нужно
        buckets[if (d > 6) 7 else d].add(c)
    }
    val dayFmt = SimpleDateFormat("EE, d MMM", Locale("ru"))
    val days = ArrayList<Pair<String, List<CardData>>>()
    for (i in 0..6) {
        val label = when (i) {
            0 -> "Сегодня"
            1 -> "Завтра"
            else -> dayFmt.format(Date(start + i * 86_400_000L + 12 * 3_600_000L))
                .replaceFirstChar { it.uppercase() }
        }
        days.add(label to buckets[i].sortedBy { it.added })
    }
    if (buckets[7].isNotEmpty()) days.add("Позже" to buckets[7].sortedBy { it.added })
    return days
}

@Composable
fun ScheduleScreen(onOpen: (String) -> Unit) {
    var sel by remember { mutableIntStateOf(0) }
    val (st, retry) = rememberLoad("schedule") {
        Cache.schedule.get("all") ?: Cache.schedule.put("all", loadSchedule())
    }
    Column(Modifier.fillMaxSize()) {
        SectionTitle("Расписание выхода серий", Modifier.padding(horizontal = hPad(), vertical = 8.dp))
        LoadView(st, retry, skeleton = { SkeletonGrid() }) { all ->
            val days = remember(all) { buildDays(all) }
            val idx = sel.coerceIn(0, days.lastIndex)
            Column(Modifier.fillMaxSize()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = hPad(), vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(days) { i, d ->
                        TvButton("${d.first} · ${d.second.size}", selected = i == idx) { sel = i }
                    }
                }
                val list = days[idx].second
                if (list.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("В этот день выходов нет", color = TextDim, fontSize = 18.sp)
                    }
                } else {
                    CardGrid(list, onOpen)
                }
            }
        }
    }
}

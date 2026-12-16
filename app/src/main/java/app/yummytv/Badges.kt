package app.yummytv

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Списки пользователя «Просмотрено» (2) и «В планах» (1): по ним рисуем значок на постерах.
 * Цвета те же, что у кнопки списка на странице аниме (ListColors).
 */
object MyLists {
    private val map = HashMap<Long, Int>()

    /** Меняется при любом изменении — по нему постеры перерисовываются */
    var version by mutableIntStateOf(0)
        private set

    /** Номер списка (1 или 2) или null, если аниме ни в одном из этих списков */
    fun of(animeId: Long): Int? {
        if (version < 0 || animeId == 0L) return null
        return map[animeId]
    }

    fun set(animeId: Long, list: Int?) {
        if (animeId == 0L) return
        val old = map[animeId]
        val new = list?.takeIf { it == 1 || it == 2 }
        if (old == new) return
        if (new == null) map.remove(animeId) else map[animeId] = new
        version++
    }

    fun clear() {
        map.clear()
        version++
    }

    suspend fun refresh() {
        val uid = Session.userId
        if (uid == 0L) return
        val fresh = HashMap<Long, Int>()
        for (l in listOf(1, 2)) {
            for (c in Net.api.userList(uid, l).response.orEmpty()) {
                if (c.anime_id != 0L) fresh[c.anime_id] = l
            }
        }
        map.clear()
        map.putAll(fresh)
        version++
    }
}

/** Круглый значок в углу постера: ✓ на синем — просмотрено, закладка на фиолетовом — в планах */
@Composable
fun ListBadge(listId: Int, modifier: Modifier = Modifier, size: Dp = 26.dp) {
    val color = ListColors[listId] ?: return
    Box(
        modifier
            .size(size)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(color)
            .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (listId == 2) {
            Icon(Icons.Filled.Check, contentDescription = "Просмотрено", tint = Color.White, modifier = Modifier.size(size * 0.65f))
        } else {
            Canvas(Modifier.width(size * 0.40f).height(size * 0.52f)) {
                val w = this.size.width
                val h = this.size.height
                val p = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h)
                    lineTo(w / 2f, h * 0.70f)
                    lineTo(0f, h)
                    close()
                }
                drawPath(p, Color.White)
            }
        }
    }
}

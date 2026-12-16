package app.yummytv

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.nativeKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.util.Locale

val Accent = Color(0xFFFF5C8A)
val Bg = Color(0xFF0B0B1A)
val Panel = Color(0xFF1B1C36)
val TextDim = Color(0xFFA3A9BC)
val Gold = Color(0xFFF2A900)
val Green = Color(0xFF3DDC84)

// цвет кнопки списка на странице аниме (id списка -> цвет)
val ListColors = mapOf(
    0 to Color(0xFF22A559), // Смотрю — зелёный
    1 to Color(0xFF8B5CF6), // В планах — фиолетовый
    2 to Color(0xFF2F7DE1), // Просмотрено — синий
    3 to Color(0xFF6B7280), // Брошено — серый
    5 to Color(0xFFD98E04)  // Отложено — янтарный
)

// id списка на сервере -> название (для кнопки «в список» на странице аниме)
val ListNames = listOf(0 to "Смотрю", 1 to "В планах", 2 to "Просмотрено", 3 to "Брошено", 5 to "Отложено")

fun Double.fmt(): String = String.format(Locale.US, "%.2f", this)

fun String?.fixUrl(): String? {
    val s = this ?: return null
    if (s.isBlank()) return null
    return when {
        s.startsWith("//") -> "https:$s"
        s.startsWith("/") -> Config.SITE + s
        else -> s
    }
}

data class CardData(
    val animeId: Long = 0L,
    val title: String,
    val subtitle: String?,
    val poster: String?,
    val url: String,
    val rating: Double? = null,
    val rank: Int? = null,
    val status: String? = null,
    val added: Long = 0L,
    val description: String? = null,
    val banner: String? = null,
    val progress: Float? = null,
    val hero: String? = null
)

fun AnimeCard.toCard(rank: Int? = null) = CardData(
    animeId = anime_id,
    title = title ?: "—",
    subtitle = listOfNotNull(type?.name, year?.toString()).joinToString(" · ").ifEmpty { null },
    poster = poster?.medium.fixUrl(),
    url = anime_url ?: anime_id.toString(),
    rating = rating.ratingValue()?.takeIf { it > 0.0 },
    rank = rank,
    status = anime_status?.alias,
    added = date ?: 0L,
    description = description?.takeIf { it.isNotBlank() },
    banner = poster?.big.fixUrl() ?: poster?.medium.fixUrl(),
    hero = poster?.fullsize.fixUrl() ?: poster?.huge.fixUrl() ?: poster?.big.fixUrl()
)

fun ViewingItem.toCard(pos: Int) = CardData(
    animeId = anime_id,
    title = "$pos. ${title ?: "—"}",
    subtitle = listOfNotNull(type?.name, year?.toString(), data?.text?.takeIf { it.isNotBlank() })
        .joinToString(" · ").ifEmpty { null },
    poster = poster?.medium.fixUrl(),
    url = anime_url ?: anime_id.toString(),
    status = anime_status?.alias
)

// ---------- загрузка данных ----------

sealed interface Load<out T> {
    object Loading : Load<Nothing>
    data class Ok<out T>(val v: T) : Load<T>
    data class Err(val msg: String) : Load<Nothing>
}

@Composable
fun <T> rememberLoad(key: Any? = null, block: suspend () -> T): Pair<Load<T>, () -> Unit> {
    var attempt by remember { mutableIntStateOf(0) }
    var state by remember(key) { mutableStateOf<Load<T>>(Load.Loading) }
    LaunchedEffect(key, attempt) {
        state = Load.Loading
        state = try {
            Load.Ok(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Load.Err(errText(e))
        }
    }
    val retry: () -> Unit = { attempt = attempt + 1 }
    return state to retry
}

@Composable
fun <T> LoadView(
    state: Load<T>,
    retry: () -> Unit,
    skeleton: (@Composable () -> Unit)? = null,
    content: @Composable (T) -> Unit
) {
    when (state) {
        is Load.Loading -> if (skeleton != null) {
            skeleton()
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Accent)
            }
        }
        is Load.Err -> Column(
            Modifier.fillMaxSize().padding(hPad()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(state.msg, color = Color.White, fontSize = 18.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            TvButton("Повторить", onClick = retry)
        }
        is Load.Ok -> content(state.v)
    }
}

// ---------- элементы, управляемые пультом ----------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusBox(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    shape: Shape = RoundedCornerShape(14.dp),
    onLongClick: (() -> Unit)? = null,
    content: @Composable (Boolean) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val held = remember { booleanArrayOf(false) }
    // долгое нажатие: палец на экране, удержание «ОК» на пульте или кнопка «Меню»
    val longKeys = if (onLongClick == null) Modifier else Modifier.onPreviewKeyEvent { e ->
        val k = e.key
        val ok = k == Key.DirectionCenter || k == Key.Enter || k == Key.NumPadEnter
        when {
            k == Key.Menu && e.type == KeyEventType.KeyDown -> { onLongClick(); true }
            ok && e.type == KeyEventType.KeyDown && e.nativeKeyEvent.isLongPress -> { held[0] = true; onLongClick(); true }
            ok && e.type == KeyEventType.KeyUp && held[0] -> { held[0] = false; true }
            else -> false
        }
    }
    val clickMod = if (onLongClick == null) Modifier.clickable(onClick = onClick)
    else Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.06f else 1f,
        animationSpec = tween(160),
        label = "focusScale"
    )
    Box(
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .then(longKeys)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (focused) Modifier.border(3.dp, AccentBrush, shape) else Modifier)
            .clip(shape)
            .then(clickMod)
    ) {
        content(focused)
    }
}

@Composable
fun TvButton(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    fill: Boolean = false,
    tint: Color? = null,
    onClick: () -> Unit
) {
    FocusBox(modifier = modifier, onClick = onClick, shape = RoundedCornerShape(14.dp)) { focused ->
        val bg = when {
            tint != null -> Modifier.background(tint.copy(alpha = if (focused) 1f else 0.85f))
            selected -> Modifier.background(AccentBrush)
            else -> Modifier.background(if (focused) GlassHi else Glass)
        }
        Box(
            Modifier
                .then(if (fill) Modifier.fillMaxWidth() else Modifier)
                .then(bg)
                .padding(horizontal = 20.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AccentButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    FocusBox(modifier = modifier, onClick = onClick, shape = RoundedCornerShape(14.dp)) {
        Row(
            Modifier.background(AccentBrush).padding(horizontal = 24.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            Text(text, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

/** Кнопка-иконка (шестерёнка, «назад» и т.п.) */
@Composable
fun IconTvButton(
    icon: ImageVector,
    desc: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    pad: Dp = 12.dp,
    onClick: () -> Unit
) {
    FocusBox(modifier = modifier, onClick = onClick, shape = RoundedCornerShape(50)) { focused ->
        Box(
            Modifier.background(if (focused) GlassHi else Glass).padding(pad),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = desc, tint = Color.White, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
fun RatingBadge(value: Double, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xB3000000))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("★", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(4.dp))
        Text(value.fmt(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun RankBadge(rank: Int, modifier: Modifier = Modifier) {
    Text(
        "#$rank",
        color = Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(AccentBrush)
            .padding(horizontal = 9.dp, vertical = 3.dp)
    )
}

/**
 * При фокусе прокручивает список так, чтобы элемент был виден целиком
 * и рядом оставался кусочек соседних (понятно, что список не закончился).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.peekOnFocus(peekX: Dp = 0.dp, peekY: Dp = 0.dp): Modifier {
    val bring = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var hasFocus by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    LaunchedEffect(hasFocus, size) {
        if (hasFocus && size != IntSize.Zero) {
            val px = with(density) { peekX.toPx() }
            val py = with(density) { peekY.toPx() }
            bring.bringIntoView(Rect(-px, -py, size.width + px, size.height + py))
        }
    }
    return this
        .onSizeChanged { size = it }
        .bringIntoViewRequester(bring)
        .onFocusChanged { hasFocus = it.hasFocus }
}

@Composable
fun PosterCard(
    item: CardData,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val setBackdrop = LocalBackdrop.current
    Column(
        modifier
            .peekOnFocus(peekX = 56.dp, peekY = 48.dp)
            .onFocusChanged { if (it.hasFocus) setBackdrop(item.poster) }
    ) {
        FocusBox(
            modifier = Modifier.fillMaxWidth().aspectRatio(0.68f),
            onClick = onClick,
            shape = RoundedCornerShape(18.dp),
            onLongClick = onLongPress
        ) {
            Box(Modifier.fillMaxSize().background(Panel)) {
                AsyncImage(
                    model = item.poster,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // название поверх постера на тёмном градиенте
                val p = item.progress?.takeIf { it > 0f }
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF2070710))))
                        .padding(start = 10.dp, end = 10.dp, top = 30.dp, bottom = if (p != null) 12.dp else 10.dp)
                ) {
                    Text(
                        item.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    item.subtitle?.let {
                        Text(it, color = TextDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                item.rating?.let { RatingBadge(it, Modifier.align(Alignment.TopStart).padding(8.dp)) }
                // правый верхний угол: место в топе и значок «просмотрено» / «в планах»
                val listId = MyLists.of(item.animeId)
                if (item.rank != null || listId != null) {
                    Column(
                        Modifier.align(Alignment.TopEnd).padding(8.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        item.rank?.let { RankBadge(it) }
                        listId?.let { ListBadge(it) }
                    }
                }
                if (p != null) {
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color(0x66FFFFFF))
                    )
                    Box(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(p.coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(AccentBrush)
                    )
                }
            }
        }
    }
}

@Composable
fun CardGrid(items: List<CardData>, onOpen: (String) -> Unit) {
    if (items.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Ничего не найдено", color = TextDim, fontSize = 18.sp)
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(gridMin()),
        contentPadding = PaddingValues(start = hPad(), end = hPad(), top = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(items) { c ->
            PosterCard(c, Modifier.fillMaxWidth()) { onOpen(c.url) }
        }
    }
}

// ---------- выезжающее справа меню со списком ----------

data class SheetItem(val text: String, val selected: Boolean = false, val mark: String? = null)

/** Описание открытого бокового меню; рисуется поверх всего приложения (см. SheetOverlayHost) */
class SheetSpec(
    val title: String,
    val items: List<SheetItem>,
    val onDismiss: () -> Unit,
    val onPick: (Int) -> Unit
)

object SheetHost {
    var spec by mutableStateOf<SheetSpec?>(null)
    var owner: Any? = null
}

/**
 * Боковое меню. Само ничего не рисует на месте вызова — регистрирует себя в SheetHost,
 * а на весь экран (включая области под строкой состояния и панелью навигации) его рисует SheetOverlayHost.
 */
@Composable
fun SideSheet(
    title: String,
    items: List<SheetItem>,
    onDismiss: () -> Unit,
    hideBars: Boolean = false,
    onPick: (Int) -> Unit
) {
    val token = remember { Any() }
    val spec = SheetSpec(title, items, onDismiss, onPick)
    if (!isCompact()) {
        // Телевизор и планшет: обычное окно-диалог (оно само держит фокус пульта внутри меню)
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) { SheetOverlay(spec, handleBack = false) }
        return
    }
    SideEffect {
        SheetHost.owner = token
        SheetHost.spec = spec
    }
    DisposableEffect(token) {
        onDispose {
            if (SheetHost.owner === token) {
                SheetHost.owner = null
                SheetHost.spec = null
            }
        }
    }
}

@Composable
fun SheetOverlayHost() {
    val spec = SheetHost.spec ?: return
    androidx.compose.runtime.key(spec.title) { SheetOverlay(spec) }
}

@Composable
private fun SheetOverlay(spec: SheetSpec, handleBack: Boolean = true) {
    if (handleBack) BackHandler(onBack = spec.onDismiss)
    val dismiss by rememberUpdatedState(spec.onDismiss)
    val pick by rememberUpdatedState(spec.onPick)
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    val cfg = LocalConfiguration.current
    val landscape = cfg.screenWidthDp > cfg.screenHeightDp
    val items = spec.items
    val selIdx = items.indexOfFirst { it.selected }.coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selIdx - 3).coerceAtLeast(0))
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(300)
        try {
            focus.requestFocus()
        } catch (e: Exception) {
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .pointerInput(Unit) { detectTapGestures { dismiss() } }
            // пока меню открыто, фокус пульта не должен уходить на экран под ним
            .onPreviewKeyEvent { e -> e.key == Key.DirectionLeft || e.key == Key.DirectionRight }
    ) {
        AnimatedVisibility(
            visible = shown,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn()
        ) {
            Column(
                Modifier
                    .then(
                        if (!isCompact()) Modifier.width(380.dp)
                        else if (landscape) Modifier.width(340.dp)
                        else Modifier.fillMaxWidth(0.88f)
                    )
                    .fillMaxHeight()
                    .background(Color(0xFF14142B), RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp))
                    .pointerInput(Unit) { detectTapGestures { } }
                    .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Text(spec.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    itemsIndexed(items) { i, item ->
                        FocusBox(
                            modifier = (if (i == selIdx) Modifier.focusRequester(focus) else Modifier).fillMaxWidth(),
                            onClick = { pick(i) },
                            shape = RoundedCornerShape(14.dp)
                        ) { focused ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .background(if (item.selected) Accent.copy(alpha = 0.35f) else if (focused) GlassHi else Glass)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    item.text,
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                item.mark?.let {
                                    Text(it, color = Green, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

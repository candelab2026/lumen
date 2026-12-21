@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.lumen.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import com.lumen.app.AppStats
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.lumen.app.AppViewModel
import androidx.compose.ui.res.stringResource
import com.lumen.app.R
import com.lumen.app.BuildConfig
import com.lumen.app.ListState
import com.lumen.app.Screen
import com.lumen.app.Status
import com.lumen.app.data.Channel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TABS = listOf(R.string.tab_foryou, R.string.tab_live, R.string.tab_movies, R.string.tab_series, R.string.tab_guide, R.string.tab_settings)

@Composable
fun HomeScreen(vm: AppViewModel, active: Boolean) {
    val tabFrs = remember { List(TABS.size) { FocusRequester() } }
    val contentFr = remember { FocusRequester() }
    // all'avvio il layout può non essere pronto: si riprova finché il focus non è davvero sulla scheda
    LaunchedEffect(Unit) {
        repeat(20) {
            val r = runCatching { tabFrs[vm.tab].requestFocus() }
            if (r.getOrDefault(false)) return@LaunchedEffect
            delay(100)
        }
    }
    LaunchedEffect(vm.tab) {
        delay(300)
        vm.ensureLoaded(vm.tab)
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .focusProperties { if (!active) canFocus = false }
            .padding(horizontal = if (isCompact()) 16.dp else 40.dp, vertical = if (isCompact()) 10.dp else 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Logo(size = 22)
            Spacer(Modifier.width(16.dp))
            // le schede stanno in una riga scorrevole: se lo schermo è stretto non si comprimono mai
            Row(
                Modifier.weight(1f)
                    .focusProperties { enter = { tabFrs[vm.tab] } }
                    .focusGroup()
                    .noFocus().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
            TABS.forEachIndexed { i, labelId ->
                val label = stringResource(labelId)
                TvBox(
                    onClick = { vm.tab = i },
                    onFocus = { vm.tab = i },
                    focusRequester = tabFrs[i],
                    modifier = Modifier.focusProperties { down = contentFr },
                    selected = vm.tab == i,
                    focusScale = 1.06f,
                ) { f ->
                    val c = if (f || vm.tab == i) TextMain else TextDim
                    Row(
                        Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        TabIcon(i, c, 20.dp)
                        Text(
                            label,
                            color = c,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = if (vm.tab == i) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxSize().focusRequester(contentFr).focusGroup()) {
            when (vm.tab) {
                0 -> ForYouTab(vm)
                1 -> LiveTab(vm, active)
                2 -> MovieTab(vm, active)
                3 -> SeriesTab(vm, active)
                4 -> GuideTab(vm)
                else -> SettingsTab(vm)
            }
        }
    }
    // scadenza vicina (30 giorni o meno): promemoria fisso e discreto in alto a destra
    val exp = vm.account?.expiry
    if (exp != null && (exp - System.currentTimeMillis()) / 86_400_000L <= 30) {
        Text(
            stringResource(R.string.expires_on, java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT).format(Date(exp))),
            color = Gold, fontSize = 11.sp, maxLines = 1,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = if (isCompact()) 16.dp else 40.dp),
        )
    }
    }
}

// ---------- parti comuni ----------

@Composable
private fun ErrorBox(text: String?, onRetry: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(text ?: stringResource(R.string.error_generic), color = TextDim, fontSize = 16.sp)
        Spacer(Modifier.height(16.dp))
        Button(stringResource(R.string.retry), onClick = onRetry, primary = true)
    }
}

@Composable
fun CategoryList(entries: List<Pair<String, String>>, selected: String, onFocusCat: (String) -> Unit, onPick: (String) -> Unit, onRight: () -> Unit) {
    val frs = remember { mutableMapOf<String, FocusRequester>() }
    LazyColumn(
        Modifier.fillMaxHeight()
            .onPreviewKeyEvent { ev ->
                if (ev.key == Key.DirectionRight && ev.type == KeyEventType.KeyDown) { onRight(); true } else false
            }
            .focusProperties { enter = { frs[selected] ?: FocusRequester.Default } }.focusGroup().noFocus(),
        verticalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(entries, key = { it.first }) { (id, label) ->
            val fr = remember { FocusRequester() }
            DisposableEffect(id) {
                frs[id] = fr
                onDispose { if (frs[id] === fr) frs.remove(id) }
            }
            TvBox(onClick = { onPick(id) }, onFocus = { onFocusCat(id) }, focusRequester = fr, selected = id == selected, modifier = Modifier.fillMaxWidth()) { f ->
                Text(
                    label,
                    color = if (f || id == selected) TextMain else TextDim,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
    }
}

private val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())

fun fmtTime(t: Long): String = timeFmt.format(Date(t))

// ---------- Live ----------

/** Canali della categoria scelta in TV Live ("fav" preferiti, "rec" recenti, "*" tutti). */
fun channelsFor(vm: AppViewModel, st: ListState<Channel>): List<Channel> = when (vm.liveCat) {
    "*" -> st.items
    "fav" -> st.items.filter { "L${it.id}" in vm.favs }
    "rec" -> {
        val byId = st.items.associateBy { it.id }
        vm.recents.mapNotNull { byId[it] }
    }
    else -> st.byCat[vm.liveCat] ?: emptyList()
}

@Composable
private fun LiveTab(vm: AppViewModel, active: Boolean) {
    val st = vm.live
    when (st.status) {
        Status.Idle, Status.Loading -> Loading()
        Status.Error -> ErrorBox(st.error) { vm.ensureLoaded(1) }
        Status.Ready -> LiveContent(vm, st, active)
    }
}

@Composable
private fun LiveContent(vm: AppViewModel, st: ListState<Channel>, active: Boolean) {
    var query by remember { mutableStateOf("") }
    val statCtx = LocalContext.current
    LaunchedEffect(query.isNotBlank()) { if (query.isNotBlank()) AppStats.event(statCtx, "search_used") }
    val favs = vm.favs
    val lFav = stringResource(R.string.cat_favorites)
    val lRec = stringResource(R.string.cat_recent)
    val lAll = stringResource(R.string.cat_all_channels)
    val entries = remember(st, lFav) {
        listOf("fav" to lFav, "rec" to lRec, "*" to lAll) + st.cats.map { it.id to it.name }
    }
    val shown = remember(st, vm.liveCat, query, favs, vm.recents) {
        val q = query.trim()
        if (q.isNotEmpty()) st.items.filter { it.name.contains(q, true) } else channelsFor(vm, st)
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var jumpTick by remember { mutableIntStateOf(0) }

    // salto rapido nelle liste lunghe: avanti/indietro veloce (o pagina su/giù) = 10 canali
    fun jump(delta: Int) {
        if (shown.isEmpty()) return
        val cur = shown.indexOfFirst { "L${it.id}" == vm.lastFocus }.coerceAtLeast(0)
        val target = (cur + delta).coerceIn(0, shown.lastIndex)
        vm.lastFocus = "L${shown[target].id}"
        scope.launch {
            listState.scrollToItem(target)
            jumpTick++
        }
    }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.width(if (isCompact()) 150.dp else 200.dp)) {
            TvTextField(query, { query = it }, stringResource(R.string.search_channel), Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            CategoryList(entries, vm.liveCat, onFocusCat = { vm.liveCat = it }, onPick = {
                vm.liveCat = it
                query = ""
            }, onRight = {
                if (shown.isNotEmpty()) {
                    val idx = shown.indexOfFirst { "L${it.id}" == vm.lastFocus }.coerceAtLeast(0)
                    vm.lastFocus = "L${shown[idx].id}"
                    scope.launch {
                        if (listState.layoutInfo.visibleItemsInfo.none { it.index == idx }) listState.scrollToItem(idx)
                        jumpTick++
                    }
                }
            })
        }
        Column(Modifier.weight(1f)) {
        Box(
            Modifier.weight(1f).onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.MediaFastForward, Key.PageDown, Key.ChannelDown -> { jump(10); true }
                    Key.MediaRewind, Key.PageUp, Key.ChannelUp -> { jump(-10); true }
                    else -> false
                }
            },
        ) {
            if (shown.isEmpty()) {
                CenterMessage(
                    when {
                        query.isNotBlank() -> stringResource(R.string.empty_no_channel_found)
                        vm.liveCat == "fav" -> stringResource(R.string.empty_no_fav_channel)
                        vm.liveCat == "rec" -> stringResource(R.string.empty_no_recent)
                        else -> stringResource(R.string.empty_no_channels)
                    },
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    LazyColumn(
                        Modifier.noFocus().fillMaxWidth().weight(1f), state = listState,
                        verticalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        itemsIndexed(shown, key = { _, c -> c.id }) { i, ch ->
                            ChannelRow(vm, ch, shown, i, active, jumpTick)
                        }
                    }
                }
            }
        }
        // profilo attivo, sempre visibile sotto l'elenco
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "👤 " + stringResource(R.string.profile_active, profileLabel(vm)),
                color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                modifier = Modifier.padding(end = 16.dp),
            )
            Text(stringResource(R.string.live_hint_fav), color = TextDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        }
    }
}

/** Nome del profilo [i]: quello scelto dall'utente oppure "Profilo N". */
@Composable
fun profileLabel(vm: AppViewModel, i: Int = vm.profile): String =
    vm.profileNames.getOrNull(i) ?: stringResource(R.string.profile_default, i + 1)

@Composable
private fun ChannelRow(vm: AppViewModel, ch: Channel, list: List<Channel>, index: Int, active: Boolean, jumpTick: Int) {
    val key = "L${ch.id}"
    val fr = remember { FocusRequester() }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(active, jumpTick) {
        if (first[0]) { first[0] = false; return@LaunchedEffect }
        if (active && vm.lastFocus == key) runCatching { fr.requestFocus() }
    }
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val ver = vm.epgVersion
    LaunchedEffect(ch.id, vm.epgVersion) { vm.ensureEpg(ch) }
    val (now, _) = vm.epg.nowNext(ch.epgId)

    TvBox(
        onClick = { vm.lastFocus = key; vm.playLive(list, index) },
        onLongClick = { vm.toggleFav(key) },
        onFocus = { vm.lastFocus = key },
        focusRequester = fr,
        modifier = Modifier.fillMaxWidth(),
        focusScale = 1.015f,
    ) { f ->
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(ch.num.toString(), color = TextDim, fontSize = 14.sp, modifier = Modifier.width(38.dp))
            Box(
                Modifier.size(width = 112.dp, height = 64.dp).clip(RoundedCornerShape(8.dp)).background(Bg),
                contentAlignment = Alignment.Center,
            ) {
                if (ch.logo != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(ctx).data(ch.logo).size(336, 192).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp),
                    )
                } else {
                    Text(
                        ch.name.take(3).uppercase(), color = TextDim, fontSize = 20.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1,
                    )
                }
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(ch.name, color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (now != null) {
                    Text(
                        "${fmtTime(now.start)}-${fmtTime(now.stop)}  ${now.title}",
                        color = if (f) TextMain else TextDim,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val frac = ((System.currentTimeMillis() - now.start).toFloat() / (now.stop - now.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                    Box(Modifier.padding(top = 3.dp).fillMaxWidth().height(2.dp).background(Bg)) {
                        Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(Accent))
                    }
                }
            }
            if ("L${ch.id}" in vm.favs) Text("★", color = Gold, fontSize = 16.sp, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

// ---------- Film / Serie ----------

@Composable
private fun MovieTab(vm: AppViewModel, active: Boolean) {
    val st = vm.vod
    when (st.status) {
        Status.Idle, Status.Loading -> Loading()
        Status.Error -> ErrorBox(st.error) { vm.ensureLoaded(2) }
        Status.Ready -> PosterSection(
            vm, st, active, "M", vm.vodCat, { vm.vodCat = it },
            id = { it.id }, name = { it.name }, image = { it.poster }, catId = { it.catId },
            onOpen = { vm.push(Screen.MovieDetail(it)) },
        )
    }
}

@Composable
private fun SeriesTab(vm: AppViewModel, active: Boolean) {
    val st = vm.series
    when (st.status) {
        Status.Idle, Status.Loading -> Loading()
        Status.Error -> ErrorBox(st.error) { vm.ensureLoaded(3) }
        Status.Ready -> PosterSection(
            vm, st, active, "S", vm.seriesCat, { vm.seriesCat = it },
            id = { it.id }, name = { it.name }, image = { it.cover }, catId = { it.catId },
            onOpen = { vm.push(Screen.SeriesDetail(it)) },
        )
    }
}

@Composable
private fun <T> PosterSection(
    vm: AppViewModel,
    st: ListState<T>,
    active: Boolean,
    prefix: String,
    selCat: String,
    setCat: (String) -> Unit,
    id: (T) -> Int,
    name: (T) -> String,
    image: (T) -> String?,
    catId: (T) -> String,
    onOpen: (T) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val statCtx = LocalContext.current
    LaunchedEffect(query.isNotBlank()) { if (query.isNotBlank()) AppStats.event(statCtx, "search_used") }
    val favs = vm.favs
    val sStart = stringResource(R.string.cat_started)
    val sFav = stringResource(R.string.cat_favorites)
    val sAll = stringResource(R.string.cat_all)
    val entries = remember(st, sFav) {
        listOf("start" to sStart, "fav" to sFav, "*" to sAll) + st.cats.map { it.id to it.name }
    }
    // titoli già iniziati, dal più recente: i film per chiave, le serie tramite l'episodio in corso
    val watchTick = vm.watchTick
    val started = remember(vm.cont, watchTick, vm.profile) {
        // dallo storico (resta anche a visione finita); in coda i titoli iniziati con le versioni precedenti
        val hist = if (prefix == "M") vm.store.watchedMovies().filter { k -> vm.store.watch(k)?.let { it.done || it.pos >= 30_000 } == true }
        else vm.store.startedSeries().map { "S$it" }
        val old = vm.cont.filter { vm.store.resume(it.key) > 30_000 }.mapNotNull { c ->
            if (prefix == "M") c.key.takeIf { c.kind == "movie" } else "S${c.parent}".takeIf { c.kind == "series" && c.parent.isNotEmpty() }
        }
        (hist + old).distinct()
    }
    val shown = remember(st, selCat, query, favs, started) {
        val q = query.trim()
        if (q.isNotEmpty()) {
            st.items.filter { name(it).contains(q, true) }
        } else when (selCat) {
            "start" -> {
                val byKey = st.items.associateBy { "$prefix${id(it)}" }
                started.mapNotNull { byKey[it] }
            }
            "*" -> st.items
            "fav" -> st.items.filter { "$prefix${id(it)}" in favs }
            else -> st.byCat[selCat] ?: emptyList()
        }
    }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var jumpTick by remember { mutableIntStateOf(0) }

    // salto rapido: avanti/indietro veloce (o pagina su/giù) = 3 righe di locandine
    fun jump(delta: Int) {
        if (shown.isEmpty()) return
        val cur = shown.indexOfFirst { "$prefix${id(it)}" == vm.lastFocus }.coerceAtLeast(0)
        val target = (cur + delta).coerceIn(0, shown.lastIndex)
        vm.lastFocus = "$prefix${id(shown[target])}"
        scope.launch {
            gridState.scrollToItem(target)
            jumpTick++
        }
    }

    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.width(if (isCompact()) 150.dp else 200.dp)) {
            TvTextField(query, { query = it }, stringResource(R.string.search), Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            CategoryList(entries, selCat, onFocusCat = setCat, onPick = {
                setCat(it)
                query = ""
            }, onRight = {
                if (shown.isNotEmpty()) {
                    val idx = shown.indexOfFirst { "$prefix${id(it)}" == vm.lastFocus }.coerceAtLeast(0)
                    vm.lastFocus = "$prefix${id(shown[idx])}"
                    scope.launch {
                        if (gridState.layoutInfo.visibleItemsInfo.none { it.index == idx }) gridState.scrollToItem(idx)
                        jumpTick++
                    }
                }
            })
        }
        Box(
            Modifier.weight(1f).onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.MediaFastForward, Key.PageDown, Key.ChannelDown -> { jump(15); true }
                    Key.MediaRewind, Key.PageUp, Key.ChannelUp -> { jump(-15); true }
                    else -> false
                }
            },
        ) {
            if (shown.isEmpty()) {
                CenterMessage(
                    when {
                        query.isNotBlank() -> stringResource(R.string.empty_no_results)
                        selCat == "start" -> stringResource(R.string.empty_nothing_started)
                        selCat == "fav" -> stringResource(R.string.empty_no_fav_title)
                        else -> stringResource(R.string.empty_no_content)
                    },
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(if (isCompact()) 4 else 5),
                    state = gridState,
                    modifier = Modifier.noFocus().fillMaxSize(),
                    contentPadding = PaddingValues(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(shown, key = { id(it) }) { item ->
                        val key = "$prefix${id(item)}"
                        val fr = remember { FocusRequester() }
                        val first = remember { booleanArrayOf(true) }
                        LaunchedEffect(active, jumpTick) {
                            if (first[0]) { first[0] = false; return@LaunchedEffect }
                            if (active && vm.lastFocus == key) runCatching { fr.requestFocus() }
                        }
                        TvBox(
                            onClick = { vm.lastFocus = key; onOpen(item) },
                            onLongClick = { if (selCat == "start" && query.isBlank()) vm.forgetWatch(key) else vm.toggleFav(key) },
                            onFocus = { vm.lastFocus = key },
                            focusRequester = fr,
                        ) { f ->
                            Column {
                                Box {
                                    Poster(image(item), Modifier.fillMaxWidth())
                                    if (key in vm.favs) {
                                        Text("★", color = Gold, fontSize = 16.sp, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
                                    }
                                    // storico: ✓ visto, ▶ iniziato (film: barra con la parte vista)
                                    val w = remember(key, watchTick) { if (prefix == "M") vm.store.watch(key) else null }
                                    val begun = remember(key, watchTick) { prefix == "S" && vm.store.seriesLast(key.substring(1)) != null }
                                    val mark = when {
                                        w != null && w.pos >= 30_000 -> "▶"
                                        w?.done == true -> "✓"
                                        begun -> "▶"
                                        else -> null
                                    }
                                    if (mark != null) {
                                        Text(
                                            mark, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp).clip(RoundedCornerShape(6.dp))
                                                .background(Accent).padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    if (w != null && w.pos >= 30_000) DetailScreens.ProgressLine(w.frac, Modifier.align(Alignment.BottomStart).fillMaxWidth())
                                }
                                Text(
                                    name(item),
                                    color = if (f) TextMain else TextDim,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    minLines = 2,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------- Per te ----------

@Composable
private fun ForYouTab(vm: AppViewModel) {
    val byId = remember(vm.live) { vm.live.items.associateBy { it.id } }
    val recentCh = vm.recents.mapNotNull { byId[it] }
    val cont = vm.cont.filter { vm.store.resume(it.key) > 30_000 || vm.store.isNext(it.key) }
    val days = vm.account?.expiry?.let { (it - System.currentTimeMillis()) / 86_400_000L }
    val ctx = LocalContext.current

    Column(Modifier.fillMaxSize().noFocus().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (days != null && days <= 7) {
            Text(
                if (days < 0) stringResource(R.string.sub_expired) else if (days == 0L) stringResource(R.string.sub_today) else stringResource(R.string.sub_days, days.toInt()),
                color = Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        if (recentCh.isNotEmpty()) {
            Text(stringResource(R.string.home_recent_channels), color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            LazyRow(Modifier.noFocus(), horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
                itemsIndexed(recentCh, key = { _, c -> c.id }) { i, ch ->
                    TvBox(onClick = { vm.playLive(recentCh, i) }, modifier = Modifier.width(150.dp)) { f ->
                        Column {
                            Box(Modifier.fillMaxWidth().height(84.dp).background(Bg), contentAlignment = Alignment.Center) {
                                if (ch.logo != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(ctx).data(ch.logo).size(336, 192).build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().padding(8.dp),
                                    )
                                } else {
                                    Text(ch.name.take(3).uppercase(), color = TextDim, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                ch.name,
                                color = if (f) TextMain else TextDim,
                                fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
        if (cont.isNotEmpty()) {
            Text(stringResource(R.string.home_continue), color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            LazyRow(Modifier.noFocus(), horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 6.dp, horizontal = 4.dp)) {
                items(cont, key = { it.key }) { c ->
                    TvBox(
                        onClick = { vm.playContinue(c) },
                        onLongClick = { vm.dropContinue(c.key) },
                        modifier = Modifier.width(130.dp),
                    ) { f ->
                        Column {
                            val at = vm.store.resume(c.key)
                            val w = vm.store.watch(c.key)
                            Box {
                                Poster(c.poster, Modifier.fillMaxWidth())
                                if (at > 30_000 && w != null) DetailScreens.ProgressLine(w.frac, Modifier.align(Alignment.BottomStart).fillMaxWidth())
                            }
                            Text(
                                c.title,
                                color = if (f) TextMain else TextDim,
                                fontSize = 12.sp, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                            Text(
                                if (at > 30_000) stringResource(R.string.resume_from, (at / 60_000).toInt()) + (w?.takeIf { it.dur > 0 }?.let { "  ·  ${(it.frac * 100).toInt()}%" } ?: "")
                                else stringResource(R.string.next_episode),
                                color = Accent, fontSize = 11.sp,
                                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
                            )
                        }
                    }
                }
            }
            Text(stringResource(R.string.home_hint_remove), color = TextDim, fontSize = 11.sp)
        }
        if (cont.isEmpty() && recentCh.isEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.home_empty),
                color = TextDim, fontSize = 16.sp,
            )
        }
    }
}

// ---------- Guida TV a griglia ----------

private const val GUIDE_WINDOW = 3 * 3_600_000L
private const val HOUR = 3_600_000L

private fun floorHalfHour(t: Long) = t - t % (HOUR / 2)

@Composable
private fun GuideTab(vm: AppViewModel) {
    val st = vm.live
    val statCtx = LocalContext.current
    LaunchedEffect(Unit) { AppStats.event(statCtx, "epg_opened") }
    when (st.status) {
        Status.Idle, Status.Loading -> Loading()
        Status.Error -> ErrorBox(st.error) { vm.ensureLoaded(4) }
        Status.Ready -> GuideContent(vm, st)
    }
}

@Composable
private fun GuideContent(vm: AppViewModel, st: ListState<Channel>) {
    var start by remember { mutableLongStateOf(floorHalfHour(System.currentTimeMillis())) }
    val shown = remember(st, vm.liveCat, vm.favs, vm.recents) { channelsFor(vm, st) }
    val lFav = stringResource(R.string.cat_favorites)
    val lRec = stringResource(R.string.cat_recent)
    val lAll = stringResource(R.string.cat_all_channels)
    // le stesse liste di TV Live, a sinistra: la scelta vale per entrambe le schede
    val entries = remember(st, lFav) {
        listOf("fav" to lFav, "rec" to lRec, "*" to lAll) + st.cats.map { it.id to it.name }
    }
    val compact = isCompact()
    val nameW = if (compact) 120.dp else 170.dp
    val dayFmt = remember(compact) { SimpleDateFormat(if (compact) "d/M" else "EEE d MMM", Locale.getDefault()) }
    fun shift(h: Int) {
        val now = floorHalfHour(System.currentTimeMillis())
        start = (start + h * HOUR).coerceIn(now - 2 * HOUR, now + 24 * HOUR)
    }
    val ctx = LocalContext.current
    // canale di cui si stanno scegliendo i promemoria (pressione lunga / Menu sulla riga)
    var picked by remember { mutableStateOf<Pair<Int, FocusRequester>?>(null) }
    var remTick by remember { mutableIntStateOf(0) }
    val reminded = remember(remTick) { com.lumen.app.Reminders.all(ctx).map { it.key }.toSet() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // riga su cui portare il focus quando dalle liste si passa alla griglia
    var rowId by remember { mutableIntStateOf(-1) }
    var rowTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(vm.liveCat) { listState.scrollToItem(0) }
    fun toGrid() {
        if (shown.isEmpty()) return
        var idx = shown.indexOfFirst { it.id == rowId }
        scope.launch {
            if (idx < 0) {
                idx = 0
                listState.scrollToItem(0)
            } else if (listState.layoutInfo.visibleItemsInfo.none { it.index == idx }) {
                listState.scrollToItem(idx)
            }
            rowId = shown[idx].id
            rowTick++
        }
    }

    Box(Modifier.fillMaxSize()) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Column(Modifier.width(if (compact) 130.dp else 180.dp)) {
        CategoryList(entries, vm.liveCat, onFocusCat = { vm.liveCat = it }, onPick = { vm.liveCat = it; toGrid() }, onRight = { toGrid() })
    }
    Column(
        Modifier.weight(1f).fillMaxHeight().onPreviewKeyEvent { ev ->
            if (ev.type != KeyEventType.KeyDown || picked != null) return@onPreviewKeyEvent false
            when (ev.key) {
                Key.DirectionRight -> { shift(1); true }
                // ◀ torna indietro fino all'ora attuale, poi passa all'elenco delle liste
                Key.DirectionLeft -> if (start > floorHalfHour(System.currentTimeMillis())) { shift(-1); true } else false
                else -> false
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // « » per il touch: col telecomando bastano ◀ ▶
            Row(Modifier.width(nameW + 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button("«", { shift(-1) }, small = true)
                Button("»", { shift(1) }, small = true)
                Text(
                    dayFmt.format(Date(start)),
                    color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Row(Modifier.weight(1f)) {
                for (i in 0 until 6) {
                    Text(fmtTime(start + i * HOUR / 2), color = TextDim, fontSize = 12.sp, modifier = Modifier.weight(1f))
                }
            }
        }
        Text(
            stringResource(R.string.guide_nav_hint) + "    " + stringResource(R.string.guide_hint_rem),
            color = TextDim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 4.dp),
        )
        if (shown.isEmpty()) {
            CenterMessage(stringResource(R.string.guide_no_channels))
        } else {
            LazyColumn(
                Modifier.noFocus().fillMaxWidth().weight(1f), state = listState,
                verticalArrangement = Arrangement.spacedBy(3.dp), contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                itemsIndexed(shown, key = { _, c -> c.id }) { i, ch ->
                    GuideRow(vm, ch, shown, i, start, reminded, nameW, rowId, rowTick, onFocus = { rowId = ch.id }) { fr -> picked = ch.id to fr }
                }
            }
            GuideInfo(vm, shown.firstOrNull { it.id == rowId }, start)
        }
    }
    }
    val p = picked
    val pi = p?.let { (id, _) -> shown.indexOfFirst { it.id == id } } ?: -1
    if (p != null && pi >= 0) {
        ReminderPicker(vm, shown, pi, reminded, onToggle = { remTick++ }) {
            picked = null
            runCatching { p.second.requestFocus() }
        }
    }
    }
}

/** Sotto la griglia: titolo, orario e descrizione del programma sul canale selezionato (quello in onda, o il primo dell'intervallo). */
@Composable
private fun GuideInfo(vm: AppViewModel, ch: Channel?, start: Long) {
    @Suppress("UNUSED_VARIABLE") val ver = vm.epgVersion
    val pr = remember(vm.epgVersion, ch?.epgId, start) {
        if (ch == null) null else {
            val t = maxOf(start, System.currentTimeMillis())
            vm.epg.between(ch.epgId, t, t + 1).firstOrNull() ?: vm.epg.between(ch.epgId, start, start + GUIDE_WINDOW).firstOrNull()
        }
    }
    Column(
        Modifier.fillMaxWidth().height(if (isCompact()) 56.dp else 70.dp).clip(RoundedCornerShape(10.dp)).background(Surface).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        if (pr == null) {
            Text(stringResource(R.string.guide_pick_hint), color = TextDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else {
            Text(
                "${fmtTime(pr.start)}-${fmtTime(pr.stop)}  ${pr.title}",
                color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                pr.desc.ifBlank { stringResource(R.string.guide_no_desc) },
                color = TextDim, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Programmi in arrivo di un canale: OK su uno futuro attiva/toglie il promemoria, su quello in corso lo guarda. */
@Composable
private fun ReminderPicker(vm: AppViewModel, list: List<Channel>, index: Int, reminded: Set<String>, onToggle: () -> Unit, onClose: () -> Unit) {
    val ch = list[index]
    val ctx = LocalContext.current
    LaunchedEffect(ch.id) { vm.ensureEpg(ch) }
    val progs = remember(vm.epgVersion, ch.epgId) { vm.epg.upcoming(ch.epgId, 30).distinctBy { it.start } } // guide con programmi doppi: chiavi uniche
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    androidx.activity.compose.BackHandler { onClose() }
    val now = System.currentTimeMillis()
    val dayFmt = remember { SimpleDateFormat("EEE d", Locale.getDefault()) }
    var sel by remember(progs) { mutableStateOf(progs.firstOrNull()) }
    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xCC000000)), contentAlignment = Alignment.Center) {
        Row(
            // il focus resta nel riquadro finché non si chiude
            Modifier.fillMaxWidth(0.94f).widthIn(max = 1000.dp).fillMaxHeight(0.95f).focusProperties { exit = { FocusRequester.Cancel } }.focusGroup()
                .clip(RoundedCornerShape(16.dp)).background(Surface).padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        Column(Modifier.weight(1.5f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${ch.num}  ${ch.name}", color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.rem_hint), color = TextDim, fontSize = 12.sp)
            Button(stringResource(R.string.rem_watch_now), { onClose(); vm.playLive(list, index) }, small = true, fr = fr)
            if (progs.isEmpty()) Text(stringResource(R.string.rem_none), color = TextDim, fontSize = 14.sp)
            LazyColumn(Modifier.noFocus().fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(progs, key = { it.start }) { pr ->
                    val key = "${ch.id}@${pr.start}"
                    val on = key in reminded
                    val running = pr.start <= now
                    TvBox(
                        onClick = {
                            if (running) {
                                onClose()
                                vm.playLive(list, index)
                            } else {
                                val active = com.lumen.app.Reminders.toggle(ctx, com.lumen.app.Reminder(ch.id, ch.name, pr.title, pr.start))
                                if (active) com.lumen.app.Reminders.askPermission(ctx)
                                onToggle()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        selected = on,
                        focusScale = 1.01f,
                        onFocus = { sel = pr },
                    ) { f ->
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                (if (running) "▶ " else "") + "${dayFmt.format(Date(pr.start))}  ${fmtTime(pr.start)}-${fmtTime(pr.stop)}",
                                color = if (running) Accent else TextDim, fontSize = 13.sp, modifier = Modifier.width(170.dp),
                            )
                            Text(pr.title, color = if (f || on) TextMain else TextDim, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (on) Text("🔔", fontSize = 16.sp, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        }
        // descrizione completa del programma selezionato; ▶ entra nel testo, ▲ ▼ lo scorrono, ◀ torna all'elenco
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val pr = sel
            if (pr != null) {
                Text(pr.title, color = TextMain, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text("${dayFmt.format(Date(pr.start))}  ${fmtTime(pr.start)}-${fmtTime(pr.stop)}", color = Accent, fontSize = 13.sp)
                DpadScroll(Modifier.weight(1f).fillMaxWidth()) {
                    Text(pr.desc.ifBlank { stringResource(R.string.guide_no_desc) }, color = TextMain, fontSize = 14.sp)
                }
            }
        }
    }
    }
}

@Composable
private fun GuideRow(
    vm: AppViewModel, ch: Channel, list: List<Channel>, index: Int, start: Long, reminded: Set<String>,
    nameW: androidx.compose.ui.unit.Dp, focusId: Int, focusTick: Int, onFocus: () -> Unit, onPick: (FocusRequester) -> Unit,
) {
    val fr = remember { FocusRequester() }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(focusTick) {
        if (first[0]) { first[0] = false; return@LaunchedEffect }
        if (focusId == ch.id) runCatching { fr.requestFocus() }
    }
    @Suppress("UNUSED_VARIABLE") val ver = vm.epgVersion
    val end = start + GUIDE_WINDOW
    LaunchedEffect(ch.id, vm.epgVersion) { vm.ensureEpg(ch) }
    val progs = remember(vm.epgVersion, ch.epgId, start) { vm.epg.between(ch.epgId, start, end) }
    val now = System.currentTimeMillis()

    TvBox(
        onClick = { vm.playLive(list, index) },
        onLongClick = { onPick(fr) },
        onFocus = onFocus,
        focusRequester = fr,
        modifier = Modifier.fillMaxWidth(),
        focusScale = 1.01f,
    ) { f ->
        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${ch.num}  ${ch.name}",
                color = if (f) TextMain else TextDim, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(nameW),
            )
            BoxWithConstraints(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(6.dp))) {
                val w = maxWidth
                if (progs.isEmpty()) {
                    Text(stringResource(R.string.guide_unavailable), color = TextDim, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp))
                } else {
                    Row(Modifier.fillMaxSize()) {
                        var cursor = start
                        for (p in progs) {
                            val s = maxOf(p.start, start)
                            val e = minOf(p.stop, end)
                            if (e <= s) continue
                            if (s > cursor) Spacer(Modifier.width(w * ((s - cursor).toFloat() / GUIDE_WINDOW)))
                            Box(
                                Modifier
                                    .width(w * ((e - s).toFloat() / GUIDE_WINDOW))
                                    .fillMaxHeight()
                                    .padding(end = 2.dp)
                                    .background(if (p.start <= now && p.stop > now) SurfaceSel else Bg),
                            ) {
                                Text(
                                    (if ("${ch.id}@${p.start}" in reminded) "🔔 " else "") + p.title, color = if (f) TextMain else TextDim, fontSize = 12.sp,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                            cursor = e
                        }
                    }
                }
            }
        }
    }
}

// ---------- Impostazioni ----------

private val SCALE_NAMES = listOf(R.string.scale_normal, R.string.scale_large, R.string.scale_xlarge)

@Composable
private fun SectionTitle(id: Int) {
    Text(stringResource(id).uppercase(), color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
}

/** Pulsante delle impostazioni: testo medio su una o due righe, alto quanto il vicino. */
@Composable
private fun SetButton(text: String, modifier: Modifier = Modifier, primary: Boolean = false, fr: FocusRequester? = null, onClick: () -> Unit) {
    TvBox(onClick = onClick, modifier = modifier, focusRequester = fr, selected = primary, focusScale = 1.02f) { f ->
        Text(
            text,
            color = if (f || primary) Color.White else TextMain,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun SettingsTab(vm: AppViewModel) {
    val acc = vm.account
    val dateFmt = remember { java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT) }
    val ctx = LocalContext.current
    var folderDlg by remember { mutableStateOf(false) }
    val folderFr = remember { FocusRequester() }
    var nameDlg by remember { mutableStateOf(false) }
    val renameFr = remember { FocusRequester() }
    Box(Modifier.fillMaxSize()) {
    val compact = isCompact()
    val yesNo = { b: Boolean -> if (b) R.string.yes else R.string.no }
    Row(Modifier.fillMaxSize().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 20.dp)) {
        // scheda dell'account: resta sempre visibile a sinistra
        Column(
            Modifier.width(if (compact) 210.dp else 290.dp).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(Surface)
                .noFocus().verticalScroll(rememberScrollState()).padding(if (compact) 12.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            SectionTitle(R.string.set_account)
            Text("👤 " + profileLabel(vm), color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(R.string.set_server, vm.server), color = TextDim, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (acc != null) {
                Text(stringResource(R.string.set_user, acc.username), color = TextDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.set_status, acc.status), color = TextDim, fontSize = 13.sp)
                Text(
                    stringResource(R.string.set_expiry, acc.expiry?.let { dateFmt.format(Date(it)) } ?: stringResource(R.string.set_unlimited)),
                    color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
                Text(stringResource(R.string.set_connections, acc.activeConnections, acc.maxConnections), color = TextDim, fontSize = 13.sp)
            } else {
                Text(stringResource(R.string.set_offline), color = Gold, fontSize = 13.sp)
            }
            SetButton(stringResource(R.string.set_logout), Modifier.fillMaxWidth().padding(top = 6.dp)) { vm.logout() }
            Text(stringResource(R.string.set_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), color = TextDim, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        }
        // impostazioni raggruppate per argomento: su schermi bassi la colonna scorre
        Column(
            Modifier.weight(1f).fillMaxHeight().noFocus().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            val gap = Arrangement.spacedBy(10.dp)
            val pair = Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min)
            val w = Modifier.weight(1f).fillMaxHeight()
            SectionTitle(R.string.sec_profile)
            Row(pair, horizontalArrangement = gap) {
                SetButton(stringResource(R.string.set_profile, profileLabel(vm)), w) { vm.switchProfile() }
                SetButton(stringResource(R.string.profile_rename), w, fr = renameFr) { nameDlg = true }
            }
            Text(stringResource(R.string.set_profile_note), color = TextDim, fontSize = 11.sp)
            SectionTitle(R.string.sec_view)
            Row(pair, horizontalArrangement = gap) {
                SetButton(stringResource(R.string.set_text, stringResource(SCALE_NAMES[vm.textScale])), w) { vm.cycleTextScale() }
                SetButton(stringResource(R.string.set_autostart, stringResource(yesNo(vm.autoStart))), w) { vm.toggleAutoStart() }
            }
            SectionTitle(R.string.sec_lists)
            Row(pair, horizontalArrangement = gap) {
                SetButton(stringResource(R.string.set_refresh), w) { vm.refreshAll() }
                SetButton(stringResource(R.string.set_pubguide, stringResource(yesNo(vm.publicEpg))), w) { vm.togglePublicEpg() }
            }
            SectionTitle(R.string.rec_title)
            Row(pair, horizontalArrangement = gap) {
                SetButton(stringResource(R.string.rec_title), w) { vm.push(Screen.Recordings) }
                // rilegge l'etichetta quando il dialogo si chiude
                val folderLabel = remember(folderDlg) { com.lumen.app.Recorder.label(ctx) }
                SetButton(stringResource(R.string.rec_folder_btn, folderLabel), w, fr = folderFr) { folderDlg = true }
            }
            SectionTitle(R.string.sec_app)
            Row(pair, horizontalArrangement = gap) {
                SetButton(
                    vm.newVersion?.let { stringResource(R.string.upd_available_btn, it.version) } ?: stringResource(R.string.upd_check_btn),
                    w, primary = vm.newVersion != null,
                ) { if (vm.newVersion != null) vm.installUpdate() else vm.checkAppUpdate(true) }
                SetButton(stringResource(R.string.set_help), w) { vm.push(Screen.Help) }
            }
            vm.updateStatus?.let { Text(it, color = Gold, fontSize = 13.sp) }
        }
    }
    if (folderDlg) RecFolderDialog {
        folderDlg = false
        runCatching { folderFr.requestFocus() }
    }
    if (nameDlg) {
        var name by remember { mutableStateOf(vm.profileNames.getOrNull(vm.profile) ?: "") }
        val fieldFr = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { fieldFr.requestFocus() } }
        val close = {
            nameDlg = false
            runCatching { renameFr.requestFocus() }
            Unit
        }
        val save = {
            vm.renameProfile(name)
            close()
        }
        androidx.activity.compose.BackHandler { close() }
        ModalBox {
            Text(stringResource(R.string.profile_name_title), color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            TvTextField(
                name, { name = it.take(24) }, stringResource(R.string.profile_default, vm.profile + 1),
                Modifier.fillMaxWidth(), onImeAction = save, focusRequester = fieldFr,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(stringResource(R.string.btn_save), onClick = save, strong = true, modifier = Modifier.width(180.dp))
                Button(stringResource(R.string.btn_cancel), onClick = close, strong = true, modifier = Modifier.width(180.dp))
            }
        }
    }
    }
}

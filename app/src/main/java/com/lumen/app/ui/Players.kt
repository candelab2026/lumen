@file:OptIn(UnstableApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.lumen.app.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.launch
import com.lumen.app.Status
import com.lumen.app.data.Channel
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.datasource.HttpDataSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.lumen.app.data.AccountInfo
import com.lumen.app.AppStats
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.lumen.app.AppViewModel
import androidx.compose.ui.res.stringResource
import com.lumen.app.R
import com.lumen.app.Config
import com.lumen.app.Screen
import com.lumen.app.data.Programme
import kotlinx.coroutines.delay

@Composable
private fun rememberPlayer(tap: com.lumen.app.RecTap? = null): ExoPlayer {
    val ctx = LocalContext.current
    val player = remember {
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(Config.USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(10_000)
        // DefaultDataSource legge anche i file locali (registrazioni); col tap i byte letti finiscono anche su file
        val net = androidx.media3.datasource.DefaultDataSource.Factory(ctx, http)
        // gli indirizzi lumen-ts:// sono il file della differita (pausa della diretta)
        val base = androidx.media3.datasource.DataSource.Factory { com.lumen.app.RoutingDataSource(net) }
        val factory: androidx.media3.datasource.DataSource.Factory = if (tap == null) base else androidx.media3.datasource.DataSource.Factory {
            androidx.media3.datasource.TeeDataSource(base.createDataSource(), com.lumen.app.TapSink(tap))
        }
        ExoPlayer.Builder(ctx)
            .setMediaSourceFactory(DefaultMediaSourceFactory(factory))
            .setLoadControl(DefaultLoadControl.Builder().setBufferDurationsMs(30_000, 60_000, 2_500, 5_000).build())
            .build()
    }
    val activity = ctx as? ComponentActivity
    DisposableEffect(player) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_STOP) player.pause()
            if (e == Lifecycle.Event.ON_START) player.play()
        }
        activity?.lifecycle?.addObserver(obs)
        onDispose {
            activity?.lifecycle?.removeObserver(obs)
            player.release()
        }
    }
    return player
}

@Composable
private fun VideoSurface(player: ExoPlayer, modifier: Modifier = Modifier.fillMaxSize()) {
    AndroidView(
        factory = { c ->
            PlayerView(c).apply {
                useController = false
                this.player = player
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                setKeepContentOnPlayerReset(true)
                isFocusable = false
                descendantFocusability = android.view.ViewGroup.FOCUS_BLOCK_DESCENDANTS
            }
        },
        modifier = modifier.focusProperties { canFocus = false },
    )
}

private val DIGITS = mapOf(
    Key.Zero to 0, Key.One to 1, Key.Two to 2, Key.Three to 3, Key.Four to 4,
    Key.Five to 5, Key.Six to 6, Key.Seven to 7, Key.Eight to 8, Key.Nine to 9,
    Key.NumPad0 to 0, Key.NumPad1 to 1, Key.NumPad2 to 2, Key.NumPad3 to 3, Key.NumPad4 to 4,
    Key.NumPad5 to 5, Key.NumPad6 to 6, Key.NumPad7 to 7, Key.NumPad8 to 8, Key.NumPad9 to 9,
)

private val BottomShade = Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000)))

/** Messaggio comprensibile al posto del codice di errore di ExoPlayer. */
private fun playbackErrorText(ctx: android.content.Context, e: PlaybackException, acc: AccountInfo?): String {
    val code = generateSequence<Throwable>(e) { it.cause }
        .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
        .firstOrNull()?.responseCode
    return when {
        code == 401 || code == 403 ->
            ctx.getString(R.string.err_denied, acc?.let { ctx.getString(R.string.err_denied_conn, it.activeConnections, it.maxConnections) } ?: "")
        code == 404 -> ctx.getString(R.string.err_404)
        e.errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED ||
            e.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
            e.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
            e.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ->
            ctx.getString(R.string.err_malformed)
        code != null && code >= 500 -> ctx.getString(R.string.err_server, code)
        e.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
            e.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
            ctx.getString(R.string.err_network)
        else -> ctx.getString(R.string.err_generic, e.errorCodeName)
    }
}

private fun nextSleep(min: Int) = when (min) { 0 -> 30; 30 -> 60; 60 -> 90; else -> 0 }

/** Allo scadere del timer la riproduzione si ferma e si torna alla schermata precedente. */
@Composable
private fun SleepTimer(minutes: Int, player: ExoPlayer, onFire: () -> Unit) {
    LaunchedEffect(minutes) {
        if (minutes > 0) {
            delay(minutes * 60_000L)
            player.pause()
            onFire()
        }
    }
}

@Composable
private fun OptionRow(text: String, onClick: () -> Unit, fr: FocusRequester? = null) {
    TvBox(onClick = onClick, focusRequester = fr, modifier = Modifier.fillMaxWidth(), focusScale = 1.01f) { f ->
        Text(
            text, color = if (f) TextMain else TextDim, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        )
    }
}

/** Pannello laterale: timer di spegnimento, azioni del contesto, tracce audio e sottotitoli. */
@Composable
private fun OptionsPanel(
    player: ExoPlayer,
    sleepMin: Int,
    onSleep: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    var tick by remember { mutableIntStateOf(0) }
    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                tick++
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l) }
    }
    val resCtx = LocalContext.current
    val firstFr = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFr.requestFocus() } }

    @Suppress("UNUSED_VARIABLE") val t = tick
    val groups = player.currentTracks.groups
    val audio = groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    val text = groups.filter { it.type == C.TRACK_TYPE_TEXT }
    val textOff = C.TRACK_TYPE_TEXT in player.trackSelectionParameters.disabledTrackTypes

    fun label(g: Tracks.Group, i: Int, n: Int): String {
        val f = g.getTrackFormat(i)
        val lang = f.language?.let { java.util.Locale.forLanguageTag(it).displayLanguage.takeIf { d -> d.isNotBlank() } }
        return f.label ?: lang ?: resCtx.getString(R.string.track_n, n)
    }

    fun select(g: Tracks.Group, i: Int) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(g.type, false)
            .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i))
            .build()
        tick++
    }

    Column(
        modifier.width(420.dp).fillMaxHeight().background(Color(0xEE0B0F1A)).padding(16.dp).noFocus().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(R.string.options), color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        OptionRow(stringResource(R.string.sleep_timer, if (sleepMin == 0) stringResource(R.string.sleep_off) else stringResource(R.string.sleep_min, sleepMin)), onSleep, firstFr)
        actions()

        Text(stringResource(R.string.audio), color = Accent, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        var n = 0
        if (audio.isEmpty()) Text(stringResource(R.string.no_audio), color = TextDim, fontSize = 13.sp)
        audio.forEach { g ->
            for (i in 0 until g.length) {
                n++
                OptionRow(label(g, i, n) + if (g.isTrackSelected(i)) "   ✓" else "", { select(g, i) })
            }
        }

        Text(stringResource(R.string.subtitles), color = Accent, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        if (text.isEmpty()) {
            Text(stringResource(R.string.no_subs), color = TextDim, fontSize = 13.sp)
        } else {
            OptionRow(stringResource(R.string.subs_off) + if (textOff || text.none { it.isSelected }) "   ✓" else "", {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
                tick++
            })
            var m = 0
            text.forEach { g ->
                for (i in 0 until g.length) {
                    m++
                    OptionRow(label(g, i, m) + if (!textOff && g.isTrackSelected(i)) "   ✓" else "", { select(g, i) })
                }
            }
        }
        Text(stringResource(R.string.back_close), color = TextDim, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

// ====================== LIVE ======================

@Composable
fun LivePlayerScreen(vm: AppViewModel, req: Screen.PlayLive) {
    val tap = remember { com.lumen.app.RecTap() }
    val player = rememberPlayer(tap)
    val ctx = LocalContext.current
    var channels by remember { mutableStateOf(req.channels) }
    var index by remember { mutableIntStateOf(req.index.coerceIn(0, channels.lastIndex)) }
    val ch = channels[index]
    var ext by remember(ch.id) { mutableStateOf("m3u8") }
    var retry by remember { mutableIntStateOf(0) }
    var buffering by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var overlay by remember { mutableStateOf(true) }
    var overlayTick by remember { mutableIntStateOf(0) }
    var panel by remember { mutableIntStateOf(0) } // 0 nessuno, 1 canali, 2 guida
    var typed by remember { mutableStateOf("") }
    var prevIndex by remember { mutableIntStateOf(-1) }
    var sleepMin by remember { mutableIntStateOf(0) }
    val fr = remember { FocusRequester() }
    // barra dei comandi in basso: col telecomando ci si entra con ◀ ▶ OK e ci si muove tra i pulsanti
    val barFr = remember { FocusRequester() }
    var barFocused by remember { mutableStateOf(false) }
    val compact = isCompact()
    Immersive()

    fun goTo(i: Int) {
        if (i != index && i in channels.indices) {
            prevIndex = index
            index = i
        }
    }
    // scelta dal pannello: l'elenco può essere un'altra lista (categoria, preferiti, recenti); la differita/precedente non vale più
    fun pick(list: List<Channel>, i: Int) {
        if (list !== channels) {
            channels = list
            prevIndex = -1
            index = i
        } else goTo(i)
    }

    // ---------- registrazione ----------
    var recName by remember { mutableStateOf<String?>(null) }
    var recStart by remember { mutableLongStateOf(0L) }
    var recStopAt by remember { mutableLongStateOf(0L) }
    var recNotice by remember { mutableStateOf<String?>(null) }
    var recClock by remember { mutableLongStateOf(0L) }
    val recFile = remember { arrayOfNulls<java.io.File>(1) }

    fun stopRec(msg: String? = null) {
        val n = recName ?: return
        tap.stop()
        recFile[0]?.let { com.lumen.app.Recorder.finish(ctx, it) }
        recFile[0] = null
        recName = null
        recStopAt = 0L
        recNotice = msg ?: ctx.getString(R.string.rec_saved, n)
    }

    fun startRec(title: String?, progStop: Long?) {
        if (recName != null) return
        val name = com.lumen.app.Recorder.baseName(channels[index].name, title)
        val file = com.lumen.app.Recorder.begin(ctx, name)
        val out = try { file.outputStream() } catch (e: Exception) { null }
        if (out == null) {
            recNotice = ctx.getString(R.string.rec_open_failed)
            return
        }
        com.lumen.app.Recorder.askPermission(ctx)
        tap.start(out)
        recFile[0] = file
        recName = name
        recStart = System.currentTimeMillis()
        // si ferma da sola 2 minuti dopo la fine del programma (se la guida lo conosce)
        recStopAt = progStop?.plus(120_000L) ?: 0L
        AppStats.event(ctx, "record_started")
    }
    // uscendo dal player la registrazione si chiude e parte la conversione
    DisposableEffect(Unit) {
        onDispose {
            tap.stop()
            recFile[0]?.let { com.lumen.app.Recorder.finish(ctx, it) }
            recFile[0] = null
        }
    }
    LaunchedEffect(recName) {
        while (recName != null) {
            recClock = System.currentTimeMillis()
            tap.error?.let { stopRec(ctx.getString(R.string.rec_failed, it)) }
            if (recStopAt in 1..recClock) stopRec()
            delay(1_000)
        }
    }
    LaunchedEffect(recNotice) {
        if (recNotice != null) {
            delay(5_000)
            recNotice = null
        }
    }

    fun zapNext() = goTo((index + 1) % channels.size)
    fun zapPrev() = goTo((index - 1 + channels.size) % channels.size)
    fun toPrevious() { if (prevIndex >= 0) goTo(prevIndex) }
    SleepTimer(sleepMin, player) { vm.back() }

    // ---------- pausa della diretta: 0 in diretta, 1 in pausa (si scarica su file), 2 in differita ----------
    var tsMode by remember { mutableIntStateOf(0) }
    var shift by remember { mutableStateOf<com.lumen.app.Timeshift?>(null) }
    var delayMs by remember { mutableLongStateOf(0L) }
    var pauseStart by remember { mutableLongStateOf(0L) }
    var shiftClock by remember { mutableLongStateOf(0L) }

    fun endShift() {
        shift?.close()
        shift = null
        tsMode = 0
        delayMs = 0L
    }

    // tornando in diretta il server può contare ancora per un attimo la connessione della differita
    var fromShift by remember { mutableStateOf(false) }

    fun goLive() {
        if (tsMode == 0) return
        endShift()
        fromShift = true
        retry++
    }

    fun pauseLive() {
        val now = System.currentTimeMillis()
        when (tsMode) {
            0 -> {
                val dir = ctx.externalCacheDir ?: ctx.cacheDir
                val t = com.lumen.app.Timeshift(java.io.File(dir, "timeshift.ts"))
                // il player chiude la sua connessione: da qui in poi il canale arriva solo nel file
                player.stop()
                t.start(vm.repo.liveUrl(channels[index], "ts"), Config.USER_AGENT)
                shift = t
                delayMs = 0L
                tsMode = 1
                pauseStart = now
            }
            2 -> {
                player.playWhenReady = false
                tsMode = 1
                pauseStart = now
            }
        }
    }

    fun resumeLive() {
        if (tsMode != 1) return
        val t = shift ?: return goLive()
        delayMs += System.currentTimeMillis() - pauseStart
        if (player.currentMediaItem?.localConfiguration?.uri?.scheme != com.lumen.app.Timeshift.SCHEME) {
            player.setMediaItem(MediaItem.Builder().setUri(t.uri).setMimeType(androidx.media3.common.MimeTypes.VIDEO_MP2T).build())
            player.prepare()
        }
        player.playWhenReady = true
        tsMode = 2
    }

    fun togglePause() = if (tsMode == 1) resumeLive() else pauseLive()

    DisposableEffect(Unit) { onDispose { shift?.close() } }
    LaunchedEffect(shift) {
        val t = shift ?: return@LaunchedEffect
        while (true) {
            shiftClock = System.currentTimeMillis()
            // il server non dà il flusso .ts (solo HLS) o ha rifiutato la connessione: si torna in diretta
            if (t.done && t.written == 0L) {
                recNotice = ctx.getString(R.string.ts_failed)
                goLive()
                break
            }
            delay(500)
        }
    }

    // cambiando canale la registrazione in corso si chiude (il file conterrebbe un altro programma)
    LaunchedEffect(ch.id) {
        if (recName != null) stopRec()
        if (shift != null) endShift()
    }
    LaunchedEffect(ch.id, ext, retry) {
        error = null
        buffering = true
        // chiude subito la connessione del canale precedente: molti server contano le connessioni attive
        player.stop()
        player.clearMediaItems()
        delay(if (fromShift) 1_500 else 600) // evita di martellare il server quando si fa zapping veloce
        fromShift = false
        player.setMediaItem(
            MediaItem.Builder()
                .setUri(vm.repo.liveUrl(ch, ext))
                .setMimeType(if (ext == "m3u8") androidx.media3.common.MimeTypes.APPLICATION_M3U8 else androidx.media3.common.MimeTypes.VIDEO_MP2T)
                .build(),
        )
        player.prepare()
        player.playWhenReady = true
        vm.noteWatched(ch.id)
    }
    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING || state == Player.STATE_IDLE
                // differita finita (file non più alimentato): si torna in diretta
                if (state == Player.STATE_ENDED && tsMode == 2) goLive()
            }

            override fun onPlayerError(e: PlaybackException) {
                if (tsMode != 0) {
                    goLive()
                    return
                }
                if (ext == "m3u8") ext = "ts" else {
                    error = playbackErrorText(ctx, e, vm.account)
                    AppStats.event(ctx, "player_error")
                }
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l) }
    }
    var failures by remember(ch.id) { mutableIntStateOf(0) }
    LaunchedEffect(error) {
        if (error != null) {
            // i primi errori dopo uno zapping sono spesso transitori (connessione precedente ancora aperta): riprova presto
            failures++
            delay(if (failures <= 3) 2_000L else 8_000L)
            ext = "m3u8"
            retry++
        }
    }
    // flusso fermo senza errore (connessione congelata, playlist che non avanza): dopo 10 s di attesa si riparte dallo stesso canale
    LaunchedEffect(buffering, ch.id, retry, tsMode, error) {
        if (buffering && tsMode == 0 && error == null) {
            delay(10_000)
            retry++
        }
    }
    LaunchedEffect(overlayTick) {
        overlay = true
        delay(if (barFocused) 10_000 else 5_000)
        overlay = false
    }
    // barra nascosta: il focus torna al video (altrimenti resterebbe su un pulsante sparito)
    LaunchedEffect(overlay) {
        if (!overlay) {
            barFocused = false
            if (panel == 0) runCatching { fr.requestFocus() }
        }
    }
    LaunchedEffect(typed) {
        if (typed.isNotEmpty()) {
            delay(1_500)
            val n = typed.toIntOrNull()
            val i = channels.indexOfFirst { it.num == n }
            if (i >= 0) goTo(i)
            typed = ""
            overlayTick++
        }
    }
    LaunchedEffect(panel) {
        barFocused = false
        if (panel == 0) runCatching { fr.requestFocus() }
    }
    // Indietro a schermo intero: il video si riduce in alto a destra (stessa connessione) e si sceglie un altro canale; un secondo Indietro esce
    var fromBack by remember { mutableStateOf(false) }
    LaunchedEffect(panel) { if (panel == 0) fromBack = false }
    BackHandler(enabled = panel == 0) { panel = 1; fromBack = true }
    BackHandler(enabled = panel != 0) { if (panel == 1 && fromBack) vm.back() else panel = 0 }
    BackHandler(enabled = panel == 0 && barFocused) { overlay = false }

    // EPG: dal file XMLTV, altrimenti quella breve del singolo canale
    @Suppress("UNUSED_VARIABLE") val ver = vm.epgVersion
    var fallback by remember(ch.id) { mutableStateOf<List<Programme>>(emptyList()) }
    LaunchedEffect(ch.id, vm.epgVersion) {
        if (!vm.epg.has(ch.epgId)) {
            fallback = try { vm.repo.shortEpg(ch.id, 10) } catch (e: Exception) { emptyList() }
        }
    }
    val t = System.currentTimeMillis()
    val (xNow, xNext) = vm.epg.nowNext(ch.epgId, t)
    val now = xNow ?: fallback.firstOrNull { it.start <= t && it.stop > t }
    val next = xNext ?: fallback.firstOrNull { it.start >= (now?.stop ?: t) }
    val upcoming = vm.epg.upcoming(ch.epgId, 30, t).ifEmpty { fallback.filter { it.stop > t } }.distinctBy { it.start } // guide con programmi doppi: chiavi uniche

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onKeyEvent { ev ->
                if (panel != 0) return@onKeyEvent false
                val down = ev.type == KeyEventType.KeyDown
                val first = ev.nativeKeyEvent.repeatCount == 0
                val nav = ev.key == Key.DirectionLeft || ev.key == Key.DirectionRight ||
                    ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter
                if (barFocused) {
                    // nella barra: ◀ ▶ spostano tra i pulsanti, OK preme; ▲ ▼ non cambiano canale
                    if (down) overlayTick++
                    if (nav) return@onKeyEvent false
                    if (ev.key == Key.DirectionUp || ev.key == Key.DirectionDown) return@onKeyEvent true
                } else if (overlay && nav && !(tsMode == 1 && ev.key != Key.DirectionLeft && ev.key != Key.DirectionRight)) {
                    // barra visibile: ◀ ▶ OK entrano nella barra invece di aprire elenco/guida
                    if (down && first) {
                        overlayTick++
                        runCatching { barFr.requestFocus() }
                    }
                    return@onKeyEvent true
                }
                when {
                    // ▼ = canale successivo nell'elenco (quello sotto), ▲ = precedente (quello sopra)
                    ev.key == Key.DirectionDown || ev.key == Key.ChannelUp || ev.key == Key.PageUp -> {
                        if (down && first) { zapNext(); overlayTick++ }
                        true
                    }
                    ev.key == Key.DirectionUp || ev.key == Key.ChannelDown || ev.key == Key.PageDown -> {
                        if (down && first) { zapPrev(); overlayTick++ }
                        true
                    }
                    ev.key == Key.MediaRewind || ev.key == Key.MediaPrevious -> {
                        if (down && first) { toPrevious(); overlayTick++ }
                        true
                    }
                    ev.key == Key.DirectionLeft -> { if (down && first) panel = 1; true }
                    ev.key == Key.DirectionRight -> { if (down && first) panel = 2; true }
                    ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter -> {
                        if (down && first) { if (tsMode == 1) resumeLive() else if (overlay) panel = 1 else overlayTick++ }
                        true
                    }
                    ev.key == Key.Menu || ev.key == Key.Info || ev.key == Key.Settings -> { if (down && first) panel = 3; true }
                    ev.key == Key.MediaRecord -> {
                        if (down && first) { if (recName != null) stopRec() else startRec(now?.title, now?.stop) }
                        true
                    }
                    ev.key == Key.MediaPlayPause || ev.key == Key.MediaPlay || ev.key == Key.MediaPause -> {
                        if (down && first) {
                            when {
                                ev.key == Key.MediaPlay -> resumeLive()
                                ev.key == Key.MediaPause -> if (tsMode != 1) pauseLive()
                                else -> togglePause()
                            }
                            overlayTick++
                        }
                        true
                    }
                    ev.key in DIGITS -> {
                        if (down && first && typed.length < 4) { typed += DIGITS[ev.key]; overlayTick++ }
                        true
                    }
                    else -> false
                }
            }
            .focusRequester(fr)
            .focusable()
            // touchscreen: tocco = mostra/nasconde i comandi, swipe su/giù = cambia canale, swipe destra/sinistra = canali/guida
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    if (panel != 0) panel = 0 else if (overlay) overlay = false else overlayTick++
                })
            }
            .pointerInput(Unit) {
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f },
                    onDragEnd = {
                        if (panel == 0) {
                            val vertical = kotlin.math.abs(dy) > kotlin.math.abs(dx)
                            when {
                                vertical && dy < -120f -> { zapNext(); overlayTick++ }
                                vertical && dy > 120f -> { zapPrev(); overlayTick++ }
                                !vertical && dx > 160f -> panel = 1
                                !vertical && dx < -160f -> panel = 2
                            }
                        }
                    },
                ) { _, amount ->
                    dx += amount.x
                    dy += amount.y
                }
            },
    ) {
        if (panel == 1) {
            Box(Modifier.fillMaxSize().background(Color(0xFF0B0F1A)))
        } else {
            VideoSurface(player)
        }

        if (buffering && error == null && tsMode != 1 && panel != 1) {
            CircularProgressIndicator(color = Accent, modifier = Modifier.align(Alignment.Center))
        }
        if (tsMode != 0) {
            val d = delayMs + if (tsMode == 1) (shiftClock - pauseStart).coerceAtLeast(0) else 0L
            Text(
                if (tsMode == 1) "⏸  " + stringResource(R.string.ts_paused, fmtClock(d)) else "⏱  " + stringResource(R.string.ts_delayed, fmtClock(d)),
                color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(24.dp).background(Color(0xAA000000), androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        error?.let {
            Text(
                stringResource(R.string.retry_soon, it),
                color = Gold, fontSize = 18.sp,
                modifier = Modifier.align(Alignment.Center).background(Color(0xAA000000)).padding(16.dp),
            )
        }
        if (recName != null) {
            val sec = ((recClock - recStart) / 1000).coerceAtLeast(0)
            Text(
                "● REC  " + fmtClock(sec * 1000) + (if (recStopAt > 0) "  → " + fmtTime(recStopAt - 120_000L) else ""),
                color = Color(0xFFFF4D4D), fontSize = 16.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart).padding(24.dp).background(Color(0xAA000000), androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        recNotice?.let {
            Text(
                it, color = Gold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp, start = 160.dp, end = 160.dp)
                    .background(Color(0xCC000000), androidx.compose.foundation.shape.RoundedCornerShape(8.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (typed.isNotEmpty()) {
            Text(
                typed, color = TextMain, fontSize = 48.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(40.dp).background(Color(0xAA000000)).padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }

        if (overlay && panel == 0) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(BottomShade)
                    .padding(horizontal = 48.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${ch.num}", color = Accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(ch.name, color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if ("L${ch.id}" in vm.favs) Text("★", color = Gold, fontSize = 20.sp)
                }
                if (now != null) {
                    Text(stringResource(R.string.now) + "  ${fmtTime(now.start)}-${fmtTime(now.stop)}  ${now.title}", color = TextMain, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val frac = ((t - now.start).toFloat() / (now.stop - now.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                    Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0x55FFFFFF))) {
                        Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(Accent))
                    }
                }
                if (next != null) {
                    Text(stringResource(R.string.next) + "  ${fmtTime(next.start)}-${fmtTime(next.stop)}  ${next.title}", color = TextDim, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    Modifier.onFocusChanged { barFocused = it.hasFocus }.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(stringResource(R.string.btn_exit), { vm.back() }, small = compact)
                    Button("▲", { zapPrev(); overlayTick++ }, small = compact)
                    Button("▼", { zapNext(); overlayTick++ }, small = compact)
                    Button(stringResource(R.string.channels), { panel = 1 }, small = compact, fr = barFr)
                    Button(stringResource(R.string.guide), { panel = 2 }, small = compact)
                    Button(stringResource(if (tsMode == 1) R.string.ts_resume else R.string.ts_pause), { togglePause(); overlayTick++ }, small = compact)
                    if (tsMode != 0) Button(stringResource(R.string.ts_live), { goLive(); overlayTick++ }, small = compact)
                    Button(stringResource(R.string.options), { panel = 3 }, small = compact)
                    Button(
                        stringResource(if (recName != null) R.string.rec_stop else R.string.rec_start),
                        { if (recName != null) stopRec() else startRec(now?.title, now?.stop); overlayTick++ },
                        small = compact,
                    )
                }
                Text(
                    stringResource(if (barFocused) R.string.live_hint_bar else R.string.live_hint),
                    color = TextDim, fontSize = 11.sp,
                )
            }
        }

        if (panel == 1) {
            ChannelPanel(vm, player, channels, ch, now, compact, onPick = { list, i -> pick(list, i); panel = 0 })
        }

        if (panel == 3) {
            val isFav = "L${ch.id}" in vm.favs
            OptionsPanel(player, sleepMin, { sleepMin = nextSleep(sleepMin) }, Modifier.align(Alignment.CenterEnd)) {
                OptionRow(stringResource(if (tsMode == 1) R.string.ts_resume else R.string.ts_pause), { togglePause(); panel = 0 })
                if (tsMode != 0) OptionRow(stringResource(R.string.ts_live), { goLive(); panel = 0 })
                OptionRow(stringResource(if (recName != null) R.string.rec_stop else R.string.rec_start), {
                    if (recName != null) stopRec() else startRec(now?.title, now?.stop)
                    panel = 0
                })
                if (prevIndex >= 0) {
                    OptionRow(stringResource(R.string.prev_channel, channels[prevIndex].name), { toPrevious(); panel = 0 })
                }
                OptionRow(stringResource(if (isFav) R.string.btn_in_favs else R.string.btn_add_fav), { vm.toggleFav("L${ch.id}") })
            }
        }

        if (panel == 2) {
            // a sinistra i programmi, a destra la descrizione intera del programma evidenziato (▲ ▼ la scorrono se è lunga)
            var sel by remember(ch.id) { mutableStateOf<Programme?>(upcoming.firstOrNull()) }
            Row(
                Modifier.align(Alignment.CenterEnd).width(if (compact) 540.dp else 780.dp).fillMaxHeight().background(Color(0xEE0B0F1A)).padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(Modifier.width(if (compact) 270.dp else 380.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.guide_for, ch.name), color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (upcoming.isEmpty()) Text(stringResource(R.string.guide_none), color = TextDim, fontSize = 14.sp)
                    // OK su un programma futuro attiva/toglie il promemoria (come nella guida TV della home)
                    var remTick by remember { mutableIntStateOf(0) }
                    val reminded = remember(remTick) { com.lumen.app.Reminders.all(ctx).map { it.key }.toSet() }
                    val firstFr = remember { FocusRequester() }
                    LaunchedEffect(Unit) { runCatching { firstFr.requestFocus() } }
                    LazyColumn(
                        Modifier.noFocus().fillMaxWidth().weight(1f)
                            .focusProperties { exit = { if (it == androidx.compose.ui.focus.FocusDirection.Right) FocusRequester.Default else FocusRequester.Cancel } }
                            .focusGroup(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        itemsIndexed(upcoming, key = { _, p -> p.start }) { i, p ->
                            val running = p.start <= t
                            val on = "${ch.id}@${p.start}" in reminded
                            TvBox(
                                onClick = {
                                    if (running) {
                                        panel = 0
                                    } else {
                                        val active = com.lumen.app.Reminders.toggle(ctx, com.lumen.app.Reminder(ch.id, ch.name, p.title, p.start))
                                        if (active) com.lumen.app.Reminders.askPermission(ctx)
                                        remTick++
                                    }
                                },
                                onFocus = { sel = p },
                                focusRequester = if (i == 0) firstFr else null,
                                selected = on,
                                modifier = Modifier.fillMaxWidth(),
                                focusScale = 1.01f,
                            ) { f ->
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        (if (running) "▶ " else "") + fmtTime(p.start),
                                        color = if (running) Accent else TextDim, fontSize = 13.sp, modifier = Modifier.width(64.dp),
                                    )
                                    Text(p.title, color = if (f || on || running) TextMain else TextDim, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    if (on) Text("🔔", fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                    Text(stringResource(R.string.rem_hint), color = TextDim, fontSize = 11.sp)
                    Text(stringResource(R.string.back_close), color = TextDim, fontSize = 11.sp)
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    sel?.let { pr ->
                        Text(pr.title, color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("${fmtTime(pr.start)} - ${fmtTime(pr.stop)}", color = Accent, fontSize = 13.sp)
                        DpadScroll(Modifier.weight(1f).fillMaxWidth()) {
                            Text(pr.desc.ifBlank { stringResource(R.string.guide_no_desc) }, color = TextMain, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

// ====================== FILM / SERIE ======================

@Composable
fun VodPlayerScreen(vm: AppViewModel, req: Screen.PlayVod) {
    val ctx = LocalContext.current
    val player = rememberPlayer()
    var idx by remember { mutableIntStateOf(req.index.coerceIn(0, req.entries.lastIndex)) }
    val entry = req.entries[idx]
    var buffering by remember { mutableStateOf(true) }
    var playing by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var overlay by remember { mutableStateOf(true) }
    var overlayTick by remember { mutableIntStateOf(0) }
    val last = remember { longArrayOf(0L, 0L) }
    val barFr = remember { FocusRequester() }
    var barFocused by remember { mutableStateOf(false) }
    var barTick by remember { mutableIntStateOf(0) }
    // il server a volte risponde con una pagina d'errore invece del video: si riprova da soli, dal punto in cui si era
    var retry by remember { mutableIntStateOf(0) }
    var failures by remember(entry.key) { mutableIntStateOf(0) }
    var retrying by remember { mutableStateOf(false) }
    val fr = remember { FocusRequester() }
    var optOpen by remember { mutableStateOf(false) }
    var sleepMin by remember { mutableIntStateOf(0) }
    val compact = isCompact()
    Immersive()
    SleepTimer(sleepMin, player) { vm.back() }
    BackHandler(enabled = optOpen) { optOpen = false }

    LaunchedEffect(entry.key, retry) {
        error = null
        retrying = false
        buffering = true
        val saved = vm.store.resume(entry.key)
        val from = if (retry > 0 && last[0] > 0) last[0] else if (saved > 30_000) saved else 0L
        player.setMediaItem(MediaItem.fromUri(entry.url), from)
        player.prepare()
        player.playWhenReady = true
    }
    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) failures = 0
                if (state == Player.STATE_ENDED) {
                    // visto fino in fondo: resta nello storico, in "Continua a guardare" passa al successivo
                    val cur = req.entries[idx]
                    val d = player.duration.coerceAtLeast(1L)
                    vm.noteProgress(cur, d, d, req.entries.getOrNull(idx + 1))
                    last[0] = 0L
                    if (idx + 1 < req.entries.size) idx++ else vm.back()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onPlayerError(e: PlaybackException) {
                val http = generateSequence<Throwable>(e) { it.cause }
                    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode
                // 401/403/404 non passano da soli: si riprova solo per risposte non valide, rete e errori del server
                retrying = failures < 8 && (http == null || http >= 500 || http == 408 || http == 429)
                error = playbackErrorText(ctx, e, vm.account)
                AppStats.event(ctx, "player_error")
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l) }
    }
    LaunchedEffect(error) {
        if (error != null && retrying) {
            failures++
            if (failures == 3) com.lumen.app.RoutingDataSource.forget()
            // il server a volte prepara il file e nel frattempo manda dati non validi: attese crescenti, fino a ~40 s in tutto
            delay((1_500L + failures * 1_000L).coerceAtMost(7_000L))
            retry++
        }
    }
    LaunchedEffect(entry.key) {
        var n = 0
        while (true) {
            pos = player.currentPosition
            dur = player.duration.coerceAtLeast(0L)
            last[0] = pos
            last[1] = dur
            if (++n % 20 == 0 && dur > 0 && pos > 0) {
                vm.noteProgress(entry, pos, dur, req.entries.getOrNull(req.entries.indexOf(entry) + 1))
            }
            delay(500)
        }
    }
    DisposableEffect(entry.key) {
        onDispose {
            if (last[0] > 0) {
                vm.noteProgress(entry, last[0], last[1], req.entries.getOrNull(req.entries.indexOf(entry) + 1))
            }
            vm.watchTick++
        }
    }
    LaunchedEffect(overlayTick, playing, barFocused) {
        overlay = true
        if (playing) {
            delay(if (barFocused) 8_000 else 4_000)
            overlay = false
        }
    }
    // la barra sparisce: il focus torna al video
    LaunchedEffect(overlay) {
        if (!overlay) {
            barFocused = false
            if (!optOpen) runCatching { fr.requestFocus() }
        }
    }
    LaunchedEffect(optOpen) {
        barFocused = false
        if (!optOpen) runCatching { fr.requestFocus() }
    }
    LaunchedEffect(barTick) {
        if (barTick > 0) repeat(5) {
            if (runCatching { barFr.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            delay(60)
        }
    }

    /** Porta il focus sui pulsanti in basso (▼, oppure quando si mette in pausa). */
    fun enterBar() {
        overlay = true
        overlayTick++
        barTick++
    }

    fun leaveBar() {
        barFocused = false
        runCatching { fr.requestFocus() }
        overlayTick++
    }
    BackHandler(enabled = !optOpen && barFocused) { leaveBar() }

    fun seek(delta: Long) {
        val target = (player.currentPosition + delta).coerceIn(0L, if (dur > 0) dur else Long.MAX_VALUE)
        player.seekTo(target)
        pos = target
        overlayTick++
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onKeyEvent { ev ->
                if (optOpen) return@onKeyEvent false
                val down = ev.type == KeyEventType.KeyDown
                val rep = ev.nativeKeyEvent.repeatCount
                if (barFocused) {
                    // nella barra: ◀ ▶ spostano tra i pulsanti, OK preme, ▲ o Indietro tornano al video
                    if (down) overlayTick++
                    when (ev.key) {
                        Key.DirectionLeft, Key.DirectionRight, Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> return@onKeyEvent false
                        Key.DirectionUp -> {
                            if (down && rep == 0) leaveBar()
                            return@onKeyEvent true
                        }
                        Key.DirectionDown -> return@onKeyEvent true
                        else -> {}
                    }
                }
                when (ev.key) {
                    Key.DirectionLeft, Key.MediaRewind -> {
                        if (down) seek(-(if (rep > 8) 60_000L else if (rep > 2) 30_000L else 10_000L))
                        true
                    }
                    Key.DirectionRight, Key.MediaFastForward -> {
                        if (down) seek(if (rep > 8) 60_000L else if (rep > 2) 30_000L else 10_000L)
                        true
                    }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.MediaPlayPause -> {
                        if (down && rep == 0) {
                            val pause = player.playWhenReady
                            player.playWhenReady = !pause
                            // in pausa il focus va sulla barra: ◀ ▶ scelgono un pulsante, OK su «Riprendi» riparte
                            if (pause && ev.key != Key.MediaPlayPause) enterBar() else overlayTick++
                        }
                        true
                    }
                    Key.MediaPlay -> { if (down) player.playWhenReady = true; true }
                    Key.MediaPause -> { if (down) player.playWhenReady = false; true }
                    Key.DirectionUp, Key.Menu, Key.Info, Key.Settings -> { if (down && rep == 0) optOpen = true; true }
                    Key.DirectionDown -> { if (down && rep == 0) enterBar(); true }
                    Key.MediaNext -> { if (down && idx + 1 < req.entries.size) idx++; true }
                    Key.MediaPrevious -> { if (down && idx > 0) idx--; true }
                    else -> false
                }
            }
            .focusRequester(fr)
            .focusable()
            // touchscreen: tocco = mostra/nasconde i comandi, doppio tocco a sinistra/destra = -10s/+10s
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { if (overlay) overlay = false else overlayTick++ },
                    onDoubleTap = { o -> seek(if (o.x < size.width / 2) -10_000L else 10_000L) },
                )
            },
    ) {
        VideoSurface(player)

        if (buffering && error == null) {
            CircularProgressIndicator(color = Accent, modifier = Modifier.align(Alignment.Center))
        }
        error?.let {
            Text(if (retrying) stringResource(R.string.retry_soon, it) else it, color = Gold, fontSize = 18.sp, modifier = Modifier.align(Alignment.Center).background(Color(0xAA000000)).padding(16.dp))
        }
        if (overlay) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(BottomShade)
                    .padding(horizontal = 48.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text((if (!playing && !buffering) "⏸  " else "") + entry.title, color = TextMain, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
                // barra del tempo: toccabile e trascinabile
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .pointerInput(dur) {
                            detectTapGestures { o ->
                                if (dur > 0) {
                                    val t = (o.x / size.width * dur).toLong().coerceIn(0L, dur)
                                    player.seekTo(t)
                                    pos = t
                                    overlayTick++
                                }
                            }
                        }
                        .pointerInput(dur) {
                            detectHorizontalDragGestures { change, _ ->
                                if (dur > 0) {
                                    val t = (change.position.x / size.width * dur).toLong().coerceIn(0L, dur)
                                    player.seekTo(t)
                                    pos = t
                                    overlayTick++
                                }
                            }
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(Modifier.fillMaxWidth().height(4.dp).background(Color(0x55FFFFFF))) {
                        Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(Accent))
                    }
                }
                Row(
                    Modifier.onFocusChanged { barFocused = it.hasFocus }.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(stringResource(R.string.btn_exit), { vm.back() }, small = compact)
                    Button("⏪ 10s", { seek(-10_000L) }, small = compact)
                    Button(
                        if (playing) stringResource(R.string.btn_pause) else stringResource(R.string.btn_resume),
                        {
                            val pause = player.playWhenReady
                            player.playWhenReady = !pause
                            // ripresa la visione il focus torna al video: ◀ ▶ saltano di nuovo avanti e indietro
                            if (pause) overlayTick++ else leaveBar()
                        },
                        small = compact, fr = barFr,
                    )
                    Button("10s ⏩", { seek(10_000L) }, small = compact)
                    if (idx + 1 < req.entries.size) Button(stringResource(R.string.btn_next), { idx++ }, small = compact)
                    Button(stringResource(R.string.options), { optOpen = true }, small = compact)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${fmtClock(pos)} / ${fmtClock(dur)}", color = TextDim, fontSize = 13.sp)
                    Text(stringResource(if (barFocused) R.string.live_hint_bar else R.string.vod_hint), color = TextDim, fontSize = 11.sp)
                }
            }
        }
        if (optOpen) {
            OptionsPanel(player, sleepMin, { sleepMin = nextSleep(sleepMin) }, Modifier.align(Alignment.CenterEnd))
        }
    }
}

/** Pannello canali del player: stesse liste di TV Live (preferiti, recenti, categorie) con la guida in onda; OK sceglie e va a schermo intero. */
@Composable
private fun BoxScope.ChannelPanel(vm: AppViewModel, player: ExoPlayer, current: List<Channel>, ch: Channel, now: Programme?, compact: Boolean, onPick: (List<Channel>, Int) -> Unit) {
    val st = vm.live
    val ready = st.status == Status.Ready
    val lFav = stringResource(R.string.cat_favorites)
    val lRec = stringResource(R.string.cat_recent)
    val lAll = stringResource(R.string.cat_all_channels)
    val entries = remember(st, lFav) { if (ready) listOf("fav" to lFav, "rec" to lRec, "*" to lAll) + st.cats.map { it.id to it.name } else emptyList() }
    val shown = remember(st, vm.liveCat, vm.favs, vm.recents) { if (ready) channelsFor(vm, st) else current }
    val startIdx = remember { shown.indexOfFirst { it.id == ch.id } }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (startIdx - 3).coerceAtLeast(0))
    val scope = rememberCoroutineScope()
    var focusId by remember { mutableIntStateOf(shown.getOrNull(startIdx.coerceAtLeast(0))?.id ?: -1) }
    var focusTick by remember { mutableIntStateOf(0) }
    val firstCat = remember { booleanArrayOf(true) }
    LaunchedEffect(vm.liveCat) {
        if (firstCat[0]) { firstCat[0] = false; return@LaunchedEffect }
        listState.scrollToItem(0)
    }
    // focus iniziale sul canale in onda (o sul primo): le righe sono già composte dopo un attimo
    LaunchedEffect(Unit) { delay(80); focusTick++ }
    // 10 s fermo su un canale senza sceglierlo: il focus torna al canale in onda (se la lista mostrata non lo contiene, si passa a "tutti")
    var act by remember { mutableIntStateOf(0) }
    LaunchedEffect(act) {
        delay(10_000)
        if (shown.none { it.id == ch.id }) { vm.liveCat = "*"; delay(150) }
        val list = if (ready) channelsFor(vm, st) else current
        val idx = list.indexOfFirst { it.id == ch.id }
        if (idx >= 0) {
            runCatching { listState.scrollToItem((idx - 3).coerceAtLeast(0)) }
            focusId = ch.id
            focusTick++
        }
    }
    fun toList() {
        if (shown.isEmpty()) return
        var idx = shown.indexOfFirst { it.id == focusId }
        scope.launch {
            if (idx < 0) { idx = 0; listState.scrollToItem(0) }
            else if (listState.layoutInfo.visibleItemsInfo.none { it.index == idx }) listState.scrollToItem(idx)
            focusId = shown[idx].id
            focusTick++
        }
    }
    // se il focus sparisce (riga uscita dall'elenco mentre si scorre) la MainActivity lo segnala con focusKick: si torna alla riga evidenziata, non a un punto a caso
    val kick0 = remember { vm.focusKick }
    LaunchedEffect(vm.focusKick) {
        if (vm.focusKick != kick0) { delay(80); toList() }
    }
    // in alto a destra: il video in corso e, sotto, la guida del canale su cui ci si trova
    val focused = shown.firstOrNull { it.id == focusId } ?: ch
    @Suppress("UNUSED_VARIABLE") val ver = vm.epgVersion
    LaunchedEffect(focused.id) { vm.ensureEpg(focused) }
    val progs = remember(vm.epgVersion, focused.epgId) { vm.epg.upcoming(focused.epgId, 8).distinctBy { it.start } }
    Column(
        Modifier.align(Alignment.TopEnd).fillMaxHeight().padding(16.dp).width(if (compact) 210.dp else 320.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        VideoSurface(player, Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(Color.Black))
        Text("▶ ${ch.num}  ${ch.name}", color = Accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        now?.let { Text(it.title, color = TextDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        Text("${focused.num}  ${focused.name}", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        if (progs.isEmpty()) {
            Text(stringResource(R.string.guide_unavailable), color = TextDim, fontSize = 12.sp)
        } else {
            val t0 = System.currentTimeMillis()
            Column(Modifier.weight(1f).clip(RoundedCornerShape(0.dp)), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                progs.forEach { pr ->
                    val running = pr.start <= t0
                    Row {
                        Text(fmtTime(pr.start), color = if (running) Accent else TextDim, fontSize = 12.sp, modifier = Modifier.width(44.dp))
                        Text(pr.title, color = if (running) TextMain else TextDim, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Text(stringResource(R.string.panel_back_hint), color = TextDim, fontSize = 11.sp)
    }
    Row(
        Modifier.align(Alignment.CenterStart).fillMaxHeight().background(Color(0xEE0B0F1A)).padding(12.dp)
            .onPreviewKeyEvent { ev -> if (ev.type == KeyEventType.KeyDown) act++; false },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (entries.isNotEmpty()) {
            Column(Modifier.width(if (compact) 110.dp else 160.dp)) {
                CategoryList(entries, vm.liveCat, onFocusCat = { vm.liveCat = it }, onPick = { vm.liveCat = it; toList() }, onRight = { toList() })
            }
        }
        Column(
            Modifier.width(if (compact) 250.dp else 380.dp).fillMaxHeight()
                .onPreviewKeyEvent { ev -> ev.key == Key.DirectionRight },
        ) {
            if (shown.isEmpty()) {
                Text(stringResource(R.string.empty_no_channels), color = TextDim, fontSize = 14.sp)
            }
            LazyColumn(Modifier.noFocus().fillMaxSize(), state = listState, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                itemsIndexed(shown, key = { _, c -> c.id }) { i, c ->
                    val rowFr = remember { FocusRequester() }
                    val first = remember { booleanArrayOf(true) }
                    LaunchedEffect(focusTick) {
                        if (first[0]) { first[0] = false; return@LaunchedEffect }
                        if (focusId == c.id) runCatching { rowFr.requestFocus() }
                    }
                    @Suppress("UNUSED_VARIABLE") val ver = vm.epgVersion
                    LaunchedEffect(c.id, vm.epgVersion) { vm.ensureEpg(c) }
                    val (now, _) = vm.epg.nowNext(c.epgId)
                    TvBox(
                        onClick = { onPick(shown, i) },
                        onFocus = { focusId = c.id },
                        selected = c.id == ch.id,
                        focusRequester = rowFr,
                        modifier = Modifier.fillMaxWidth(),
                        focusScale = 1.01f,
                    ) { f ->
                        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                "${c.num}  ${c.name}", color = if (f || c.id == ch.id) TextMain else TextDim,
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            if (now != null) {
                                Text(
                                    "${fmtTime(now.start)}-${fmtTime(now.stop)}  ${now.title}", color = TextDim,
                                    fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                val frac = ((System.currentTimeMillis() - now.start).toFloat() / (now.stop - now.start).coerceAtLeast(1)).coerceIn(0f, 1f)
                                Box(Modifier.padding(top = 2.dp).fillMaxWidth().height(2.dp).background(Bg)) {
                                    Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(Accent))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

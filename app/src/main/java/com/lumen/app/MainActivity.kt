package com.lumen.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.lumen.app.data.AccountInfo
import com.lumen.app.ui.Button
import com.lumen.app.ui.Gold
import com.lumen.app.ui.Accent
import com.lumen.app.ui.TextDim
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.lumen.app.ui.Surface
import com.lumen.app.ui.TextMain
import com.lumen.app.ui.DetailScreens
import com.lumen.app.ui.HomeScreen
import com.lumen.app.ui.LivePlayerScreen
import com.lumen.app.ui.LoginScreen
import com.lumen.app.ui.Bg
import com.lumen.app.ui.noFocus
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.animateScrollBy
import com.lumen.app.ui.IntroScreen
import com.lumen.app.ui.TvTheme
import com.lumen.app.ui.VodPlayerScreen

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val dpad = when (event.keyCode) {
            android.view.KeyEvent.KEYCODE_DPAD_UP, android.view.KeyEvent.KEYCODE_DPAD_DOWN,
            android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
            android.view.KeyEvent.KEYCODE_DPAD_CENTER -> true
            else -> false
        }
        // OK durante l'animazione iniziale la salta
        if (!vm.introDone && (event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER || event.keyCode == android.view.KeyEvent.KEYCODE_ENTER)) {
            if (event.action == android.view.KeyEvent.ACTION_UP) vm.introDone = true
            return true
        }
        if (dpad && !vm.anyFocus && vm.screens.last().let { it is Screen.Home || it is Screen.PlayLive }) { // anche nel player: la riga evidenziata del pannello canali può sparire
            if (event.action == android.view.KeyEvent.ACTION_DOWN) vm.focusKick++
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onStart() {
        super.onStart()
        Reminders.foreground = true
        vm.refreshIfStale()
    }

    override fun onStop() {
        Reminders.foreground = false
        super.onStop()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Tocco sulla notifica di un promemoria: si apre quel canale. */
    private fun handleIntent(i: android.content.Intent?) {
        val ch = i?.getIntExtra(Reminders.EXTRA_CH, -1) ?: -1
        if (ch >= 0) {
            i?.removeExtra(Reminders.EXTRA_CH)
            vm.openChannel(ch)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        AppStats.ping(this)
        Recorder.recover(this)
        handleIntent(intent)
        setContent {
            TvTheme {
                // testi più grandi per la lettura da lontano (regolabile nelle impostazioni)
                val d = LocalDensity.current
                val scale = floatArrayOf(1f, 1.15f, 1.3f)[vm.textScale]
                CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * scale)) {
                    AppRoot(vm)
                }
            }
        }
    }
}

@Composable
private fun AppRoot(vm: AppViewModel) {
    val top = vm.screens.last()
    val introDone = vm.introDone
    LaunchedEffect(Unit) {
        delay(5500)
        vm.introDone = true
    }
    BackHandler(enabled = vm.screens.size > 1) { vm.back() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(vm.focusKick) { if (vm.focusKick > 0) focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Next) }
    LaunchedEffect(introDone) {
        if (introDone) {
            repeat(10) {
                delay(300)
                if (!vm.anyFocus && vm.screens.last() is Screen.Home) focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Next)
            }
        }
    }
    var showExit by remember { mutableStateOf(false) }
    val activity = LocalContext.current as? android.app.Activity
    BackHandler(enabled = vm.screens.size <= 1 && introDone && !showExit) { showExit = true }

    Box(Modifier.fillMaxSize().background(Bg).onFocusChanged { vm.anyFocus = it.hasFocus }) {
        when {
            !introDone || top is Screen.Splash -> Box(
                Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { vm.introDone = true } },
            ) { IntroScreen(vm.expiryText()) }
            else -> AppContent(vm, top)
        }
        val notice = vm.renewalNotice
        if (notice != null && introDone && top !is Screen.Splash) RenewalDialog(notice) { vm.dismissRenewal() }
        val fresh = vm.newTitles
        if (fresh != null && notice == null && introDone && top is Screen.Home) NewTitlesDialog(vm, fresh) { vm.dismissNewTitles() }

        val upd = vm.update
        androidx.compose.animation.AnimatedVisibility(
            visible = upd != null,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 8.dp),
            enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically { it },
            exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically { it },
        ) {
            // durante la dissolvenza upd è già null: si tiene l'ultimo valore
            var last by remember { mutableStateOf("" to 1f) }
            if (upd != null) last = upd
            com.lumen.app.ui.UpdateBar(last.first, last.second)
        }
        // conversione in MP4 delle registrazioni: in basso a sinistra, per non sovrapporsi all'aggiornamento liste
        Recorder.job?.let { (label, frac) ->
            com.lumen.app.ui.UpdateBar(label, frac, Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 8.dp))
        }
        val updNotice = vm.updateNotice
        val updStatus = vm.updateStatus
        val banner = updNotice ?: updStatus
        if (banner != null && introDone) {
            LaunchedEffect(banner) {
                delay(5000)
                vm.clearUpdateNotice()
                vm.clearUpdateStatus()
            }
            Text(
                banner, color = Gold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 28.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Surface).padding(horizontal = 24.dp, vertical = 14.dp),
            )
        }
        val rem = Reminders.fired
        if (rem != null && introDone) ReminderDialog(rem, onWatch = {
            Reminders.fired = null
            vm.openChannel(rem.chId)
        }, onClose = { Reminders.fired = null })
        if (showExit) ExitDialog(onNo = { showExit = false }, onYes = { activity?.finishAndRemoveTask() })
    }
}

@Composable
private fun RenewalDialog(text: String, onClose: () -> Unit) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    BackHandler { onClose() }
    Box(Modifier.fillMaxSize().background(Color(0xCC000000)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(560.dp).clip(RoundedCornerShape(16.dp)).background(Surface).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(stringResource(R.string.renewal_title), color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(text, color = TextMain, fontSize = 17.sp, textAlign = TextAlign.Center)
            Button("OK", onClick = onClose, strong = true, fr = fr, modifier = Modifier.width(200.dp))
        }
    }
}

@Composable
private fun NewTitlesDialog(vm: AppViewModel, items: List<com.lumen.app.NewTitle>, onClose: () -> Unit) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    BackHandler { onClose() }
    val ctx = LocalContext.current
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val step = with(LocalDensity.current) { 220.dp.toPx() }
    val plots = remember { androidx.compose.runtime.mutableStateMapOf<Int, String>() }
    val movies = items.count { !it.series }
    val shows = items.size - movies
    Box(Modifier.fillMaxSize().background(Color(0xCC000000)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 700.dp).fillMaxWidth(0.96f).fillMaxHeight(0.92f).clip(RoundedCornerShape(16.dp)).background(Surface).padding(22.dp)
                .onPreviewKeyEvent { ev ->
                    val dir = when (ev.key) { androidx.compose.ui.input.key.Key.DirectionDown -> 1; androidx.compose.ui.input.key.Key.DirectionUp -> -1; else -> 0 }
                    if (dir != 0) {
                        if (ev.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) scope.launch { list.animateScrollBy(dir * step) }
                        true
                    } else false
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.new_title), color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                listOfNotNull(
                    if (movies > 0) stringResource(R.string.new_movies, movies) else null,
                    if (shows > 0) stringResource(R.string.new_series, shows) else null,
                ).joinToString("   "),
                color = Accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            )
            // il focus resta sul pulsante OK: ▲ ▼ scorrono l'elenco
            androidx.compose.foundation.lazy.LazyColumn(
                Modifier.weight(1f).fillMaxWidth().noFocus(),
                state = list,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items.size, key = { items[it].series.toString() + items[it].id }) { i ->
                    val t = items[i]
                    val plot = t.plot ?: plots[t.id].takeIf { !t.series }
                    if (!t.series && t.plot == null) LaunchedEffect(t.id) { vm.moviePlot(t.id)?.let { plots[t.id] = it } }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.width(64.dp).height(94.dp).clip(RoundedCornerShape(8.dp)).background(Bg), contentAlignment = Alignment.Center) {
                            if (t.image != null) {
                                coil.compose.AsyncImage(
                                    model = coil.request.ImageRequest.Builder(ctx).data(t.image).size(192, 282).build(),
                                    contentDescription = null,
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Text(if (t.series) "📺" else "🎬", fontSize = 26.sp)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                (if (t.series) "📺 " else "🎬 ") + t.name, color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                                maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            val r = t.rating?.toDoubleOrNull()
                            if (r != null && r > 0) Text("★ " + "%.1f".format(r), color = Gold, fontSize = 13.sp)
                            if (plot != null) Text(plot, color = TextDim, fontSize = 13.sp, maxLines = 4, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Button("OK", onClick = onClose, strong = true, fr = fr, modifier = Modifier.width(200.dp))
        }
    }
}

@Composable
private fun ReminderDialog(r: Reminder, onWatch: () -> Unit, onClose: () -> Unit) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(r) { runCatching { fr.requestFocus() } }
    BackHandler { onClose() }
    Box(Modifier.fillMaxSize().background(Color(0xCC000000)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(560.dp).clip(RoundedCornerShape(16.dp)).background(Surface).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(stringResource(R.string.rem_starting, r.title), color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(r.chName, color = TextMain, fontSize = 17.sp, textAlign = TextAlign.Center)
            androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(stringResource(R.string.rem_watch), onClick = onWatch, strong = true, fr = fr, modifier = Modifier.width(200.dp))
                Button(stringResource(R.string.rem_dismiss), onClick = onClose, strong = true, modifier = Modifier.width(200.dp))
            }
        }
    }
}

@Composable
private fun ExitDialog(onNo: () -> Unit, onYes: () -> Unit) {
    val fr = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }
    BackHandler { onNo() }
    Box(Modifier.fillMaxSize().background(Color(0xCC000000)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.width(560.dp).clip(RoundedCornerShape(16.dp)).background(Surface).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(stringResource(R.string.exit_title), color = TextMain, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.exit_msg), color = TextMain, fontSize = 17.sp, textAlign = TextAlign.Center)
            androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(stringResource(R.string.yes), onClick = onYes, strong = true, modifier = Modifier.width(200.dp))
                Button(stringResource(R.string.no), onClick = onNo, strong = true, fr = fr, modifier = Modifier.width(200.dp))
            }
        }
    }
}

@Composable
private fun AppContent(vm: AppViewModel, top: Screen) {
    Box(Modifier.fillMaxSize()) {
        when (top) {
            is Screen.Splash -> {}
            is Screen.Login -> LoginScreen(vm)
            else -> {
                // La Home resta sotto agli altri schermi: così posizione e focus si ritrovano al ritorno.
                HomeScreen(vm, active = top is Screen.Home)
                when (top) {
                    is Screen.MovieDetail -> DetailScreens.Movie(vm, top.movie)
                    is Screen.SeriesDetail -> DetailScreens.Series(vm, top.series)
                    is Screen.PlayLive -> LivePlayerScreen(vm, top)
                    is Screen.PlayVod -> VodPlayerScreen(vm, top)
                    is Screen.Help -> com.lumen.app.ui.HelpScreen()
                    is Screen.Recordings -> com.lumen.app.ui.RecordingsScreen(vm)
                    else -> {}
                }
            }
        }
    }
}

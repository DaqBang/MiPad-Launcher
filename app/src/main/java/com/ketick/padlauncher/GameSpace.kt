package com.ketick.padlauncher

import android.view.KeyEvent as AKey
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Mod 02: Game Space. Library gaya Steam + panel stats.
 * Controller: D-pad kiri/kanan pilih, A main, B tutup, Y stats, X tambah game, L1/R1 lompat.
 */
@Composable
fun GameSpace(all: List<AppEntry>) {
    val ctx = LocalContext.current
    val games = pick(all, Store.games)
    var sel by remember { mutableIntStateOf(0) }
    var showStats by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val focus = remember { FocusRequester() }

    if (sel > games.lastIndex) sel = games.lastIndex.coerceAtLeast(0)
    val cur = games.getOrNull(sel)

    LaunchedEffect(Session.homeTick) {
        showStats = false
        adding = false
    }
    LaunchedEffect(sel) { if (games.isNotEmpty()) list.animateScrollToItem((sel - 1).coerceAtLeast(0)) }
    LaunchedEffect(adding) { if (!adding) runCatching { focus.requestFocus() } }

    fun play(a: AppEntry) {
        if (Apps.launch(ctx, a.key)) Session.startPlay(a.key)
    }

    BackHandler(enabled = showStats) { showStats = false }

    Box(
        Modifier
            .fillMaxSize()
            .background(P.Black)
            .focusRequester(focus)
            .onPreviewKeyEvent { e ->
                if (adding) return@onPreviewKeyEvent false
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.nativeKeyEvent.keyCode) {
                    AKey.KEYCODE_DPAD_RIGHT -> { if (sel < games.lastIndex) sel++; true }
                    AKey.KEYCODE_DPAD_LEFT -> { if (sel > 0) sel--; true }
                    AKey.KEYCODE_BUTTON_R1 -> { sel = (sel + 5).coerceAtMost(games.lastIndex.coerceAtLeast(0)); true }
                    AKey.KEYCODE_BUTTON_L1 -> { sel = (sel - 5).coerceAtLeast(0); true }
                    AKey.KEYCODE_BUTTON_A, AKey.KEYCODE_DPAD_CENTER, AKey.KEYCODE_ENTER -> {
                        cur?.let { play(it) }
                        true
                    }
                    AKey.KEYCODE_BUTTON_B -> { if (showStats) showStats = false; true }
                    AKey.KEYCODE_BUTTON_Y -> { showStats = !showStats; true }
                    AKey.KEYCODE_BUTTON_X -> { adding = true; true }
                    AKey.KEYCODE_BUTTON_SELECT -> { Session.magicKey(ctx); true }
                    else -> false
                }
            }
            .focusable(),
    ) {
        // Latar: ikon game dipilih, dikabur besar.
        if (cur != null) {
            Box(Modifier.fillMaxSize().alpha(0.35f).blur(60.dp), contentAlignment = Alignment.Center) {
                AppIcon(cur, 420.dp)
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(P.Black.copy(alpha = 0.3f), P.Black.copy(alpha = 0.6f), P.Black)),
            ),
        )

        Column(Modifier.fillMaxSize()) {
            ModeBar(Mode.GAME) {
                val ping by rememberPing()
                Text("PING ${ping?.let { "${it}ms" } ?: "--"}", style = hud(12.sp, if ((ping ?: 999) < 80) P.Green else P.Amber))
                PadButton("+ TAMBAH (X)") { adding = true }
                PadButton("STATS (Y)", accent = showStats) { showStats = !showStats }
                PadButton("KELUAR") { Session.magicKey(ctx) }
            }

            if (games.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("LIBRARY KOSONG", style = hud(28.sp, P.White, FontWeight.Bold, 4.sp))
                        Spacer(Modifier.height(10.dp))
                        Text("Tambah game dari app yang dipasang.", style = hud(12.sp, P.Grey))
                        Spacer(Modifier.height(20.dp))
                        PadButton("+ TAMBAH GAME", accent = true) { adding = true }
                    }
                }
            } else {
                // Hero: maklumat game dipilih.
                cur?.let { Hero(it, Modifier.weight(1f).fillMaxWidth()) { play(it) } }
                Text(
                    "LIBRARY // ${games.size} GAME",
                    style = hud(11.sp, P.Red, FontWeight.Bold, 3.sp),
                    modifier = Modifier.padding(start = 32.dp, bottom = 6.dp),
                )
                LazyRow(
                    state = list,
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp),
                ) {
                    itemsIndexed(games, key = { _, a -> a.key }) { i, a ->
                        GameCard(a, i == sel) {
                            if (i == sel) play(a) else sel = i
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showStats,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            Box(
                Modifier
                    .width(400.dp)
                    .fillMaxHeight()
                    .background(P.Panel.copy(alpha = 0.97f))
                    .blockTouches(),
            ) {
                Box(Modifier.width(2.dp).fillMaxHeight().background(P.Red))
                StatsPanel(
                    all,
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 24.dp, end = 20.dp, top = 40.dp, bottom = 24.dp),
                )
            }
        }

        MagicCorner()

        if (adding) {
            AppPicker(
                title = "Tambah game ke library",
                apps = all,
                selected = Store.games,
                gamesFirst = true,
                onToggle = { Store.toggle(Store.games, it) },
                onClose = { adding = false },
            )
        }
    }
}

@Composable
private fun Hero(a: AppEntry, modifier: Modifier, onPlay: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val v = Usage.version
    Row(modifier.padding(horizontal = 40.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.hudFrame(len = 18.dp, stroke = 3.dp, border = null).padding(16.dp)) {
            AppIcon(a, 150.dp)
        }
        Spacer(Modifier.width(36.dp))
        Column(Modifier.weight(1f)) {
            Text(
                a.label.uppercase(),
                style = hud(40.sp, P.White, FontWeight.Bold, 3.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                HeroStat("MASA MAIN", fmtDur(Usage.total(a.key)))
                HeroStat("TERAKHIR", fmtAgo(Usage.last(a.key)))
                HeroStat("DILANCAR", "${Usage.launches(a.key)}x")
            }
            Spacer(Modifier.height(22.dp))
            Box(
                Modifier
                    .background(P.Red, Cut)
                    .clickable { onPlay() }
                    .padding(horizontal = 42.dp, vertical = 14.dp),
            ) {
                Text("▶  MAIN   (A)", style = hud(18.sp, P.Black, FontWeight.Bold, 3.sp))
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String) {
    Column {
        Text(label, style = hud(10.sp, P.Grey, spacing = 2.sp))
        Text(value, style = hud(15.sp, P.White, FontWeight.Bold))
    }
}

@Composable
private fun GameCard(a: AppEntry, selected: Boolean, onClick: () -> Unit) {
    val s by animateFloatAsState(if (selected) 1.08f else 1f, label = "card")
    Column(
        Modifier
            .scale(s)
            .size(width = 150.dp, height = 196.dp)
            .background(
                Brush.verticalGradient(listOf(if (selected) P.RedDim else P.Panel2, P.Panel)),
                Cut,
            )
            .border(if (selected) 2.dp else 1.dp, if (selected) P.Red else P.Line, Cut)
            .clickable { onClick() }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { AppIcon(a, 92.dp) }
        Text(
            a.label.uppercase(),
            style = hud(11.sp, if (selected) P.White else P.Grey, FontWeight.Bold, 1.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (selected) {
            Spacer(Modifier.height(4.dp))
            Box(Modifier.fillMaxWidth().height(2.dp).background(P.Red))
        } else {
            Spacer(Modifier.height(6.dp).background(Color.Transparent))
        }
    }
}

package com.ketick.padlauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Mod 01: Android biasa, dengan semua app, dock, carian dan Tetapan. */
@Composable
fun AndroidMode(all: List<AppEntry>) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    var actionFor by remember { mutableStateOf<AppEntry?>(null) }
    var settings by remember { mutableStateOf(false) }

    LaunchedEffect(Session.homeTick) {
        q = ""
        actionFor = null
        settings = false
    }

    val visible = remember(all, Store.hidden.toList()) { all.filter { it.key !in Store.hidden } }
    val shown = filterApps(visible, q)
    val dock = pick(all, Store.dock)

    Box(Modifier.fillMaxSize().background(P.Black)) {
        Column(Modifier.fillMaxSize()) {
            ModeBar(Mode.ANDROID) {
                PadButton("NOTIF") { Apps.expandNotifications(ctx) }
                PadButton("⚡ GAME") { Session.magicKey(ctx) }
                PadButton("TETAPAN") { settings = true }
                PadButton("KUNCI", accent = true) { Session.lock() }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val wide = maxWidth > maxHeight
                if (wide) {
                    Row(Modifier.fillMaxSize()) {
                        InfoPanel(Modifier.width(320.dp).fillMaxHeight().padding(20.dp))
                        Box(Modifier.width(1.dp).fillMaxHeight().background(P.Line))
                        AppArea(shown, q, { q = it }, { actionFor = it }, Modifier.weight(1f))
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        InfoPanel(Modifier.fillMaxWidth().padding(20.dp), compact = true)
                        AppArea(shown, q, { q = it }, { actionFor = it }, Modifier.weight(1f))
                    }
                }
            }
            if (dock.isNotEmpty()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(P.Line))
                LazyRow(
                    Modifier.fillMaxWidth().navigationBarsPadding().background(P.Panel),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                ) {
                    items(dock, key = { it.key }) { a ->
                        AppTile(a, 52.dp, 10.sp, onLong = { actionFor = a }) { Apps.launch(ctx, a.key) }
                    }
                }
            }
        }
        MagicCorner()
        actionFor?.let { AppActions(it) { actionFor = null } }
        if (settings) SettingsScreen(all) { settings = false }
    }
}

@Composable
private fun InfoPanel(modifier: Modifier, compact: Boolean = false) {
    val now by rememberClock()
    val sys by rememberSys(5000)
    Column(modifier) {
        Text(fmtTime(now), style = hud(if (compact) 56.sp else 72.sp, P.White, FontWeight.Bold, 2.sp))
        Text(fmtDate(now), style = hud(11.sp, P.Grey, spacing = 1.5.sp))
        Spacer(Modifier.height(16.dp))
        if (compact) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Text("BAT ${sys.batt}%", style = hud(11.sp, P.Grey))
                Text("RAM ${gb(sys.ramUsed)}/${gb(sys.ramTotal)}G", style = hud(11.sp, P.Grey))
                Text("NET ${sys.net}", style = hud(11.sp, P.Grey))
            }
        } else {
            Column(Modifier.background(P.Panel).hudFrame().padding(14.dp)) {
                StatBar("BATERI", "${sys.batt}%" + if (sys.charging) " +" else "", sys.batt / 100f)
                StatBar("RAM", "${gb(sys.ramUsed)}/${gb(sys.ramTotal)} GB", sys.ramUsed.toFloat() / sys.ramTotal)
                StatBar("STORAN", "${gb(sys.storUsed)}/${gb(sys.storTotal)} GB", sys.storUsed.toFloat() / sys.storTotal)
                StatRow("RANGKAIAN", sys.net)
            }
            Spacer(Modifier.height(16.dp))
            Text("Tekan lama app untuk dock, Game, Child, AI, sembunyi.", style = hud(10.sp, P.Grey, spacing = 0.sp))
            Text("Tarik bucu kanan atas = Magic Key.", style = hud(10.sp, P.Grey, spacing = 0.sp))
        }
    }
}

@Composable
private fun AppArea(
    apps: List<AppEntry>,
    q: String,
    onQ: (String) -> Unit,
    onLong: (AppEntry) -> Unit,
    modifier: Modifier,
) {
    val ctx = LocalContext.current
    Column(modifier.padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(14.dp))
        SearchField(q, "CARI APP...  (${apps.size})", Modifier.fillMaxWidth()) { onQ(it) }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(104.dp),
            contentPadding = PaddingValues(vertical = 10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(apps, key = { it.key }) { a ->
                AppTile(a, 56.dp, onLong = { onLong(a) }) {
                    if (Apps.launch(ctx, a.key)) onQ("")
                }
            }
        }
    }
}

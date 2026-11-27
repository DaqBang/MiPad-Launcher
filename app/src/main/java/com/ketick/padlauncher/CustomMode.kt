package com.ketick.padlauncher

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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

/** Mod CUSTOM: hanya app yang dipilih untuk mod ini. */
@Composable
fun CustomMode(all: List<AppEntry>, mode: Mode) {
    val ctx = LocalContext.current
    val keys = Store.appsOf(mode.id)
    val apps = pick(all, keys)
    var picking by remember { mutableStateOf(false) }
    val now by rememberClock()

    LaunchedEffect(Session.homeTick) { picking = false }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ModeBar(mode) {
                PadButton("+ APP") { picking = true }
                if (Store.firstOf(ModeType.GAME) != null) PadButton("⚡ GAME") { Session.magicKey(ctx) }
                PadButton("KUNCI", accent = true) { Session.lock() }
            }
            Column(Modifier.padding(horizontal = 32.dp, vertical = 20.dp)) {
                Text(fmtTime(now), style = hud(64.sp, P.White, FontWeight.Bold, 2.sp))
                Text(fmtDate(now), style = hud(12.sp, P.Grey, spacing = 1.5.sp))
            }
            if (apps.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("BELUM ADA APP", style = hud(22.sp, P.White, FontWeight.Bold, 3.sp))
                        Spacer(Modifier.height(14.dp))
                        PadButton("+ PILIH APP", accent = true) { picking = true }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(116.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
                ) {
                    items(apps, key = { it.key }) { a ->
                        AppTile(a, 64.dp, 12.sp) { Apps.launch(ctx, a.key) }
                    }
                }
            }
        }
        MagicCorner()
        if (picking) {
            AppPicker(
                title = "App untuk ${mode.name}",
                apps = all,
                selected = keys,
                onToggle = { Store.toggle(keys, it) },
                onClose = { picking = false },
            )
        }
    }
}

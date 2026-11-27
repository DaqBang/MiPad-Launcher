package com.ketick.padlauncher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    app: AppEntry,
    iconSize: Dp = 56.dp,
    labelSize: TextUnit = 11.sp,
    onLong: (() -> Unit)? = null,
    badge: String? = null,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .combinedClickable(onClick = onClick, onLongClick = onLong)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            AppIcon(app, iconSize)
            if (badge != null) {
                Text(
                    badge,
                    style = hud(8.sp, P.Black, FontWeight.Bold, 0.sp),
                    modifier = Modifier.align(Alignment.TopEnd).background(P.Red).padding(horizontal = 3.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            app.label,
            style = hud(labelSize, P.White, spacing = 0.3.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun SearchField(value: String, hint: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    Box(
        modifier
            .border(1.dp, P.Line, CutSmall)
            .background(P.Panel, CutSmall)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        if (value.isEmpty()) Text(hint, style = hud(13.sp, P.Grey))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = hud(13.sp, P.White),
            cursorBrush = SolidColor(P.Red),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Overlay skrin penuh dengan tajuk & butang TUTUP. Back pun menutup. */
@Composable
fun Overlay(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    BackHandler { onClose() }
    Column(
        Modifier
            .fillMaxSize()
            .background(P.Black)
            .blockTouches()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(width = 4.dp, height = 18.dp).background(P.Red))
            Spacer(Modifier.width(10.dp))
            Text(title.uppercase(), style = hud(15.sp, P.White, FontWeight.Bold, 2.sp), modifier = Modifier.weight(1f))
            PadButton("TUTUP", onClick = onClose)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(P.Line))
        Box(Modifier.fillMaxSize()) { content() }
    }
}

/** Pilih banyak app (untuk Game, Child, AI, sembunyi). */
@Composable
fun AppPicker(
    title: String,
    apps: List<AppEntry>,
    selected: List<String>,
    gamesFirst: Boolean = false,
    onToggle: (String) -> Unit,
    onClose: () -> Unit,
) {
    var q by remember { mutableStateOf("") }
    val sorted = remember(apps, gamesFirst) {
        if (gamesFirst) apps.sortedByDescending { it.isGame } else apps
    }
    val shown = filterApps(sorted, q)
    Overlay(title, onClose) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SearchField(q, "CARI APP...", Modifier.weight(1f)) { q = it }
                Spacer(Modifier.width(12.dp))
                Text("${selected.size} DIPILIH", style = hud(12.sp, P.Red, FontWeight.Bold))
            }
            if (gamesFirst) {
                Text("Tag GAME = dikesan sebagai game oleh Android.", style = hud(10.sp, P.Grey, spacing = 0.sp), modifier = Modifier.padding(top = 6.dp))
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(110.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(shown, key = { it.key }) { a ->
                    val on = a.key in selected
                    Box(
                        Modifier
                            .padding(4.dp)
                            .border(1.dp, if (on) P.Red else P.Line, CutSmall)
                            .background(if (on) P.RedDim else P.Black, CutSmall),
                    ) {
                        AppTile(a, 48.dp, badge = if (gamesFirst && a.isGame) "GAME" else null) { onToggle(a.key) }
                        if (on) {
                            Text("✓", style = hud(14.sp, P.Red, FontWeight.Bold), modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
                        }
                    }
                }
            }
        }
    }
}

/** Tindakan bila tekan lama app (mod Android). */
@Composable
fun AppActions(app: AppEntry, onClose: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler { onClose() }
    Box(
        Modifier
            .fillMaxSize()
            .background(P.Black.copy(alpha = 0.75f))
            .clickable(interactionSource = noRipple(), indication = null) { onClose() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 380.dp)
                .background(P.Panel, Cut)
                .hudFrame()
                .clickable(interactionSource = noRipple(), indication = null) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(app, 44.dp)
                Spacer(Modifier.width(12.dp))
                Text(app.label.uppercase(), style = hud(14.sp, P.White, FontWeight.Bold), maxLines = 2)
            }
            Spacer(Modifier.height(6.dp))
            ActionItem("DOCK", app.key in Store.dock) { Store.toggle(Store.dock, app.key) }
            ActionItem("GAME SPACE", app.key in Store.games) { Store.toggle(Store.games, app.key) }
            ActionItem("MOD CHILD", app.key in Store.childApps) { Store.toggle(Store.childApps, app.key) }
            ActionItem("MOD AI & CODING", app.key in Store.aiApps) { Store.toggle(Store.aiApps, app.key) }
            ActionItem("SEMBUNYI", app.key in Store.hidden) { Store.toggle(Store.hidden, app.key) }
            ActionItem("INFO APP", null) {
                Apps.info(ctx, app.key)
                onClose()
            }
        }
    }
}

/** Gestur tarik dari bucu kanan atas = Magic Key. */
@Composable
fun BoxScope.MagicCorner() {
    if (!Store.magicCorner) return
    val ctx = LocalContext.current
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .size(64.dp)
            .pointerInput(Unit) {
                var dist = 0f
                var fired = false
                detectDragGestures(
                    onDragStart = {
                        dist = 0f
                        fired = false
                    },
                    onDrag = { change, d ->
                        change.consume()
                        dist += kotlin.math.abs(d.x) + kotlin.math.abs(d.y)
                        if (!fired && dist > 120f) {
                            fired = true
                            Session.magicKey(ctx)
                        }
                    },
                )
            },
    ) {
        // Penanda halus di bucu.
        Box(Modifier.align(Alignment.TopEnd).size(width = 18.dp, height = 2.dp).background(P.RedDim))
        Box(Modifier.align(Alignment.TopEnd).size(width = 2.dp, height = 18.dp).background(P.RedDim))
    }
}

@Composable
private fun ActionItem(label: String, on: Boolean?, action: () -> Unit) {
    val text = if (on == null) label else label + if (on) "  [ON]" else "  [OFF]"
    PadButton(text, Modifier.fillMaxWidth(), accent = on == true) { action() }
}

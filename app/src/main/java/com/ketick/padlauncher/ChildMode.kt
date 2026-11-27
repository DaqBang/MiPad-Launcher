package com.ketick.padlauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

/** Mod 03: Child & Education. Hanya app yang ayah pilih. Tiada Tetapan, tiada Magic Key. */
@Composable
fun ChildMode(all: List<AppEntry>) {
    val ctx = LocalContext.current
    val apps = pick(all, Store.childApps)
    val now by rememberClock()
    @Suppress("UNUSED_VARIABLE") val v = Usage.version
    val left = Usage.childLeftMs()
    val limited = Store.childLimitMin > 0

    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val greet = when (hour) {
        in 5..11 -> "SELAMAT PAGI"
        in 12..13 -> "SELAMAT TENGAH HARI"
        in 14..18 -> "SELAMAT PETANG"
        else -> "SELAMAT MALAM"
    }
    val name = Store.childName.trim().uppercase()

    Box(Modifier.fillMaxSize().background(P.Black)) {
        Column(Modifier.fillMaxSize()) {
            ModeBar(Mode.CHILD) {
                PadButton("KELUAR", accent = true) { Session.lock() }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (name.isEmpty()) "$greet!" else "$greet, $name!",
                        style = hud(30.sp, P.White, FontWeight.Bold, 2.sp),
                    )
                    Text("JOM BELAJAR & BERMAIN", style = hud(13.sp, P.Red, spacing = 3.sp))
                }
                if (limited) TimeLeft(left)
            }

            if (apps.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "BELUM ADA APP.\nMinta ayah tambah app dalam Tetapan (mod Android).",
                        style = hud(16.sp, P.Grey),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(170.dp),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
                ) {
                    items(apps, key = { it.key }) { a ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .background(P.Panel, Cut)
                                .border(2.dp, P.Line, Cut)
                                .clickable { Apps.launch(ctx, a.key) }
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            AppIcon(a, 84.dp)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                a.label,
                                style = hud(16.sp, P.White, FontWeight.Bold, 0.5.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeLeft(left: Long) {
    val total = Store.childLimitMin * 60_000L
    val frac = (left.toFloat() / total).coerceIn(0f, 1f)
    val color = when {
        frac < 0.15f -> P.Red
        frac < 0.4f -> P.Amber
        else -> P.Green
    }
    Column(Modifier.width(260.dp).background(P.Panel, CutSmall).hudFrame(color).padding(14.dp)) {
        Text("BAKI MASA HARI INI", style = hud(10.sp, P.Grey, spacing = 2.sp))
        Text(fmtDur(left.coerceAtLeast(0)), style = hud(26.sp, color, FontWeight.Bold))
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).background(P.Line)) {
            Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(color))
        }
    }
}

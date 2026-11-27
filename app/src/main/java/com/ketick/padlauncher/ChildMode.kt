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
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

/** Lencana ikut jumlah bintang & streak belajar. */
fun badges(total: Int, streak: Int): List<String> = buildList {
    if (total >= 10) add("🥉 10★")
    if (total >= 50) add("🥈 50★")
    if (total >= 100) add("🥇 100★")
    if (total >= 250) add("🏆 250★")
    if (streak >= 3) add("🔥 3 HARI")
    if (streak >= 7) add("💎 7 HARI")
    if (streak >= 30) add("👑 30 HARI")
}

/** Mod 03: Child & Education. Hanya app yang ayah pilih. Tiada Tetapan, tiada Magic Key. */
@Composable
fun ChildMode(all: List<AppEntry>) {
    val ctx = LocalContext.current
    val accent = childAccent()
    val apps = pick(all, Store.childApps)
    val learn = apps.filter { !ChildGuard.isFun(it.key) }
    val fun_ = apps.filter { ChildGuard.isFun(it.key) }
    val now by rememberClock()
    @Suppress("UNUSED_VARIABLE") val v = Usage.version

    var quizFor by remember { mutableStateOf<AppEntry?>(null) }
    var bonusQuiz by remember { mutableStateOf(false) }
    var msgHidden by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Session.homeTick) {
        quizFor = null
        bonusQuiz = false
    }
    LaunchedEffect(info) {
        if (info != null) {
            kotlinx.coroutines.delay(2500)
            info = null
        }
    }

    fun open(a: AppEntry) {
        ChildGuard.appBlock(ctx, a)?.let {
            info = it
            return
        }
        if (ChildGuard.isFun(a.key) && Store.quizForFun && !ChildGuard.quizValid()) {
            quizFor = a
            return
        }
        Apps.launch(ctx, a.key)
    }

    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val greet = when (hour) {
        in 5..11 -> "SELAMAT PAGI"
        in 12..13 -> "SELAMAT TENGAH HARI"
        in 14..18 -> "SELAMAT PETANG"
        else -> "SELAMAT MALAM"
    }
    val name = Store.childName.trim().uppercase()
    val total = Usage.totalStars()
    val streak = Usage.learnStreak()

    Box(Modifier.fillMaxSize().background(P.Black)) {
        Column(Modifier.fillMaxSize()) {
            ModeBar(Mode.CHILD, accent) {
                if (Store.quizBonus && Usage.quizBonusCount() < 3) {
                    PadButton("KUIZ +10 MINIT (${3 - Usage.quizBonusCount()})") { bonusQuiz = true }
                }
                PadButton("KELUAR", accent = true) { Session.lock() }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(170.dp),
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding(),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Header(Store.childAvatar, if (name.isEmpty()) "$greet!" else "$greet, $name!", accent, total, streak)
                }
                if (Store.parentMsg.isNotBlank() && !msgHidden) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            Modifier.fillMaxWidth().background(P.Panel, Cut).hudFrame(accent).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("💌", style = hud(26.sp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("MESEJ DARI AYAH", style = hud(10.sp, accent, FontWeight.Bold, 2.sp))
                                Text(Store.parentMsg, style = hud(16.sp, P.White, spacing = 0.3.sp))
                            }
                            PadButton("OK") { msgHidden = true }
                        }
                    }
                }
                if (apps.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            "BELUM ADA APP.\nMinta ayah tambah app dalam Tetapan (mod Android).",
                            style = hud(16.sp, P.Grey),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(40.dp),
                        )
                    }
                }
                if (learn.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { Group("📚 BELAJAR", accent, "MASA BELAJAR HARI INI: ${fmtDur(Usage.learned())}") }
                    items(learn, key = { "l" + it.key }) { a -> ChildTile(a, accent, ChildGuard.appBlock(ctx, a), false) { open(a) } }
                }
                if (fun_.isNotEmpty()) {
                    val need = ChildGuard.learnNeededMs(ctx)
                    val sub = when {
                        need > 0 -> "BELAJAR ${fmtDur(need + 59_999)} LAGI UNTUK BUKA"
                        Store.quizForFun && !ChildGuard.quizValid() -> "JAWAB KUIZ UNTUK BUKA"
                        Store.quizForFun -> "TERBUKA ${fmtDur(Session.quizPassUntil - System.currentTimeMillis() + 59_999)} LAGI"
                        else -> "TERBUKA"
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) { Group("🎮 HIBURAN", accent, sub) }
                    items(fun_, key = { "f" + it.key }) { a ->
                        val block = ChildGuard.appBlock(ctx, a)
                        val needQuiz = Store.quizForFun && !ChildGuard.quizValid()
                        ChildTile(a, accent, block, block == null && needQuiz) { open(a) }
                    }
                }
            }
        }

        info?.let {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(40.dp).background(P.Panel, Cut).hudFrame(accent).padding(18.dp),
            ) { Text(it, style = hud(16.sp, P.White, FontWeight.Bold)) }
        }

        quizFor?.let { a ->
            QuizScreen(accent, "Kuiz untuk buka ${a.label}", onPass = {
                Session.quizPassUntil = System.currentTimeMillis() + ChildGuard.QUIZ_PASS_MS
                Usage.addQuiz()
                quizFor = null
                Apps.launch(ctx, a.key)
            }, onClose = { quizFor = null })
        }
        if (bonusQuiz) {
            QuizScreen(accent, "Kuiz bonus +10 minit", onPass = {
                Usage.addQuiz()
                Usage.addQuizBonus()
                bonusQuiz = false
                info = "+10 MINIT! TAHNIAH!"
            }, onClose = { bonusQuiz = false })
        }
    }
}

@Composable
private fun Header(avatar: String, greet: String, accent: Color, total: Int, streak: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.background(P.Panel, Cut).border(2.dp, accent, Cut).padding(14.dp),
            contentAlignment = Alignment.Center,
        ) { Text(avatar, style = hud(46.sp)) }
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(greet, style = hud(28.sp, P.White, FontWeight.Bold, 2.sp))
            Text("JOM BELAJAR & BERMAIN", style = hud(12.sp, accent, spacing = 3.sp))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("⭐ ${Usage.stars()} HARI INI · $total JUMLAH", style = hud(13.sp, P.Amber, FontWeight.Bold))
                Text("🔥 STREAK $streak HARI", style = hud(13.sp, P.White))
            }
            val b = badges(total, streak)
            if (b.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    b.forEach {
                        Text(
                            it,
                            style = hud(11.sp, P.Black, FontWeight.Bold, 0.5.sp),
                            modifier = Modifier.background(accent, CutSmall).padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
        TimeLeft(accent)
    }
}

@Composable
private fun Group(title: String, accent: Color, sub: String) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text(title, style = hud(18.sp, accent, FontWeight.Bold, 3.sp))
        Text(sub, style = hud(11.sp, P.Grey))
    }
}

@Composable
private fun ChildTile(a: AppEntry, accent: Color, block: String?, locked: Boolean, onClick: () -> Unit) {
    val left = ChildGuard.appLimitLeft(a.pkg)
    Box(
        Modifier
            .fillMaxWidth()
            .height(170.dp)
            .background(P.Panel, Cut)
            .border(2.dp, if (block == null && !locked) accent.copy(alpha = 0.5f) else P.Line, Cut)
            .clickable { onClick() },
    ) {
        Column(
            Modifier.fillMaxSize().padding(14.dp).alpha(if (block != null) 0.35f else 1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AppIcon(a, 84.dp)
            Spacer(Modifier.height(12.dp))
            Text(a.label, style = hud(16.sp, P.White, FontWeight.Bold, 0.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (left != Long.MAX_VALUE) {
                Text("BAKI ${fmtDur(left.coerceAtLeast(0) + 59_999)}", style = hud(10.sp, P.Grey))
            }
        }
        if (block != null || locked) {
            Text("🔒", style = hud(20.sp), modifier = Modifier.align(Alignment.TopEnd).padding(10.dp))
        }
    }
}

@Composable
private fun TimeLeft(accent: Color) {
    val lim = Store.todayLimit()
    val left = ChildGuard.effectiveLeft()
    if (left == Long.MAX_VALUE) return
    val total = if (lim > 0) (lim + Usage.bonusMin()) * 60_000L else left.coerceAtLeast(1)
    val frac = (left.toFloat() / total).coerceIn(0f, 1f)
    val color = when {
        left < 5 * 60_000L -> P.Red
        frac < 0.4f -> P.Amber
        else -> accent
    }
    Column(Modifier.width(260.dp).background(P.Panel, CutSmall).hudFrame(color).padding(14.dp)) {
        Text(if (left == Usage.childLeftMs()) "BAKI MASA HARI INI" else "SEBELUM WAKTU TIDUR", style = hud(10.sp, P.Grey, spacing = 2.sp))
        Text(fmtDur(left.coerceAtLeast(0) + 59_999), style = hud(26.sp, color, FontWeight.Bold))
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).background(P.Line)) {
            Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(color))
        }
    }
}

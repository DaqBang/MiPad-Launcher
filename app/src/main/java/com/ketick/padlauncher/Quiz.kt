package com.ketick.padlauncher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

data class Question(val text: String, val options: List<String>, val answer: Int)

/** Soalan matematik & perbendaharaan kata BM-English, ikut tahap 1-3. */
object QuizGen {
    private val words = listOf(
        "kucing" to "cat", "anjing" to "dog", "burung" to "bird", "ikan" to "fish",
        "rumah" to "house", "sekolah" to "school", "buku" to "book", "air" to "water",
        "matahari" to "sun", "bulan" to "moon", "bintang" to "star", "pokok" to "tree",
        "bunga" to "flower", "kereta" to "car", "merah" to "red", "biru" to "blue",
        "hijau" to "green", "kuning" to "yellow", "besar" to "big", "kecil" to "small",
        "makan" to "eat", "minum" to "drink", "tidur" to "sleep", "lari" to "run",
        "ibu" to "mother", "bapa" to "father", "kawan" to "friend", "guru" to "teacher",
        "epal" to "apple", "pisang" to "banana", "hujan" to "rain", "angin" to "wind",
        "gunung" to "mountain", "laut" to "sea", "tangan" to "hand", "kaki" to "leg",
        "mata" to "eye", "telinga" to "ear", "gembira" to "happy", "sedih" to "sad",
    )

    fun next(level: Int, r: Random = Random.Default): Question =
        if (r.nextInt(100) < 60) math(level, r) else vocab(r)

    private fun math(level: Int, r: Random): Question {
        val (text, ans) = when (level.coerceIn(1, 3)) {
            1 -> {
                if (r.nextBoolean()) {
                    val a = r.nextInt(1, 11)
                    val b = r.nextInt(1, 11)
                    "$a + $b = ?" to a + b
                } else {
                    val a = r.nextInt(5, 21)
                    val b = r.nextInt(1, a + 1)
                    "$a - $b = ?" to a - b
                }
            }
            2 -> when (r.nextInt(3)) {
                0 -> {
                    val a = r.nextInt(10, 60)
                    val b = r.nextInt(5, 40)
                    "$a + $b = ?" to a + b
                }
                1 -> {
                    val a = r.nextInt(30, 100)
                    val b = r.nextInt(5, a)
                    "$a - $b = ?" to a - b
                }
                else -> {
                    val a = r.nextInt(2, 6)
                    val b = r.nextInt(2, 11)
                    "$a × $b = ?" to a * b
                }
            }
            else -> when (r.nextInt(3)) {
                0 -> {
                    val a = r.nextInt(3, 13)
                    val b = r.nextInt(3, 13)
                    "$a × $b = ?" to a * b
                }
                1 -> {
                    val b = r.nextInt(2, 13)
                    val q = r.nextInt(2, 13)
                    "${b * q} ÷ $b = ?" to q
                }
                else -> {
                    val a = r.nextInt(100, 500)
                    val b = r.nextInt(50, 400)
                    "$a + $b = ?" to a + b
                }
            }
        }
        val opts = mutableSetOf(ans)
        while (opts.size < 4) {
            val d = r.nextInt(1, 6) * if (r.nextBoolean()) 1 else -1
            val o = ans + d
            if (o >= 0) opts.add(o)
        }
        val list = opts.shuffled(r)
        return Question(text, list.map { it.toString() }, list.indexOf(ans))
    }

    private fun vocab(r: Random): Question {
        val pick = words.shuffled(r).take(4)
        val toEn = r.nextBoolean()
        val q = pick[0]
        val text = if (toEn) "'${q.first.uppercase()}' DALAM ENGLISH?" else "'${q.second.uppercase()}' DALAM BAHASA MELAYU?"
        val opts = pick.map { if (toEn) it.second else it.first }.shuffled(r)
        val ans = if (toEn) q.second else q.first
        return Question(text, opts.map { it.uppercase() }, opts.indexOf(ans))
    }
}

/** Skrin kuiz: perlu 3 jawapan betul. */
@Composable
fun QuizScreen(accent: Color, title: String, onPass: () -> Unit, onClose: () -> Unit) {
    val need = 3
    var correct by remember { mutableIntStateOf(0) }
    var q by remember { mutableStateOf(QuizGen.next(Store.quizLevel)) }
    var feedback by remember { mutableStateOf<Boolean?>(null) }
    var picked by remember { mutableIntStateOf(-1) }

    BackHandler { onClose() }

    LaunchedEffect(feedback) {
        val f = feedback ?: return@LaunchedEffect
        delay(if (f) 700 else 1200)
        if (f && correct >= need) {
            onPass()
            return@LaunchedEffect
        }
        q = QuizGen.next(Store.quizLevel)
        picked = -1
        feedback = null
    }

    Box(
        Modifier.fillMaxSize().background(P.Black).blockTouches().systemBarsPadding().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.widthIn(max = 640.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title.uppercase(), style = hud(14.sp, accent, FontWeight.Bold, 3.sp), modifier = Modifier.weight(1f))
                PadButton("TUTUP") { onClose() }
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(need) { i ->
                    Text(if (i < correct) "★" else "☆", style = hud(36.sp, if (i < correct) P.Amber else P.Line))
                }
            }
            Spacer(Modifier.height(28.dp))
            Text(q.text, style = hud(38.sp, P.White, FontWeight.Bold, 2.sp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(30.dp))
            q.options.chunked(2).forEachIndexed { row, pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEachIndexed { col, opt ->
                        val idx = row * 2 + col
                        val bg = when {
                            feedback != null && idx == q.answer -> P.Green
                            feedback == false && idx == picked -> P.Red
                            else -> P.Panel
                        }
                        Box(
                            Modifier
                                .size(width = 260.dp, height = 84.dp)
                                .background(bg, Cut)
                                .border(2.dp, if (bg == P.Panel) accent else bg, Cut)
                                .clickable(enabled = feedback == null) {
                                    picked = idx
                                    val ok = idx == q.answer
                                    if (ok) correct++
                                    feedback = ok
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(opt, style = hud(24.sp, if (bg == P.Panel) P.White else P.Black, FontWeight.Bold))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                when (feedback) {
                    true -> "BETUL! HEBAT!"
                    false -> "HAMPIR! CUBA SOALAN LAIN"
                    null -> "JAWAB $need SOALAN BETUL"
                },
                style = hud(16.sp, if (feedback == false) P.Red else accent, FontWeight.Bold, 2.sp),
            )
        }
    }
}

package com.ketick.padlauncher

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Animasi "boot" ~1.4s setiap kali masuk/tukar mod. */
@Composable
fun BootAnim(mode: Mode, onDone: () -> Unit) {
    val p = remember(mode) { Animatable(0f) }
    LaunchedEffect(mode) {
        p.snapTo(0f)
        p.animateTo(1f, tween(1400, easing = LinearEasing))
        onDone()
    }
    val t = p.value
    // Fasa: 0-0.35 garis buka, 0.35-0.8 teks + bar, 0.8-1 pudar keluar.
    val fadeOut = if (t > 0.8f) 1f - (t - 0.8f) / 0.2f else 1f
    val open = (t / 0.35f).coerceIn(0f, 1f)
    val textP = ((t - 0.3f) / 0.45f).coerceIn(0f, 1f)

    Box(
        Modifier
            .fillMaxSize()
            .alpha(fadeOut)
            .background(P.Black)
            .blockTouches(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2
            val half = size.width / 2 * open
            // Garis tengah merah terbuka dari tengah.
            drawLine(P.Red, Offset(size.width / 2 - half, cy), Offset(size.width / 2 + half, cy), 3f)
            // Garis imbasan bergerak ke atas dan bawah.
            val off = size.height * 0.4f * open
            drawLine(P.RedDim, Offset(0f, cy - off), Offset(size.width, cy - off), 2f)
            drawLine(P.RedDim, Offset(0f, cy + off), Offset(size.width, cy + off), 2f)
            // Grid halus.
            val step = 48f
            var x = 0f
            while (x < size.width) {
                drawLine(P.Line.copy(alpha = 0.35f * open), Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            // Bucu.
            val l = 60f * open
            val m = 40f
            listOf(
                Offset(m, m) to Offset(1f, 1f),
                Offset(size.width - m, m) to Offset(-1f, 1f),
                Offset(m, size.height - m) to Offset(1f, -1f),
                Offset(size.width - m, size.height - m) to Offset(-1f, -1f),
            ).forEach { (o, d) ->
                drawLine(P.Red, o, Offset(o.x + l * d.x, o.y), 4f)
                drawLine(P.Red, o, Offset(o.x, o.y + l * d.y), 4f)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("PAD OS // MOD ${mode.code}", style = hud(13.sp, P.Grey, spacing = 4.sp), modifier = Modifier.alpha(textP))
            Spacer(Modifier.height(16.dp))
            val full = mode.label
            val n = (full.length * textP).toInt()
            Text(
                full.take(n) + if (n < full.length) "_" else "",
                style = hud(44.sp, P.White, FontWeight.Bold, 6.sp),
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            Spacer(Modifier.height(22.dp))
            Box(Modifier.width(320.dp).height(4.dp).background(P.Line)) {
                Box(Modifier.fillMaxWidth(textP).height(4.dp).background(P.Red))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (textP < 1f) "MEMUATKAN ${(textP * 100).toInt()}%" else "SEDIA",
                style = hud(11.sp, P.Red, spacing = 3.sp),
            )
        }
    }
}

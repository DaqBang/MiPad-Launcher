package com.ketick.padlauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Palet: hitam, aksen merah, garis tajam. */
object P {
    val Black = Color(0xFF000000)
    val Panel = Color(0xFF0B0B0E)
    val Panel2 = Color(0xFF141418)
    val Red = Color(0xFFFF1F3D)
    val RedDim = Color(0xFF4A0912)
    val White = Color(0xFFEDEDED)
    val Grey = Color(0xFF7C7C84)
    val Line = Color(0xFF27272D)
    val Green = Color(0xFF3DFF8B)
    val Amber = Color(0xFFFFB020)
}

fun hud(
    size: TextUnit = 14.sp,
    color: Color = P.White,
    weight: FontWeight = FontWeight.Normal,
    spacing: TextUnit = 1.5.sp,
) = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = size,
    color = color,
    fontWeight = weight,
    letterSpacing = spacing,
)

val Cut = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
val CutSmall = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp)

@Composable
fun PadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary = P.Red, background = P.Black, surface = P.Panel),
        content = content,
    )
}

/** Bingkai HUD: garis nipis + bucu merah. */
fun Modifier.hudFrame(
    accent: Color = P.Red,
    len: Dp = 12.dp,
    stroke: Dp = 2.dp,
    border: Color? = P.Line,
): Modifier = drawWithContent {
    drawContent()
    val s = stroke.toPx()
    val l = len.toPx()
    val w = size.width
    val h = size.height
    border?.let { drawRect(it, style = Stroke(1f)) }
    drawLine(accent, Offset(0f, 0f), Offset(l, 0f), s)
    drawLine(accent, Offset(0f, 0f), Offset(0f, l), s)
    drawLine(accent, Offset(w, 0f), Offset(w - l, 0f), s)
    drawLine(accent, Offset(w, 0f), Offset(w, l), s)
    drawLine(accent, Offset(0f, h), Offset(l, h), s)
    drawLine(accent, Offset(0f, h), Offset(0f, h - l), s)
    drawLine(accent, Offset(w, h), Offset(w - l, h), s)
    drawLine(accent, Offset(w, h), Offset(w, h - l), s)
}

/** Serap semua sentuhan (untuk overlay). */
fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent()
    }
}

@Composable
fun PadButton(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val bg = if (accent) P.Red else P.Panel2
    val fg = when {
        !enabled -> P.Grey
        accent -> P.Black
        else -> P.White
    }
    Box(
        modifier
            .background(bg, CutSmall)
            .border(1.dp, if (accent) P.Red else P.Line, CutSmall)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = hud(12.sp, fg, FontWeight.Bold))
    }
}

/** Suis on/off gaya HUD. */
@Composable
fun HudToggle(label: String, value: Boolean, desc: String? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!value) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(label, style = hud(13.sp))
            if (desc != null) Text(desc, style = hud(10.sp, P.Grey, spacing = 0.5.sp))
        }
        Box(
            Modifier
                .size(width = 54.dp, height = 24.dp)
                .border(1.dp, if (value) P.Red else P.Line, CutSmall)
                .background(if (value) P.RedDim else P.Panel, CutSmall),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (value) "ON" else "OFF", style = hud(11.sp, if (value) P.Red else P.Grey, FontWeight.Bold))
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Row(Modifier.padding(top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 4.dp, height = 14.dp).background(P.Red))
        Spacer(Modifier.width(8.dp))
        Text(text.uppercase(), style = hud(12.sp, P.Red, FontWeight.Bold, 2.sp))
    }
}

/** Bar atas setiap mod: kod mod, nama, jam, bateri, butang tambahan. */
@Composable
fun ModeBar(mode: Mode, accent: Color = P.Red, actions: @Composable () -> Unit) {
    val now by rememberClock()
    val batt by rememberBattery()
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(mode.code, style = hud(13.sp, P.Black, FontWeight.Bold), modifier = Modifier.background(accent).padding(horizontal = 6.dp, vertical = 2.dp))
        Text("// ${mode.label}", style = hud(14.sp, P.White, FontWeight.Bold, 2.sp))
        Spacer(Modifier.weight(1f))
        actions()
        Text(fmtTime(now), style = hud(13.sp, P.Grey))
        Text("${batt.pct}%" + if (batt.charging) "+" else "", style = hud(13.sp, if (batt.pct <= 15) P.Red else P.Grey))
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(P.Line))
}

@Composable
fun noRipple() = remember { MutableInteractionSource() }

/** Warna aksen pilihan anak. */
val ChildAccents = listOf(
    "MERAH" to P.Red,
    "BIRU" to Color(0xFF2F9BFF),
    "HIJAU" to P.Green,
    "KUNING" to P.Amber,
    "UNGU" to Color(0xFFB45CFF),
    "PINK" to Color(0xFFFF5CA8),
)

val ChildAvatars = listOf("🦁", "🐱", "🐼", "🦊", "🐸", "🐧", "🐯", "🦄", "🚀", "⚽")

fun childAccent(): Color = ChildAccents.getOrNull(Store.childAccent)?.second ?: P.Red

/** Nilai nombor dengan butang - dan +. */
@Composable
fun Stepper(label: String, value: Int, range: IntRange, step: Int = 1, format: (Int) -> String = { it.toString() }, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = hud(12.sp), modifier = Modifier.weight(1f))
        PadButton("-", enabled = value - step >= range.first) { onChange((value - step).coerceIn(range)) }
        Text(
            format(value),
            style = hud(13.sp, P.Red, FontWeight.Bold),
            modifier = Modifier.width(110.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        PadButton("+", enabled = value + step <= range.last) { onChange((value + step).coerceIn(range)) }
    }
}

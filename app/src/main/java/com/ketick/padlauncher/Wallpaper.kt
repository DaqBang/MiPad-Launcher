package com.ketick.padlauncher

import android.content.Context
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.random.Random

/** Gambar wallpaper sendiri, satu fail setiap mod / skrin PIN. */
object WallImage {
    private fun file(ctx: Context, id: String) = File(ctx.filesDir, "wall_$id.img")

    fun exists(ctx: Context, id: String) = file(ctx, id).exists()

    suspend fun import(ctx: Context, id: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val input = ctx.contentResolver.openInputStream(uri) ?: error("no stream")
            input.use { inp -> file(ctx, id).outputStream().use { inp.copyTo(it) } }
            true
        }.getOrDefault(false)
    }

    fun delete(ctx: Context, id: String) {
        file(ctx, id).delete()
    }

    /** Nyahkod dengan saiz dikecilkan ikut skrin. ImageDecoder ikut orientasi EXIF. */
    suspend fun load(ctx: Context, id: String): ImageBitmap? = withContext(Dispatchers.IO) {
        val f = file(ctx, id)
        if (!f.exists()) return@withContext null
        runCatching {
            val dm = ctx.resources.displayMetrics
            val maxSide = maxOf(dm.widthPixels, dm.heightPixels)
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(f)) { dec, info, _ ->
                var sample = 1
                while (maxOf(info.size.width, info.size.height) / (sample * 2) >= maxSide) sample *= 2
                dec.setTargetSampleSize(sample)
                dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }.asImageBitmap()
        }.getOrNull()
    }
}

/** Latar untuk mod / skrin PIN, ikut tetapan. */
@Composable
fun WallpaperLayer(id: String, modifier: Modifier = Modifier.fillMaxSize()) {
    val ctx = LocalContext.current
    val preset = Store.wallOf(id)
    val accent = if (Store.modeById(id)?.type == ModeType.CHILD) childAccent() else P.Red
    Box(modifier.background(P.Black).clipToBounds()) {
        when (preset) {
            WallPreset.BLACK -> Unit
            WallPreset.IMAGE -> {
                val bmp by produceState<ImageBitmap?>(null, id, Store.wallVersion) { value = WallImage.load(ctx, id) }
                bmp?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            }
            else -> Canvas(Modifier.fillMaxSize()) { drawPreset(preset, accent) }
        }
        val dim = Store.dimOf(id)
        if (preset != WallPreset.BLACK && dim > 0) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim / 100f)))
        }
    }
}

private fun DrawScope.drawPreset(p: WallPreset, accent: Color) {
    val w = size.width
    val h = size.height
    when (p) {
        WallPreset.GRID -> {
            drawRect(Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent), Offset(w * 0.85f, h * 0.1f), w * 0.6f))
            drawRect(Brush.radialGradient(listOf(accent.copy(alpha = 0.12f), Color.Transparent), Offset(w * 0.1f, h * 0.95f), w * 0.5f))
            val step = 56f
            var x = 0f
            while (x < w) {
                drawLine(P.Line.copy(alpha = 0.6f), Offset(x, 0f), Offset(x, h), 1f)
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(P.Line.copy(alpha = 0.6f), Offset(0f, y), Offset(w, y), 1f)
                y += step
            }
            // Titik silang beraksen.
            val r = Random(11)
            repeat(40) {
                val cx = (r.nextInt((w / step).toInt() + 1)) * step
                val cy = (r.nextInt((h / step).toInt() + 1)) * step
                drawLine(accent.copy(alpha = 0.7f), Offset(cx - 6, cy), Offset(cx + 6, cy), 2f)
                drawLine(accent.copy(alpha = 0.7f), Offset(cx, cy - 6), Offset(cx, cy + 6), 2f)
            }
        }
        WallPreset.SPEED -> {
            drawRect(Brush.linearGradient(listOf(Color(0xFF1A0006), P.Black, Color(0xFF0A0A0A)), Offset.Zero, Offset(w, h)))
            val r = Random(23)
            repeat(70) {
                val y = r.nextFloat() * h
                val x = r.nextFloat() * w
                val len = 80f + r.nextFloat() * 420f
                val a = 0.15f + r.nextFloat() * 0.6f
                drawLine(accent.copy(alpha = a), Offset(x, y), Offset(x + len, y - len * 0.35f), 1f + r.nextFloat() * 3f)
            }
            drawRect(Brush.radialGradient(listOf(accent.copy(alpha = 0.25f), Color.Transparent), Offset(w * 0.5f, h * 1.1f), w * 0.7f))
        }
        WallPreset.STARS -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0B1030), Color(0xFF140A2A), P.Black)))
            val r = Random(5)
            val colors = listOf(accent, P.Amber, Color(0xFF2F9BFF), Color(0xFFFF5CA8), P.Green, Color.White)
            repeat(140) {
                val c = colors[r.nextInt(colors.size)]
                drawCircle(c.copy(alpha = 0.3f + r.nextFloat() * 0.7f), 1f + r.nextFloat() * 3.5f, Offset(r.nextFloat() * w, r.nextFloat() * h))
            }
            // Planet besar.
            drawCircle(accent.copy(alpha = 0.35f), h * 0.18f, Offset(w * 0.86f, h * 0.22f))
            drawCircle(Color(0xFF2F9BFF).copy(alpha = 0.25f), h * 0.09f, Offset(w * 0.12f, h * 0.78f))
        }
        WallPreset.CODE -> {
            val r = Random(42)
            val lineH = 22f
            var y = 30f
            var indent = 0
            while (y < h) {
                if (r.nextInt(5) == 0) indent = (indent + if (r.nextBoolean()) 1 else -1).coerceIn(0, 4)
                var x = 40f + indent * 36f
                val tokens = 1 + r.nextInt(5)
                repeat(tokens) {
                    val tw = 20f + r.nextFloat() * 110f
                    val c = when (r.nextInt(4)) {
                        0 -> accent
                        1 -> P.Green
                        2 -> Color(0xFF2F9BFF)
                        else -> P.Grey
                    }
                    drawRect(c.copy(alpha = 0.22f), Offset(x, y), Size(tw, 8f))
                    x += tw + 12f
                }
                y += lineH
            }
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, P.Black.copy(alpha = 0.7f)), startX = w * 0.4f))
        }
        else -> Unit
    }
}

/** Pilih wallpaper untuk satu mod / skrin PIN. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WallpaperPicker(id: String, title: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                if (WallImage.import(ctx, id, uri)) {
                    Store.edit { walls[id] = WallPreset.IMAGE }
                    Store.wallVersion++
                } else {
                    Apps.toast(ctx, "GAGAL BACA GAMBAR")
                }
            }
        }
    }
    Overlay("Wallpaper: $title", onClose) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 720.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).border(1.dp, P.Line)) {
                    WallpaperLayer(id)
                    Text(
                        "PRATONTON",
                        style = hud(11.sp, P.White, FontWeight.Bold, 3.sp),
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    )
                }
                SectionTitle("Preset")
                val cur = Store.wallOf(id)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WallPreset.entries.filter { it != WallPreset.IMAGE }.forEach { p ->
                        val def = p == Store.defaultWall(id)
                        PadButton(p.label + if (def) " ★" else "", accent = cur == p) { Store.edit { walls[id] = p } }
                    }
                }
                Text("★ = sesuai dengan mod ini", style = hud(10.sp, P.Grey, spacing = 0.sp), modifier = Modifier.padding(top = 6.dp))
                SectionTitle("Gambar sendiri")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PadButton("PILIH DARI GALERI", accent = cur == WallPreset.IMAGE) {
                        pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    if (WallImage.exists(ctx, id) && cur != WallPreset.IMAGE) {
                        PadButton("GUNA GAMBAR TADI") { Store.edit { walls[id] = WallPreset.IMAGE } }
                    }
                }
                SectionTitle("Kegelapan")
                Stepper("GELAPKAN", Store.dimOf(id), 0..90, 10, { "$it%" }) { d -> Store.edit { wallDim[id] = d } }
                Text("Gelap lebih tinggi = teks & ikon lebih jelas.", style = hud(10.sp, P.Grey, spacing = 0.sp))
                Spacer(Modifier.height(10.dp))
                PadButton("RESET KE LALAI") {
                    Store.resetWall(id)
                    WallImage.delete(ctx, id)
                    Store.wallVersion++
                }
            }
        }
    }
}

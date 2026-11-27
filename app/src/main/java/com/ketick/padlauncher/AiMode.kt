package com.ketick.padlauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Mod 04: AI & Coding. App pilihan + pautan pantas + nota. */
@Composable
fun AiMode(all: List<AppEntry>) {
    val ctx = LocalContext.current
    val apps = pick(all, Store.aiApps)
    var picking by remember { mutableStateOf(false) }
    var addLink by remember { mutableStateOf(false) }

    LaunchedEffect(Session.homeTick) {
        picking = false
        addLink = false
    }

    Box(Modifier.fillMaxSize().background(P.Black)) {
        Column(Modifier.fillMaxSize()) {
            ModeBar(Mode.AI) {
                PadButton("+ APP") { picking = true }
                PadButton("⚡ GAME") { Session.magicKey(ctx) }
                PadButton("KUNCI", accent = true) { Session.lock() }
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()) {
                val wide = maxWidth > maxHeight
                if (wide) {
                    Row(Modifier.fillMaxSize()) {
                        AiApps(apps, Modifier.weight(1f).fillMaxHeight()) { picking = true }
                        Box(Modifier.width(1.dp).fillMaxHeight().background(P.Line))
                        SidePanel(Modifier.width(380.dp).fillMaxHeight()) { addLink = true }
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        AiApps(apps, Modifier.weight(1f).fillMaxWidth()) { picking = true }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(P.Line))
                        SidePanel(Modifier.weight(1f).fillMaxWidth()) { addLink = true }
                    }
                }
            }
        }
        MagicCorner()
        if (picking) {
            AppPicker(
                title = "App untuk mod AI & Coding",
                apps = all,
                selected = Store.aiApps,
                onToggle = { Store.toggle(Store.aiApps, it) },
                onClose = { picking = false },
            )
        }
        if (addLink) AddLink { addLink = false }
    }
}

@Composable
private fun AiApps(apps: List<AppEntry>, modifier: Modifier, onAdd: () -> Unit) {
    val ctx = LocalContext.current
    Column(modifier.padding(20.dp)) {
        SectionTitle("Workspace")
        if (apps.isEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text("Belum ada app. Contoh: Termux, Claude, GitHub, Acode.", style = hud(12.sp, P.Grey, spacing = 0.sp))
            Spacer(Modifier.height(12.dp))
            PadButton("+ PILIH APP", accent = true) { onAdd() }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(220.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(apps, key = { it.key }) { a ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(P.Panel, CutSmall)
                            .border(1.dp, P.Line, CutSmall)
                            .clickable { Apps.launch(ctx, a.key) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIcon(a, 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.label, style = hud(14.sp, P.White, FontWeight.Bold, 0.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(a.pkg, style = hud(9.sp, P.Grey, spacing = 0.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(">", style = hud(16.sp, P.Red, FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun SidePanel(modifier: Modifier, onAddLink: () -> Unit) {
    val ctx = LocalContext.current
    val sys by rememberSys(3000)
    var notes by remember { mutableStateOf(Store.aiNotes) }
    // Simpan nota 1s selepas berhenti menaip.
    LaunchedEffect(notes) {
        delay(1000)
        if (notes != Store.aiNotes) Store.edit { aiNotes = notes }
    }

    Column(modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
        SectionTitle("Pautan pantas")
        Store.aiLinks.toList().forEach { item ->
            val label = item.substringBefore("|")
            val url = item.substringAfter("|")
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .background(P.Panel, CutSmall)
                    .clickable { Apps.openUrl(ctx, url) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(label.uppercase(), style = hud(12.sp, P.White, FontWeight.Bold))
                    Text(url, style = hud(9.sp, P.Grey, spacing = 0.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    "✕",
                    style = hud(14.sp, P.Grey),
                    modifier = Modifier.clickable { Store.edit { aiLinks.remove(item) } }.padding(6.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        PadButton("+ PAUTAN") { onAddLink() }

        SectionTitle("Nota")
        BasicTextField(
            value = notes,
            onValueChange = { notes = it },
            textStyle = hud(12.sp, P.White, spacing = 0.sp),
            cursorBrush = SolidColor(P.Red),
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(P.Panel)
                .border(1.dp, P.Line)
                .padding(12.dp),
        )

        SectionTitle("Sistem")
        StatBar("RAM", "${gb(sys.ramUsed)}/${gb(sys.ramTotal)} GB", sys.ramUsed.toFloat() / sys.ramTotal)
        StatBar("STORAN", "${gb(sys.storUsed)}/${gb(sys.storTotal)} GB", sys.storUsed.toFloat() / sys.storTotal)
        StatRow("RANGKAIAN", sys.net)
    }
}

@Composable
private fun AddLink(onClose: () -> Unit) {
    var label by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    Overlay("Tambah pautan", onClose) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SearchField(label, "NAMA (contoh: LLM Hub)", Modifier.fillMaxWidth()) { label = it.replace("|", "").replace("\n", "") }
            SearchField(url, "URL (contoh: github.com/DaqBang)", Modifier.fillMaxWidth()) { url = it.trim().replace("\n", "") }
            PadButton("SIMPAN", accent = true, enabled = label.isNotBlank() && url.isNotBlank()) {
                Store.edit { aiLinks.add("${label.trim()}|$url") }
                onClose()
            }
        }
    }
}

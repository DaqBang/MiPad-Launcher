package com.ketick.padlauncher

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Tetapan: hanya boleh dibuka dari mod Android. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(all: List<AppEntry>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var pinFor by remember { mutableStateOf<Mode?>(null) }
    var picker by remember { mutableStateOf<Pair<String, SnapshotStateList<String>>?>(null) }
    var childSettings by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var newMode by remember { mutableStateOf<Mode?>(null) }
    var wallFor by remember { mutableStateOf<Pair<String, String>?>(null) }
    var overlayOk by remember { mutableStateOf(Settings.canDrawOverlays(ctx)) }

    Box(Modifier.fillMaxSize()) {
        Overlay("Tetapan", onClose) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                ) {
                    SectionTitle("Mod (${Store.modes.size})")
                    Store.modes.toList().forEach { m ->
                        androidx.compose.runtime.key(m.id) {
                            ModeRow(m, onPin = { pinFor = m }, onWall = { wallFor = m.id to m.name })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PadButton("+ TAMBAH MOD", accent = true) { adding = true }
                        PadButton("WALLPAPER SKRIN PIN") { wallFor = LOCK_ID to "SKRIN PIN" }
                    }

                    SectionTitle("Child & Education")
                    @Suppress("UNUSED_VARIABLE") val v = Usage.version
                    Text(
                        "HARI INI: ${fmtDur(Usage.childUsed())} DIGUNA · HAD ${if (Store.todayLimit() == 0) "TIADA" else "${Store.todayLimit() + Usage.bonusMin()}m"} · ⭐ ${Usage.stars()}",
                        style = hud(11.sp, P.Grey),
                    )
                    Spacer(Modifier.height(8.dp))
                    PadButton("TETAPAN CHILD & LAPORAN", accent = true) { childSettings = true }

                    SectionTitle("Game Space & AI")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PadButton("LIBRARY GAME (${Store.games.size})") { picker = "Library Game Space" to Store.games }
                        PadButton("APP AI & CODING (${Store.aiApps.size})") { picker = "App untuk mod AI & Coding" to Store.aiApps }
                        PadButton("APP DISEMBUNYI (${Store.hidden.size})") { picker = "Sembunyi dari mod Android" to Store.hidden }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("SASARAN PING (host:port)", style = hud(11.sp, P.Grey))
                    Spacer(Modifier.height(6.dp))
                    SearchField(Store.pingHost, "8.8.8.8:53", Modifier.fillMaxWidth()) { v ->
                        Store.edit { pingHost = v.trim() }
                    }

                    SectionTitle("Magic Key")
                    HudToggle("GESTUR BUCU", Store.magicCorner, "Tarik dari bucu kanan atas untuk ke Game Space") {
                        Store.edit { magicCorner = it }
                    }
                    HudToggle("AUTO BILA CONTROLLER DISAMBUNG", Store.magicController, "Tidak aktif dalam mod Child") {
                        Store.edit { magicController = it }
                    }
                    Text(
                        "Tile Quick Settings: tarik panel atas > edit (pensel) > seret tile MAGIC KEY ke atas.",
                        style = hud(10.sp, P.Grey, spacing = 0.sp),
                    )

                    SectionTitle("Paparan & kunci")
                    HudToggle("ANIMASI BOOT", Store.bootAnim, "Main setiap kali masuk/tukar mod") {
                        Store.edit { bootAnim = it }
                    }
                    HudToggle("KUNCI BILA SKRIN PADAM", Store.lockOnScreenOff, "Disyorkan ON") {
                        Store.edit { lockOnScreenOff = it }
                    }

                    SectionTitle("Kebenaran")
                    Text(
                        if (overlayOk) "PAPAR ATAS APP LAIN: OK" else "PAPAR ATAS APP LAIN: BELUM. Perlu untuk kunci auto & had masa anak.",
                        style = hud(11.sp, if (overlayOk) P.Green else P.Amber, spacing = 0.sp),
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PadButton("PAPAR ATAS APP LAIN") {
                            Apps.openOverlaySettings(ctx)
                            overlayOk = Settings.canDrawOverlays(ctx)
                        }
                        PadButton("KEBENARAN XIAOMI") { Apps.selfInfo(ctx) }
                        PadButton("LAUNCHER LALAI") { Apps.openHomeSettings(ctx) }
                        PadButton("SETTINGS ANDROID") { Apps.openSystemSettings(ctx) }
                    }
                    Text(
                        "Xiaomi: dalam Info App > Kebenaran lain, ON 'Papar tetingkap timbul semasa berjalan di latar belakang'. Juga set Autostart ON dan Penjimat bateri = Tiada sekatan.",
                        style = hud(10.sp, P.Grey, spacing = 0.sp),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    Spacer(Modifier.height(40.dp))
                }
            }
        }

        if (childSettings) ChildSettings(all) { childSettings = false }
        picker?.let { (title, list) ->
            AppPicker(
                title = title,
                apps = all,
                selected = list,
                gamesFirst = list === Store.games,
                onToggle = { Store.toggle(list, it) },
                onClose = { picker = null },
            )
        }
        pinFor?.let { m ->
            PinSetupFlow(listOf(m), onDone = { pinFor = null }, onCancel = { pinFor = null })
        }
        wallFor?.let { (id, name) -> WallpaperPicker(id, name) { wallFor = null } }
        if (adding) AddModeOverlay(onPick = { t ->
            adding = false
            newMode = Store.addMode(t)
        }, onClose = { adding = false })
        // Mod baru mesti ada PIN; batal = buang semula.
        newMode?.let { m ->
            PinSetupFlow(listOf(m), onDone = { newMode = null }, onCancel = {
                Store.removeMode(m.id)
                newMode = null
            })
        }
    }
}

@Composable
private fun ModeRow(m: Mode, onPin: () -> Unit, onWall: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    var name by remember(m.id) { mutableStateOf(m.name) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .background(P.Panel, CutSmall)
            .border(1.dp, P.Line, CutSmall)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                m.code,
                style = hud(13.sp, P.Black, FontWeight.Bold),
                modifier = Modifier.background(P.Red).padding(horizontal = 6.dp, vertical = 2.dp),
            )
            Spacer(Modifier.width(10.dp))
            SearchField(name, "NAMA MOD", Modifier.weight(1f)) {
                name = it.take(20)
                if (name.isNotBlank()) Store.renameMode(m.id, name.uppercase())
            }
            Spacer(Modifier.width(10.dp))
            Text(m.type.name, style = hud(10.sp, P.Grey))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PadButton(if (Store.pinHash[m.id] == null) "SET PIN!" else "TUKAR PIN", accent = Store.pinHash[m.id] == null) { onPin() }
            PadButton("WALLPAPER: ${Store.wallOf(m.id).label}") { onWall() }
            Spacer(Modifier.weight(1f))
            if (m.type != ModeType.ANDROID) {
                if (confirm) {
                    PadButton("BATAL") { confirm = false }
                    PadButton("SAH BUANG", accent = true) { Store.removeMode(m.id) }
                } else {
                    PadButton("BUANG") { confirm = true }
                }
            }
        }
        if (confirm) {
            Text(
                "PIN, wallpaper" + (if (m.type == ModeType.CUSTOM) " & senarai app" else "") + " mod ini akan dipadam.",
                style = hud(10.sp, P.Amber, spacing = 0.sp),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun AddModeOverlay(onPick: (ModeType) -> Unit, onClose: () -> Unit) {
    Overlay("Tambah mod", onClose) {
        Column(Modifier.fillMaxWidth().padding(24.dp)) {
            Store.addableTypes().forEach { t ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .background(P.Panel, CutSmall)
                        .border(1.dp, P.Line, CutSmall)
                        .clickable { onPick(t) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(t.defName, style = hud(15.sp, P.White, FontWeight.Bold, 2.sp))
                        Text(t.desc, style = hud(11.sp, P.Grey, spacing = 0.sp))
                    }
                    Text("+", style = hud(22.sp, P.Red, FontWeight.Bold))
                }
            }
            Text(
                "Game, Child & AI hanya satu setiap satu. CUSTOM boleh banyak.",
                style = hud(10.sp, P.Grey, spacing = 0.sp),
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

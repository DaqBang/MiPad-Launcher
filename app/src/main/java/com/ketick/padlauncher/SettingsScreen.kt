package com.ketick.padlauncher

import android.provider.Settings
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
                    SectionTitle("PIN setiap mod")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Mode.entries.forEach { m -> PadButton("TUKAR PIN ${m.code} ${m.short}") { pinFor = m } }
                    }

                    SectionTitle("Child & Education")
                    SearchField(Store.childName, "NAMA ANAK (untuk ucapan)", Modifier.fillMaxWidth()) { v ->
                        Store.edit { childName = v.take(20) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("HAD MASA HARIAN", style = hud(11.sp, P.Grey))
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 30, 60, 90, 120, 180).forEach { m ->
                            PadButton(if (m == 0) "TIADA HAD" else "${m}m", accent = Store.childLimitMin == m) {
                                Store.edit { childLimitMin = m }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    @Suppress("UNUSED_VARIABLE") val v = Usage.version
                    Text("DIGUNA HARI INI: ${fmtDur(Usage.childUsed())}", style = hud(11.sp, P.Grey))
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PadButton("PILIH APP CHILD (${Store.childApps.size})") { picker = "App untuk mod Child" to Store.childApps }
                        PadButton("RESET MASA HARI INI") { Usage.resetChildToday() }
                    }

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
    }
}

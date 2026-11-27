package com.ketick.padlauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle

private fun mins(m: Int) = if (m == 0) "TIADA HAD" else fmtDur(m * 60_000L)
private fun hh(h: Int) = "%02d:00".format(h)

/** Semua tetapan mod Child (dibuka dari Tetapan mod Android). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChildSettings(all: List<AppEntry>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var sub by remember { mutableStateOf<String?>(null) }
    var usageOk by remember { mutableStateOf(ChildGuard.hasUsageAccess(ctx)) }
    val life = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        life.repeatOnLifecycle(Lifecycle.State.RESUMED) { usageOk = ChildGuard.hasUsageAccess(ctx) }
    }
    val childList = pick(all, Store.childApps)

    Box(Modifier.fillMaxSize()) {
        Overlay("Tetapan Child & Education", onClose) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                ) {
                    SectionTitle("Usage Access")
                    Text(
                        if (usageOk) "AKTIF: had per app, syarat belajar, laporan app & pengawal berfungsi."
                        else "BELUM AKTIF: had per app, syarat belajar, laporan app & pengawal TIDAK berfungsi.",
                        style = hud(11.sp, if (usageOk) P.Green else P.Amber, spacing = 0.sp),
                    )
                    if (!usageOk) {
                        Spacer(Modifier.height(8.dp))
                        PadButton("BUKA USAGE ACCESS > PAD OS > ON", accent = true) { ChildGuard.openUsageAccess(ctx) }
                    }

                    SectionTitle("App")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PadButton("APP DIBENARKAN (${Store.childApps.size})") { sub = "apps" }
                        PadButton("TANDA APP HIBURAN (${Store.childFun.size})") { sub = "fun" }
                        PadButton("HAD PER APP") { sub = "limits" }
                        PadButton("LAPORAN", accent = true) { sub = "report" }
                    }
                    Text("App yang tidak ditanda hiburan dikira app belajar.", style = hud(10.sp, P.Grey, spacing = 0.sp), modifier = Modifier.padding(top = 6.dp))

                    SectionTitle("Masa")
                    Stepper("HAD HARI SEKOLAH", Store.childLimitMin, 0..480, 15, ::mins) { Store.edit { childLimitMin = it } }
                    Stepper("HAD HUJUNG MINGGU / CUTI", Store.childLimitWeekend, 0..480, 15, ::mins) { Store.edit { childLimitWeekend = it } }
                    HudToggle("MOD CUTI SEKOLAH", Store.holidayMode, "Guna had hujung minggu setiap hari") { Store.edit { holidayMode = it } }
                    HudToggle("HUJUNG MINGGU JUMAAT-SABTU", Store.weekendFriSat, "Johor, Kedah, Kelantan, Terengganu. OFF = Sabtu-Ahad") {
                        Store.edit { weekendFriSat = it }
                    }
                    Stepper("WAKTU MULA", Store.childFrom, 0..23, 1, ::hh) { Store.edit { childFrom = it } }
                    Stepper("WAKTU TIDUR", Store.childTo, 0..23, 1, ::hh) { Store.edit { childTo = it } }
                    Text("Mula = Tidur bermaksud sepanjang hari.", style = hud(10.sp, P.Grey, spacing = 0.sp))
                    @Suppress("UNUSED_VARIABLE") val v = Usage.version
                    Spacer(Modifier.height(6.dp))
                    StatRow("HAD HARI INI", mins(Store.todayLimit()) + if (Usage.bonusMin() > 0) " +${Usage.bonusMin()}m BONUS" else "")
                    StatRow("DIGUNA HARI INI", fmtDur(Usage.childUsed()))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PadButton("+15 MINIT HARI INI") { Usage.addBonus(15) }
                        PadButton("RESET MASA HARI INI") { Usage.resetChildToday() }
                    }

                    SectionTitle("Kesihatan")
                    HudToggle("AMARAN 5 MINIT", Store.warn5, "Toast, bunyi & getar sebelum masa tamat") { Store.edit { warn5 = it } }
                    HudToggle("REHAT MATA 20-20-20", Store.eyeRest, "Setiap 20 minit, rehat 20 saat") { Store.edit { eyeRest = it } }

                    SectionTitle("Belajar dulu, baru main")
                    Stepper("BELAJAR DULU", Store.learnFirstMin, 0..120, 5, { if (it == 0) "OFF" else "${it}m" }) { Store.edit { learnFirstMin = it } }
                    HudToggle("KUIZ UNTUK APP HIBURAN", Store.quizForFun, "3 jawapan betul, buka hiburan 30 minit") { Store.edit { quizForFun = it } }
                    HudToggle("KUIZ BONUS +10 MINIT", Store.quizBonus, "Maksimum 3 kali sehari") { Store.edit { quizBonus = it } }
                    Stepper("TAHAP KUIZ", Store.quizLevel, 1..3, 1, { listOf("", "MUDAH", "SEDERHANA", "SUKAR")[it] }) { Store.edit { quizLevel = it } }

                    SectionTitle("Pengawal")
                    HudToggle("TARIK BALIK DARI APP LUAR SENARAI", Store.guard, "Termasuk Settings & launcher lain") { Store.edit { guard = it } }

                    SectionTitle("Peribadi")
                    SearchField(Store.childName, "NAMA ANAK", Modifier.fillMaxWidth()) { n -> Store.edit { childName = n.take(20) } }
                    Spacer(Modifier.height(10.dp))
                    SearchField(Store.parentMsg, "MESEJ AYAH (kosong = tiada)", Modifier.fillMaxWidth()) { m -> Store.edit { parentMsg = m.take(140) } }
                    Spacer(Modifier.height(12.dp))
                    Text("WARNA", style = hud(11.sp, P.Grey))
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChildAccents.forEachIndexed { i, (n, c) ->
                            Box(
                                Modifier
                                    .size(width = 84.dp, height = 36.dp)
                                    .background(c, CutSmall)
                                    .border(if (i == Store.childAccent) 3.dp else 0.dp, P.White, CutSmall)
                                    .clickable { Store.edit { childAccent = i } },
                                contentAlignment = Alignment.Center,
                            ) { Text(n, style = hud(10.sp, P.Black, FontWeight.Bold)) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("AVATAR", style = hud(11.sp, P.Grey))
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChildAvatars.forEach { a ->
                            Box(
                                Modifier
                                    .size(52.dp)
                                    .background(P.Panel, CutSmall)
                                    .border(if (a == Store.childAvatar) 2.dp else 1.dp, if (a == Store.childAvatar) childAccent() else P.Line, CutSmall)
                                    .clickable { Store.edit { childAvatar = a } },
                                contentAlignment = Alignment.Center,
                            ) { Text(a, style = hud(24.sp)) }
                        }
                    }
                    Spacer(Modifier.height(40.dp))
                }
            }
        }

        when (sub) {
            "apps" -> AppPicker("App dibenarkan untuk anak", all, Store.childApps, onToggle = {
                Store.toggle(Store.childApps, it)
                if (it !in Store.childApps) Store.edit { childFun.remove(it) }
            }, onClose = { sub = null })
            "fun" -> AppPicker("Tanda app hiburan", childList, Store.childFun, onToggle = { Store.toggle(Store.childFun, it) }, onClose = { sub = null })
            "limits" -> PerAppLimits(childList) { sub = null }
            "report" -> ChildReport(childList) { sub = null }
        }
    }
}

@Composable
private fun PerAppLimits(apps: List<AppEntry>, onClose: () -> Unit) {
    Overlay("Had per app", onClose) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            if (apps.isEmpty()) Text("Tiada app dibenarkan lagi.", style = hud(12.sp, P.Grey))
            apps.forEach { a ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(a, 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.weight(1f)) {
                        Stepper(a.label.uppercase(), Store.childAppLimit[a.pkg] ?: 0, 0..240, 15, ::mins) { m ->
                            Store.edit {
                                if (m == 0) {
                                    childAppLimit.remove(a.pkg)
                                } else {
                                    childAppLimit[a.pkg] = m
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChildReport(apps: List<AppEntry>, onClose: () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val v = Usage.version
    Overlay("Laporan anak", onClose) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            SectionTitle("Hari ini")
            StatRow("JUMLAH MASA", fmtDur(Usage.childUsed()))
            StatRow("BELAJAR", fmtDur(Usage.learned()), P.Green)
            StatRow("KUIZ LULUS", "${Usage.quizzes()}")
            StatRow("BONUS", "${Usage.bonusMin()}m")
            StatRow("BINTANG", "${Usage.stars()} (JUMLAH ${Usage.totalStars()})", P.Amber)
            StatRow("STREAK BELAJAR", "${Usage.learnStreak()} HARI")

            SectionTitle("Ikut app")
            val used = apps.map { it to Usage.appUsed(it.pkg) }.sortedByDescending { it.second }
            val max = (used.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)
            if (used.all { it.second == 0L }) {
                Text("Belum ada data (perlu Usage Access).", style = hud(11.sp, P.Grey))
            }
            used.filter { it.second > 0 }.forEach { (a, ms) ->
                val tag = if (ChildGuard.isFun(a.key)) "HIBURAN" else "BELAJAR"
                StatBar("${a.label.uppercase()}  [$tag]", fmtDur(ms), ms.toFloat() / max, if (tag == "BELAJAR") P.Green else P.Red)
            }

            SectionTitle("7 hari")
            WeekChart(Usage.childWeek())
            Spacer(Modifier.height(30.dp))
        }
    }
}

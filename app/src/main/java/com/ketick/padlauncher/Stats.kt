package com.ketick.padlauncher

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

// ---------- Jam & bateri ----------

@Composable
fun rememberClock(): State<Long> = produceState(System.currentTimeMillis()) {
    while (true) {
        value = System.currentTimeMillis()
        delay(1000 - value % 1000)
    }
}

fun fmtTime(t: Long): String = SimpleDateFormat("HH:mm", Locale.US).format(Date(t))
fun fmtDate(t: Long): String = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("ms", "MY")).format(Date(t)).uppercase()
fun fmtAgo(t: Long): String {
    if (t <= 0) return "BELUM PERNAH"
    val m = (System.currentTimeMillis() - t) / 60_000
    return when {
        m < 1 -> "BARU TADI"
        m < 60 -> "${m}m LALU"
        m < 1440 -> "${m / 60}j LALU"
        else -> "${m / 1440} HARI LALU"
    }
}

data class Batt(val pct: Int, val charging: Boolean)

@Composable
fun rememberBattery(): State<Batt> {
    val ctx = LocalContext.current
    val st = remember { mutableStateOf(Batt(0, false)) }
    DisposableEffect(Unit) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val lvl = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
                val sc = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val s = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                st.value = Batt(
                    lvl * 100 / sc,
                    s == BatteryManager.BATTERY_STATUS_CHARGING || s == BatteryManager.BATTERY_STATUS_FULL,
                )
            }
        }
        ContextCompat.registerReceiver(ctx, r, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { ctx.unregisterReceiver(r) }
    }
    return st
}

// ---------- Data sistem ----------

data class Sys(
    val batt: Int = 0,
    val charging: Boolean = false,
    val tempC: Float = 0f,
    /** Positif = mengecas, negatif = guna bateri. */
    val currentMa: Int = 0,
    /** Anggaran baki minit (hanya bila guna bateri). */
    val remainMin: Int? = null,
    val ramUsed: Long = 0,
    val ramTotal: Long = 1,
    val storUsed: Long = 0,
    val storTotal: Long = 1,
    val net: String = "-",
    val wifiDbm: Int? = null,
)

object SysInfo {
    @Suppress("DEPRECATION")
    fun read(ctx: Context): Sys {
        val bi = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val lvl = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val sc = (bi?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100).coerceAtLeast(1)
        val status = bi?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val temp = (bi?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f

        val bm = ctx.getSystemService(BatteryManager::class.java)
        var ua = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
        // Sesetengah peranti lapor mA, bukan µA.
        if (ua != 0 && abs(ua) < 10_000) ua *= 1000
        val signed = if (charging) abs(ua) else -abs(ua)
        val chargeUah = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) ?: 0
        val remain = if (!charging && chargeUah > 0 && abs(ua) > 50_000) {
            (chargeUah.toLong() * 60 / abs(ua)).toInt()
        } else {
            null
        }

        val am = ctx.getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)

        val fs = StatFs(Environment.getDataDirectory().path)

        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val net = when {
            caps == null -> "TIADA"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WI-FI"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "DATA"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "LAN"
            else -> "LAIN"
        }
        val dbm = if (net == "WI-FI") {
            runCatching { ctx.applicationContext.getSystemService(WifiManager::class.java)?.connectionInfo?.rssi }
                .getOrNull()?.takeIf { it in -127..0 }
        } else {
            null
        }

        return Sys(
            batt = lvl * 100 / sc,
            charging = charging,
            tempC = temp,
            currentMa = signed / 1000,
            remainMin = remain,
            ramUsed = mi.totalMem - mi.availMem,
            ramTotal = mi.totalMem.coerceAtLeast(1),
            storUsed = fs.totalBytes - fs.availableBytes,
            storTotal = fs.totalBytes.coerceAtLeast(1),
            net = net,
            wifiDbm = dbm,
        )
    }

    /** Masa sambung TCP ke host:port dalam ms, atau null jika gagal. */
    suspend fun ping(target: String): Long? = withContext(Dispatchers.IO) {
        val host = target.substringBefore(":").trim()
        val port = target.substringAfter(":", "53").trim().toIntOrNull() ?: 53
        if (host.isEmpty()) return@withContext null
        runCatching {
            Socket().use { s ->
                val t = System.nanoTime()
                s.connect(InetSocketAddress(host, port), 2000)
                (System.nanoTime() - t) / 1_000_000
            }
        }.getOrNull()
    }
}

@Composable
fun rememberSys(periodMs: Long = 2000): State<Sys> {
    val ctx = LocalContext.current
    return produceState(Sys()) {
        while (true) {
            value = withContext(Dispatchers.Default) { SysInfo.read(ctx) }
            delay(periodMs)
        }
    }
}

@Composable
fun rememberPing(): State<Long?> {
    val host = Store.pingHost
    return produceState<Long?>(null, host) {
        while (true) {
            value = SysInfo.ping(host)
            delay(5000)
        }
    }
}

fun gb(b: Long): String = String.format(Locale.US, "%.1f", b / 1_073_741_824.0)

// ---------- UI panel stats ----------

@Composable
fun StatBar(label: String, value: String, frac: Float, color: Color = P.Red) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, style = hud(11.sp, P.Grey), modifier = Modifier.weight(1f))
            Text(value, style = hud(11.sp, P.White, FontWeight.Bold))
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).background(P.Line)) {
            Box(Modifier.fillMaxWidth(frac.coerceIn(0f, 1f)).fillMaxHeight().background(color))
        }
    }
}

@Composable
fun StatRow(label: String, value: String, color: Color = P.White) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = hud(11.sp, P.Grey), modifier = Modifier.weight(1f))
        Text(value, style = hud(11.sp, color, FontWeight.Bold))
    }
}

/** Graf bar 7 hari. */
@Composable
fun WeekChart(data: List<Pair<String, Long>>, modifier: Modifier = Modifier) {
    val max = (data.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(1L)
    Row(
        modifier.fillMaxWidth().height(110.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        data.forEachIndexed { i, (label, ms) ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (ms > 0) fmtDur(ms) else "", style = hud(8.sp, P.Grey, spacing = 0.sp))
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight((ms.toFloat() / max).coerceIn(0.02f, 1f))
                            .background(if (i == data.lastIndex) P.Red else P.RedDim),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(label, style = hud(9.sp, if (i == data.lastIndex) P.Red else P.Grey, spacing = 0.sp))
            }
        }
    }
}

/** Panel stats penuh untuk Game Space. */
@Composable
fun StatsPanel(apps: List<AppEntry>, modifier: Modifier = Modifier) {
    val sys by rememberSys()
    val ping by rememberPing()
    @Suppress("UNUSED_VARIABLE") val v = Usage.version // baca semula bila data berubah
    val today = Usage.dayPlay(Usage.day())
    val week = Usage.week()
    val games = pick(apps, Store.games)
    val top = games.maxByOrNull { Usage.total(it.key) }?.takeIf { Usage.total(it.key) > 0 }

    Column(modifier) {
        SectionTitle("Sistem")
        StatBar("BATERI", "${sys.batt}%" + if (sys.charging) " +CAS" else "", sys.batt / 100f, if (sys.batt <= 15) P.Amber else P.Red)
        StatRow("SUHU BATERI", String.format(Locale.US, "%.1f°C", sys.tempC), if (sys.tempC >= 42f) P.Red else P.White)
        StatRow(
            if (sys.currentMa >= 0) "KADAR CAS" else "KADAR GUNA",
            "${abs(sys.currentMa)} mA",
            if (sys.currentMa >= 0) P.Green else P.White,
        )
        StatRow("ANGGARAN BAKI MAIN", sys.remainMin?.let { fmtDur(it * 60_000L) } ?: "-")
        StatBar("RAM", "${gb(sys.ramUsed)} / ${gb(sys.ramTotal)} GB", sys.ramUsed.toFloat() / sys.ramTotal)
        StatBar("STORAN", "${gb(sys.storUsed)} / ${gb(sys.storTotal)} GB", sys.storUsed.toFloat() / sys.storTotal)

        SectionTitle("Rangkaian")
        StatRow("SAMBUNGAN", sys.net)
        sys.wifiDbm?.let { StatRow("SIGNAL WI-FI", "$it dBm", if (it > -67) P.Green else if (it > -80) P.Amber else P.Red) }
        StatRow(
            "PING ${Store.pingHost}",
            ping?.let { "$it ms" } ?: "GAGAL",
            when {
                ping == null -> P.Red
                ping!! < 60 -> P.Green
                ping!! < 120 -> P.Amber
                else -> P.Red
            },
        )

        SectionTitle("Sesi main")
        StatRow("HARI INI", fmtDur(today))
        StatRow("MINGGU INI", fmtDur(week.sumOf { it.second }))
        StatRow("STREAK", "${Usage.streak()} HARI")
        StatRow("PALING KERAP", top?.label?.uppercase() ?: "-")
        Spacer(Modifier.height(10.dp))
        WeekChart(week)
        Spacer(Modifier.height(4.dp))
        Text("* Masa main dikira dari pelancaran Game Space.", style = hud(9.sp, P.Grey, spacing = 0.sp))
        Spacer(Modifier.width(1.dp))
    }
}

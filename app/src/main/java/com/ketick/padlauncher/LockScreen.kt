package com.ketick.padlauncher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pad nombor gaya HUD. Pulangkan PIN bila tekan OK. */
@Composable
fun PinPad(
    title: String,
    subtitle: String?,
    error: String?,
    enabled: Boolean = true,
    onSubmit: (String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = hud(16.sp, P.White, FontWeight.Bold, 3.sp), textAlign = TextAlign.Center)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = hud(11.sp, P.Grey), textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(Store.PIN_MAX) { i ->
                val on = i < pin.length
                Box(
                    Modifier
                        .size(14.dp)
                        .border(1.dp, if (on) P.Red else P.Line)
                        .background(if (on) P.Red else Color.Transparent),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(error ?: " ", style = hud(11.sp, P.Red, FontWeight.Bold), textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))

        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "CLR", "0", "OK")
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                row.forEach { k ->
                    val accent = k == "OK"
                    Box(
                        Modifier
                            .size(width = 86.dp, height = 62.dp)
                            .background(if (accent) P.Red else P.Panel, CutSmall)
                            .border(1.dp, if (accent) P.Red else P.Line, CutSmall)
                            .clickable(enabled = enabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                when (k) {
                                    "CLR" -> pin = ""
                                    "OK" -> {
                                        val p = pin
                                        pin = ""
                                        onSubmit(p)
                                    }
                                    else -> if (pin.length < Store.PIN_MAX) pin += k
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            k,
                            style = hud(if (k.length == 1) 24.sp else 14.sp, if (accent) P.Black else P.White, FontWeight.Bold),
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

/** Skrin kunci: PIN menentukan mod mana yang dibuka. */
@Composable
fun LockScreen() {
    val now by rememberClock()
    val batt by rememberBattery()
    var err by remember { mutableStateOf<String?>(null) }
    var fails by remember { mutableIntStateOf(0) }
    var coolUntil by remember { mutableLongStateOf(0L) }
    val cooling = now < coolUntil
    var extend by remember { mutableStateOf(false) }
    @Suppress("UNUSED_VARIABLE") val v = Usage.version
    val canExtend = Store.firstOf(ModeType.CHILD) != null && Store.todayLimit() > 0 && Usage.childLeftMs() <= 0 && ChildGuard.inWindow()

    LaunchedEffect(Session.lockMsg) { err = Session.lockMsg }

    fun submit(pin: String) {
        if (cooling) return
        if (pin.length < Store.PIN_MIN) {
            err = "PIN MINIMUM ${Store.PIN_MIN} DIGIT"
            return
        }
        val m = Store.modeFor(pin)
        if (m == null) {
            fails++
            if (fails >= 5) {
                fails = 0
                coolUntil = System.currentTimeMillis() + 30_000
                err = "TERLALU BANYAK CUBAAN"
            } else {
                err = "PIN SALAH (${5 - fails} CUBAAN LAGI)"
            }
            return
        }
        fails = 0
        if (extend) {
            extend = false
            if (m.type != ModeType.ANDROID) {
                err = "PERLU PIN MOD ANDROID (AYAH)"
                return
            }
            Usage.addBonus(15)
            err = Store.firstOf(ModeType.CHILD)?.let { Session.unlock(it) }
            return
        }
        err = Session.unlock(m)
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .hudFrame(len = 40.dp, stroke = 3.dp, border = null)
            .systemBarsPadding()
            .padding(24.dp),
    ) {
        val wide = maxWidth > maxHeight
        val clock = @Composable {
            Column(horizontalAlignment = if (wide) Alignment.Start else Alignment.CenterHorizontally) {
                Text("PAD OS // TERKUNCI", style = hud(12.sp, P.Red, FontWeight.Bold, 4.sp))
                Spacer(Modifier.height(8.dp))
                Text(fmtTime(now), style = hud(96.sp, P.White, FontWeight.Bold, 2.sp))
                Text(fmtDate(now), style = hud(13.sp, P.Grey, spacing = 2.sp))
                Spacer(Modifier.height(10.dp))
                Text("BATERI ${batt.pct}%" + if (batt.charging) " // MENGECAS" else "", style = hud(12.sp, P.Grey))
                if (canExtend) {
                    Spacer(Modifier.height(18.dp))
                    PadButton(if (extend) "BATAL +15 MINIT" else "+15 MINIT ANAK (PIN AYAH)", accent = !extend) { extend = !extend }
                }
            }
        }
        val pad = @Composable {
            PinPad(
                title = if (extend) "PIN AYAH UNTUK +15 MINIT" else "MASUKKAN PIN",
                subtitle = if (cooling) "CUBA LAGI DALAM ${(coolUntil - now) / 1000 + 1}s" else null,
                error = err,
                enabled = !cooling,
                onSubmit = { submit(it) },
            )
        }
        if (wide) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).padding(start = 32.dp)) { clock() }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { pad() }
            }
        } else {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                clock()
                pad()
            }
        }
    }
}

/**
 * Tetapkan PIN untuk senarai mod, satu demi satu (masuk + sahkan).
 * Dipakai masa setup pertama dan bila tukar PIN dalam Tetapan.
 */
@Composable
fun PinSetupFlow(modes: List<Mode>, onDone: () -> Unit, onCancel: (() -> Unit)? = null) {
    var idx by remember { mutableIntStateOf(0) }
    var first by remember { mutableStateOf<String?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    val m = modes[idx]
    if (onCancel != null) androidx.activity.compose.BackHandler { onCancel() }

    Box(
        Modifier
            .fillMaxSize()
            .background(P.Black)
            .blockTouches()
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "SETUP PIN ${idx + 1}/${modes.size}",
                style = hud(12.sp, P.Red, FontWeight.Bold, 4.sp),
            )
            Spacer(Modifier.height(6.dp))
            Text("MOD ${m.code} // ${m.label}", style = hud(20.sp, P.White, FontWeight.Bold, 3.sp))
            Spacer(Modifier.height(20.dp))
            // key = langkah semasa, supaya pad kosong setiap langkah
            androidx.compose.runtime.key(idx, first == null) {
                PinPad(
                    title = if (first == null) "PIN BARU" else "SAHKAN PIN",
                    subtitle = "${Store.PIN_MIN}-${Store.PIN_MAX} DIGIT, BERBEZA SETIAP MOD",
                    error = err,
                ) { pin ->
                    val f = first
                    when {
                        f == null && pin.length < Store.PIN_MIN -> err = "PIN MINIMUM ${Store.PIN_MIN} DIGIT"
                        f == null && Store.pinTaken(pin, m.id) -> err = "PIN INI DAH GUNA UNTUK MOD LAIN"
                        f == null -> {
                            first = pin
                            err = null
                        }
                        f != pin -> {
                            first = null
                            err = "PIN TAK SAMA, ULANG"
                        }
                        else -> {
                            Store.setPin(m.id, pin)
                            first = null
                            err = null
                            if (idx == modes.lastIndex) onDone() else idx++
                        }
                    }
                }
            }
            if (onCancel != null) {
                Spacer(Modifier.height(8.dp))
                PadButton("BATAL") { onCancel() }
            }
        }
    }
}

/** Setup kali pertama: perkenalan, kemudian 4 PIN. */
@Composable
fun FirstSetup() {
    var started by remember { mutableStateOf(false) }
    if (started) {
        PinSetupFlow(Store.modes.toList(), onDone = {
            Store.edit { setupDone = true }
            Session.lock()
        })
        return
    }
    Box(
        Modifier.fillMaxSize().background(P.Black).systemBarsPadding().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("PAD OS", style = hud(56.sp, P.Red, FontWeight.Bold, 10.sp))
            Spacer(Modifier.height(12.dp))
            Text("${Store.modes.size} MOD // ${Store.modes.size} PIN", style = hud(16.sp, P.White, spacing = 4.sp))
            Spacer(Modifier.height(24.dp))
            Store.modes.forEach {
                Text("${it.code}  ${it.label}", style = hud(13.sp, P.Grey), modifier = Modifier.padding(3.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "PIN yang dimasukkan di skrin kunci akan buka mod yang sepadan.\nBeri anak PIN mod CHILD sahaja.",
                style = hud(11.sp, P.Grey, spacing = 0.5.sp),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            PadButton("MULA SETUP", accent = true, modifier = Modifier.width(220.dp)) { started = true }
        }
    }
}


package com.ketick.padlauncher

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.PowerManager
import android.os.Process
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import java.util.Calendar

/**
 * Peraturan mod Child, dijalankan setiap beberapa saat oleh [PadApp]:
 * waktu dibenarkan, had harian/per app, amaran 5 minit, rehat mata,
 * syarat belajar dulu, dan pengawal app luar senarai.
 */
object ChildGuard {

    const val EYE_EVERY_MS = 20 * 60_000L
    const val EYE_REST_MS = 20_000L
    const val QUIZ_PASS_MS = 30 * 60_000L

    private var continuous = 0L
    private var lastFg: String? = null
    private var lastQuery = 0L
    private var lastKick = 0L

    // ---------- Usage access ----------

    fun hasUsageAccess(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccess(ctx: Context) {
        try {
            ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Apps.selfInfo(ctx)
        }
    }

    /** Package app di depan sekarang (perlu Usage Access). */
    fun foreground(ctx: Context): String? {
        val usm = ctx.getSystemService(UsageStatsManager::class.java) ?: return null
        val now = System.currentTimeMillis()
        val from = if (lastQuery == 0L) now - 3_600_000L else lastQuery - 2000
        val ev = UsageEvents.Event()
        runCatching {
            val events = usm.queryEvents(from, now)
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                if (ev.eventType == UsageEvents.Event.ACTIVITY_RESUMED) lastFg = ev.packageName
            }
        }
        lastQuery = now
        return lastFg
    }

    // ---------- Peraturan ----------

    private fun hour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    fun inWindow(): Boolean {
        val f = Store.childFrom
        val t = Store.childTo
        val h = hour()
        return when {
            f == t -> true
            f < t -> h in f until t
            else -> h >= f || h < t // melepasi tengah malam
        }
    }

    /** Ms sehingga waktu tidur. Long.MAX_VALUE jika sepanjang hari. */
    fun msToBedtime(): Long {
        if (Store.childFrom == Store.childTo || !inWindow()) return Long.MAX_VALUE
        val cal = Calendar.getInstance()
        val now = cal.timeInMillis
        cal.set(Calendar.HOUR_OF_DAY, Store.childTo)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1)
        return cal.timeInMillis - now
    }

    /** Baki berkesan: had masa atau waktu tidur, mana lebih awal. */
    fun effectiveLeft(): Long = minOf(Usage.childLeftMs(), msToBedtime())

    private fun hh(h: Int) = "%02d:00".format(h)

    /** Sebab mod Child tak boleh dibuka, atau null. */
    fun blockReason(): String? {
        if (!inWindow()) {
            return when {
                Store.childFrom > Store.childTo -> "LUAR WAKTU. MULA ${hh(Store.childFrom)}"
                hour() < Store.childFrom -> "BELUM WAKTU. MULA ${hh(Store.childFrom)}"
                else -> "WAKTU TIDUR. JUMPA ESOK!"
            }
        }
        if (Usage.childLeftMs() <= 0) return "MASA HARI INI DAH HABIS"
        return null
    }

    fun isFun(key: String) = key in Store.childFun

    fun isFunPkg(pkg: String) = Store.childFun.any { Apps.pkgOf(it) == pkg }

    /** Had per app habis? */
    fun appLimitLeft(pkg: String): Long {
        val lim = Store.childAppLimit[pkg] ?: 0
        if (lim <= 0) return Long.MAX_VALUE
        return lim * 60_000L - Usage.appUsed(pkg)
    }

    /** Minit belajar yang masih perlu sebelum app hiburan (0 = cukup). */
    fun learnNeededMs(ctx: Context): Long {
        if (Store.learnFirstMin <= 0 || !hasUsageAccess(ctx)) return 0
        return (Store.learnFirstMin * 60_000L - Usage.learned()).coerceAtLeast(0)
    }

    fun quizValid(): Boolean = System.currentTimeMillis() < Session.quizPassUntil

    /** Sebab app ini disekat (untuk UI), atau null. */
    fun appBlock(ctx: Context, app: AppEntry): String? {
        if (appLimitLeft(app.pkg) <= 0) return "MASA APP NI DAH HABIS"
        if (isFun(app.key)) {
            val need = learnNeededMs(ctx)
            if (need > 0) return "BELAJAR ${fmtDur(need + 59_999)} LAGI DULU"
        }
        return null
    }

    // ---------- Tick ----------

    private fun allowedSystem(ctx: Context, pkg: String): Boolean {
        if (pkg == ctx.packageName || pkg == "android" || pkg == "com.android.systemui") return true
        if (pkg.contains("permissioncontroller") || pkg == "com.android.packageinstaller") return true
        val ime = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        return ime != null && ime.substringBefore("/") == pkg
    }

    private fun kick(ctx: Context, msg: String) {
        val now = System.currentTimeMillis()
        Session.bringToFront(ctx)
        if (now - lastKick > 4000) {
            Apps.toast(ctx, msg)
            lastKick = now
        }
    }

    fun tick(ctx: Context, dt: Long) {
        val pm = ctx.getSystemService(PowerManager::class.java)
        if (Session.locked || Session.type != ModeType.CHILD || pm?.isInteractive != true) {
            if (Session.locked) continuous = 0
            return
        }
        Usage.addChild(dt)

        // Waktu / had harian.
        blockReason()?.let {
            Session.lock(it)
            Session.bringToFront(ctx)
            return
        }

        // Amaran 5 minit.
        val left = effectiveLeft()
        if (Store.warn5 && left in 1..5 * 60_000L) {
            val total = Store.todayLimit() + Usage.bonusMin()
            if (Usage.warnedFor() != total) {
                Usage.setWarned(total)
                warn(ctx)
            }
        }

        val now = System.currentTimeMillis()
        val resting = now < Session.eyeRestUntil

        // Rehat mata.
        if (Store.eyeRest && !resting) {
            continuous += dt
            if (continuous >= EYE_EVERY_MS) {
                continuous = 0
                Session.eyeRestUntil = now + EYE_REST_MS
                Session.bringToFront(ctx)
                return
            }
        }

        if (!hasUsageAccess(ctx)) return
        val fg = foreground(ctx) ?: return
        if (resting && fg != ctx.packageName) {
            Session.bringToFront(ctx)
            return
        }
        if (allowedSystem(ctx, fg)) return

        val inList = Store.childApps.any { Apps.pkgOf(it) == fg }
        if (!inList) {
            if (Store.guard) kick(ctx, "APP NI TAK DIBENARKAN")
            return
        }

        Usage.addApp(fg, dt)
        val funApp = isFunPkg(fg)
        if (!funApp) Usage.addLearn(dt)

        if (appLimitLeft(fg) <= 0) {
            kick(ctx, "MASA APP NI DAH HABIS")
            return
        }
        if (funApp) {
            if (learnNeededMs(ctx) > 0) kick(ctx, "BELAJAR DULU, BARU MAIN")
            else if (Store.quizForFun && !quizValid()) kick(ctx, "JAWAB KUIZ DULU")
        }
    }

    private fun warn(ctx: Context) {
        Apps.toast(ctx, "5 MINIT LAGI! SIMPAN KERJA YA")
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 600)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ tg.release() }, 1000)
        }
        runCatching {
            ctx.getSystemService(Vibrator::class.java)
                ?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 250, 150, 250), -1))
        }
    }
}

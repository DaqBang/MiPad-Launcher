package com.ketick.padlauncher

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Jenis mod (susun atur skrin). Game/Child/AI hanya satu setiap jenis. */
enum class ModeType(val defName: String, val builtinId: String?, val desc: String) {
    ANDROID("ANDROID", "ANDROID", "Semua app, dock, Tetapan"),
    GAME("GAME SPACE", "GAME", "Library game, stats, controller"),
    CHILD("CHILD & EDUCATION", "CHILD", "App pilihan, had masa, kuiz"),
    AI("AI & CODING", "AI", "App, pautan pantas, nota"),
    CUSTOM("MOD BARU", null, "App pilihan sendiri"),
}

/** Satu mod: setiap mod ada nama, PIN & wallpaper sendiri. */
data class Mode(val id: String, val type: ModeType, val name: String) {
    /** Nombor ikut susunan: 01, 02, ... */
    val code: String get() = "%02d".format(Store.modes.indexOfFirst { it.id == id }.coerceAtLeast(0) + 1)
    val label: String get() = name
}

/** Wallpaper preset. */
enum class WallPreset(val label: String) {
    BLACK("HITAM"), GRID("GRID HUD"), SPEED("SPEED"), STARS("BINTANG"), CODE("CODE"), IMAGE("GAMBAR SENDIRI"),
}

const val LOCK_ID = "LOCK"

/** Semua tetapan. Nilai ialah Compose state, jadi UI auto-kemas kini. */
object Store {
    private lateinit var sp: SharedPreferences

    const val PIN_MIN = 4
    const val PIN_MAX = 8

    private var salt = ""
    /** Kunci = id mod. */
    val pinHash = mutableStateMapOf<String, String>()
    val modes = mutableStateListOf<Mode>()
    /** App untuk mod CUSTOM: id mod -> senarai kunci app. */
    val customApps = mutableStateMapOf<String, SnapshotStateList<String>>()
    /** Wallpaper: id mod / LOCK_ID -> preset. */
    val walls = mutableStateMapOf<String, WallPreset>()
    val wallDim = mutableStateMapOf<String, Int>()
    /** Naik bila gambar wallpaper ditukar (muat semula). */
    var wallVersion by mutableIntStateOf(0)
    /** Setup kali pertama selesai (semua PIN awal ditetapkan). */
    var setupDone by mutableStateOf(false)

    /** Kunci app = "package/activity". */
    val hidden = mutableStateListOf<String>()
    val dock = mutableStateListOf<String>()
    val games = mutableStateListOf<String>()
    val childApps = mutableStateListOf<String>()
    val aiApps = mutableStateListOf<String>()
    /** Setiap item: "Label|url". */
    val aiLinks = mutableStateListOf<String>()

    var aiNotes by mutableStateOf("")
    var childName by mutableStateOf("")
    /** Had masa harian mod Child (hari sekolah) dalam minit. 0 = tiada had. */
    var childLimitMin by mutableIntStateOf(60)
    /** Had hujung minggu / cuti. 0 = tiada had. */
    var childLimitWeekend by mutableIntStateOf(120)
    var holidayMode by mutableStateOf(false)
    /** Hujung minggu Jumaat-Sabtu (Johor, Kedah, Kelantan, Terengganu). */
    var weekendFriSat by mutableStateOf(false)
    /** Waktu dibenarkan: jam mula & jam tidur (0-23). Sama = sepanjang hari. */
    var childFrom by mutableIntStateOf(7)
    var childTo by mutableIntStateOf(21)
    /** App hiburan (selebihnya dikira app belajar). */
    val childFun = mutableStateListOf<String>()
    /** Had per app: package -> minit. */
    val childAppLimit = mutableStateMapOf<String, Int>()
    /** Mesti belajar berapa minit dulu sebelum app hiburan. 0 = tiada syarat. */
    var learnFirstMin by mutableIntStateOf(15)
    var quizForFun by mutableStateOf(true)
    var quizBonus by mutableStateOf(true)
    var quizLevel by mutableIntStateOf(1)
    var eyeRest by mutableStateOf(true)
    var warn5 by mutableStateOf(true)
    var guard by mutableStateOf(true)
    var childAccent by mutableIntStateOf(0)
    var childAvatar by mutableStateOf("🦁")
    var parentMsg by mutableStateOf("")

    var lockOnScreenOff by mutableStateOf(true)
    var bootAnim by mutableStateOf(true)
    var magicCorner by mutableStateOf(true)
    var magicController by mutableStateOf(true)
    var pingHost by mutableStateOf("8.8.8.8:53")

    fun init(ctx: Context) {
        if (::sp.isInitialized) return
        sp = ctx.getSharedPreferences("pad", Context.MODE_PRIVATE)
        salt = sp.getString("salt", null) ?: run {
            val b = ByteArray(16).also { SecureRandom().nextBytes(it) }
            hex(b).also { sp.edit().putString("salt", it).apply() }
        }
        val saved = list("modes").mapNotNull { l ->
            val p = l.split("|", limit = 3)
            val t = ModeType.entries.firstOrNull { it.name == p.getOrNull(1) }
            if (p.size < 3 || t == null) null else Mode(p[0], t, p[2])
        }
        modes.addAll(
            saved.ifEmpty {
                listOf(ModeType.ANDROID, ModeType.GAME, ModeType.CHILD, ModeType.AI).map { Mode(it.builtinId!!, it, it.defName) }
            },
        )
        modes.forEach { m ->
            sp.getString("pin_${m.id}", null)?.let { pinHash[m.id] = it }
            if (m.type == ModeType.CUSTOM) customApps[m.id] = mutableStateListOf<String>().apply { addAll(list("capps_${m.id}")) }
        }
        setupDone = sp.getBoolean("setupDone", false) || modes.all { pinHash[it.id] != null }
        (modes.map { it.id } + LOCK_ID).forEach { id ->
            sp.getString("wall_$id", null)?.let { v -> WallPreset.entries.firstOrNull { it.name == v }?.let { walls[id] = it } }
            if (sp.contains("wdim_$id")) wallDim[id] = sp.getInt("wdim_$id", 40)
        }
        hidden.addAll(list("hidden"))
        dock.addAll(list("dock"))
        games.addAll(list("games"))
        childApps.addAll(list("childApps"))
        aiApps.addAll(list("aiApps"))
        if (sp.contains("aiLinks")) {
            aiLinks.addAll(list("aiLinks"))
        } else {
            aiLinks.addAll(listOf("Claude|https://claude.ai", "GitHub|https://github.com/DaqBang", "ChatGPT|https://chatgpt.com"))
        }
        aiNotes = sp.getString("aiNotes", "") ?: ""
        childName = sp.getString("childName", "") ?: ""
        childLimitMin = sp.getInt("childLimitMin", 60)
        childLimitWeekend = sp.getInt("childLimitWeekend", 120)
        holidayMode = sp.getBoolean("holidayMode", false)
        weekendFriSat = sp.getBoolean("weekendFriSat", false)
        childFrom = sp.getInt("childFrom", 7)
        childTo = sp.getInt("childTo", 21)
        childFun.addAll(list("childFun"))
        list("childAppLimit").forEach { l ->
            val k = l.substringBefore("=")
            l.substringAfter("=").toIntOrNull()?.let { childAppLimit[k] = it }
        }
        learnFirstMin = sp.getInt("learnFirstMin", 15)
        quizForFun = sp.getBoolean("quizForFun", true)
        quizBonus = sp.getBoolean("quizBonus", true)
        quizLevel = sp.getInt("quizLevel", 1)
        eyeRest = sp.getBoolean("eyeRest", true)
        warn5 = sp.getBoolean("warn5", true)
        guard = sp.getBoolean("guard", true)
        childAccent = sp.getInt("childAccent", 0)
        childAvatar = sp.getString("childAvatar", null) ?: "🦁"
        parentMsg = sp.getString("parentMsg", "") ?: ""
        lockOnScreenOff = sp.getBoolean("lockOnScreenOff", true)
        bootAnim = sp.getBoolean("bootAnim", true)
        magicCorner = sp.getBoolean("magicCorner", true)
        magicController = sp.getBoolean("magicController", true)
        pingHost = sp.getString("pingHost", null) ?: "8.8.8.8:53"
    }

    private fun list(key: String): List<String> =
        (sp.getString(key, "") ?: "").split("\n").filter { it.isNotBlank() }

    /** Ubah tetapan kemudian simpan. */
    fun edit(block: Store.() -> Unit) {
        block()
        save()
    }

    private fun save() {
        val e = sp.edit()
        e.putString("modes", modes.joinToString("\n") { "${it.id}|${it.type.name}|${it.name}" })
        customApps.forEach { (id, l) -> e.putString("capps_$id", l.joinToString("\n")) }
        walls.forEach { (id, w) -> e.putString("wall_$id", w.name) }
        wallDim.forEach { (id, d) -> e.putInt("wdim_$id", d) }
        e.putBoolean("setupDone", setupDone)
        e.putString("hidden", hidden.joinToString("\n"))
        e.putString("dock", dock.joinToString("\n"))
        e.putString("games", games.joinToString("\n"))
        e.putString("childApps", childApps.joinToString("\n"))
        e.putString("aiApps", aiApps.joinToString("\n"))
        e.putString("aiLinks", aiLinks.joinToString("\n"))
        e.putString("aiNotes", aiNotes)
        e.putString("childName", childName)
        e.putInt("childLimitMin", childLimitMin)
        e.putInt("childLimitWeekend", childLimitWeekend)
        e.putBoolean("holidayMode", holidayMode)
        e.putBoolean("weekendFriSat", weekendFriSat)
        e.putInt("childFrom", childFrom)
        e.putInt("childTo", childTo)
        e.putString("childFun", childFun.joinToString("\n"))
        e.putString("childAppLimit", childAppLimit.entries.joinToString("\n") { "${it.key}=${it.value}" })
        e.putInt("learnFirstMin", learnFirstMin)
        e.putBoolean("quizForFun", quizForFun)
        e.putBoolean("quizBonus", quizBonus)
        e.putInt("quizLevel", quizLevel)
        e.putBoolean("eyeRest", eyeRest)
        e.putBoolean("warn5", warn5)
        e.putBoolean("guard", guard)
        e.putInt("childAccent", childAccent)
        e.putString("childAvatar", childAvatar)
        e.putString("parentMsg", parentMsg)
        e.putBoolean("lockOnScreenOff", lockOnScreenOff)
        e.putBoolean("bootAnim", bootAnim)
        e.putBoolean("magicCorner", magicCorner)
        e.putBoolean("magicController", magicController)
        e.putString("pingHost", pingHost)
        e.apply()
    }

    fun toggle(list: SnapshotStateList<String>, key: String) = edit {
        if (key in list) list.remove(key) else list.add(key)
    }

    fun isWeekend(cal: Calendar = Calendar.getInstance()): Boolean {
        val d = cal.get(Calendar.DAY_OF_WEEK)
        return if (weekendFriSat) d == Calendar.FRIDAY || d == Calendar.SATURDAY
        else d == Calendar.SATURDAY || d == Calendar.SUNDAY
    }

    /** Had masa Child untuk hari ini (minit). 0 = tiada had. */
    fun todayLimit(): Int = if (holidayMode || isWeekend()) childLimitWeekend else childLimitMin

    // ---------- PIN ----------

    val isSetup: Boolean get() = setupDone

    private fun hash(pin: String): String =
        hex(MessageDigest.getInstance("SHA-256").digest((salt + pin).toByteArray()))

    fun modeFor(pin: String): Mode? {
        val h = hash(pin)
        return modes.firstOrNull { pinHash[it.id] == h }
    }

    /** PIN sudah dipakai oleh mod lain? */
    fun pinTaken(pin: String, exceptId: String): Boolean {
        val h = hash(pin)
        return modes.any { it.id != exceptId && pinHash[it.id] == h }
    }

    fun setPin(id: String, pin: String) {
        val h = hash(pin)
        pinHash[id] = h
        sp.edit().putString("pin_$id", h).apply()
    }

    // ---------- Mod ----------

    fun modeById(id: String?): Mode? = modes.firstOrNull { it.id == id }
    fun firstOf(t: ModeType): Mode? = modes.firstOrNull { it.type == t }

    /** Jenis yang boleh ditambah sekarang. */
    fun addableTypes(): List<ModeType> = ModeType.entries.filter { t ->
        t == ModeType.CUSTOM || (t != ModeType.ANDROID && firstOf(t) == null)
    }

    fun addMode(t: ModeType): Mode {
        val id = t.builtinId?.takeIf { modeById(it) == null } ?: "C${System.currentTimeMillis()}"
        val name = if (t == ModeType.CUSTOM) "MOD ${modes.size + 1}" else t.defName
        val m = Mode(id, t, name)
        edit {
            modes.add(m)
            if (t == ModeType.CUSTOM) customApps[id] = mutableStateListOf()
        }
        return m
    }

    /** Mod Android tak boleh dibuang. */
    fun removeMode(id: String) {
        val m = modeById(id) ?: return
        if (m.type == ModeType.ANDROID) return
        edit {
            modes.remove(m)
            pinHash.remove(id)
            customApps.remove(id)
            walls.remove(id)
            wallDim.remove(id)
        }
        sp.edit().remove("pin_$id").remove("capps_$id").remove("wall_$id").remove("wdim_$id").apply()
    }

    fun renameMode(id: String, name: String) {
        val i = modes.indexOfFirst { it.id == id }
        if (i < 0) return
        edit { modes[i] = modes[i].copy(name = name.replace("|", "").replace("\n", "").take(20)) }
    }

    fun appsOf(id: String): SnapshotStateList<String> =
        customApps.getOrPut(id) { mutableStateListOf() }

    // ---------- Wallpaper ----------

    /** Preset lalai yang sesuai dengan jenis mod. */
    fun defaultWall(id: String): WallPreset = when (modeById(id)?.type) {
        ModeType.GAME -> WallPreset.SPEED
        ModeType.CHILD -> WallPreset.STARS
        ModeType.AI -> WallPreset.CODE
        else -> WallPreset.GRID
    }

    fun resetWall(id: String) {
        walls.remove(id)
        wallDim.remove(id)
        sp.edit().remove("wall_$id").remove("wdim_$id").apply()
    }

    fun wallOf(id: String): WallPreset = walls[id] ?: defaultWall(id)
    fun dimOf(id: String): Int = wallDim[id] ?: 40

    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }
}

/** Statistik masa main & masa mod Child. Disimpan berasingan. */
object Usage {
    private lateinit var sp: SharedPreferences

    /** Naik setiap kali data berubah, supaya UI baca semula. */
    var version by mutableIntStateOf(0)

    fun init(ctx: Context) {
        if (::sp.isInitialized) return
        sp = ctx.getSharedPreferences("usage", Context.MODE_PRIVATE)
    }

    fun day(t: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(t))

    // ----- Game -----

    fun addPlay(key: String, ms: Long) {
        if (ms <= 0) return
        val d = day()
        sp.edit()
            .putLong("gtot_$key", total(key) + ms)
            .putLong("gday_$d", dayPlay(d) + ms)
            .putLong("glast_$key", System.currentTimeMillis())
            .apply()
        version++
    }

    fun addLaunch(key: String) {
        sp.edit().putInt("gcnt_$key", launches(key) + 1).apply()
        version++
    }

    fun total(key: String) = sp.getLong("gtot_$key", 0)
    fun last(key: String) = sp.getLong("glast_$key", 0)
    fun launches(key: String) = sp.getInt("gcnt_$key", 0)
    fun dayPlay(d: String) = sp.getLong("gday_$d", 0)

    fun week(): List<Pair<String, Long>> = weekOf { dayPlay(it) }

    /** 7 hari terakhir, paling lama dahulu: (label hari, nilai). */
    fun weekOf(f: (String) -> Long): List<Pair<String, Long>> {
        val cal = Calendar.getInstance()
        val fmt = SimpleDateFormat("EEE", Locale("ms", "MY"))
        val out = ArrayList<Pair<String, Long>>()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        repeat(7) {
            val t = cal.timeInMillis
            out.add(fmt.format(Date(t)).uppercase().take(3) to f(day(t)))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return out
    }

    /** Hari berturut-turut ada main, berakhir hari ini atau semalam. */
    fun streak(): Int = streakOf { dayPlay(it) > 0 }

    fun streakOf(ok: (String) -> Boolean): Int {
        val cal = Calendar.getInstance()
        if (!ok(day(cal.timeInMillis))) cal.add(Calendar.DAY_OF_YEAR, -1)
        var n = 0
        while (n < 366 && ok(day(cal.timeInMillis))) {
            n++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return n
    }

    // ----- Child -----

    fun childUsed(d: String = day()) = sp.getLong("child_$d", 0)

    fun addChild(ms: Long) {
        val d = day()
        sp.edit().putLong("child_$d", childUsed(d) + ms).apply()
        version++
    }

    fun resetChildToday() {
        sp.edit().remove("child_${day()}").apply()
        version++
    }

    /** Baki masa Child hari ini (termasuk bonus). Long.MAX_VALUE jika tiada had. */
    fun childLeftMs(): Long {
        val lim = Store.todayLimit()
        if (lim <= 0) return Long.MAX_VALUE
        return (lim + bonusMin()) * 60_000L - childUsed()
    }

    // ----- Bonus masa -----

    fun bonusMin(d: String = day()) = sp.getInt("bonus_$d", 0)

    fun addBonus(min: Int) {
        val d = day()
        sp.edit().putInt("bonus_$d", bonusMin(d) + min).apply()
        version++
    }

    fun quizBonusCount(d: String = day()) = sp.getInt("qbonus_$d", 0)

    /** +10 minit, maksimum 3 kali sehari. Pulangkan false jika had dah capai. */
    fun addQuizBonus(): Boolean {
        val d = day()
        val n = quizBonusCount(d)
        if (n >= 3) return false
        sp.edit().putInt("qbonus_$d", n + 1).apply()
        addBonus(10)
        return true
    }

    // ----- Per app & belajar -----

    fun appUsed(pkg: String, d: String = day()) = sp.getLong("capp_${d}_$pkg", 0)

    fun addApp(pkg: String, ms: Long) {
        val d = day()
        sp.edit().putLong("capp_${d}_$pkg", appUsed(pkg, d) + ms).apply()
        version++
    }

    fun learned(d: String = day()) = sp.getLong("learn_$d", 0)

    /** Tambah masa belajar. Setiap 15 minit = 1 bintang. */
    fun addLearn(ms: Long) {
        val d = day()
        val before = learned(d) / LEARN_STAR_MS
        val after = (learned(d) + ms) / LEARN_STAR_MS
        sp.edit().putLong("learn_$d", learned(d) + ms).apply()
        if (after > before) addStars((after - before).toInt())
        version++
    }

    fun quizzes(d: String = day()) = sp.getInt("quiz_$d", 0)

    /** Kuiz lulus: +1 bintang. */
    fun addQuiz() {
        val d = day()
        sp.edit().putInt("quiz_$d", quizzes(d) + 1).apply()
        addStars(1)
    }

    fun stars(d: String = day()) = sp.getInt("stars_$d", 0)
    fun totalStars() = sp.getInt("stars_total", 0)

    private fun addStars(n: Int) {
        val d = day()
        sp.edit()
            .putInt("stars_$d", stars(d) + n)
            .putInt("stars_total", totalStars() + n)
            .apply()
        version++
    }

    /** Hari belajar = belajar >= 15 minit atau lulus kuiz. */
    fun learnStreak(): Int = streakOf { learned(it) >= LEARN_STAR_MS || quizzes(it) > 0 }

    fun childWeek(): List<Pair<String, Long>> = weekOf { childUsed(it) }

    /** Amaran 5 minit sudah diberi untuk jumlah had ini? */
    fun warnedFor(d: String = day()) = sp.getInt("warned_$d", -1)
    fun setWarned(totalMin: Int) {
        sp.edit().putInt("warned_${day()}", totalMin).apply()
    }

    const val LEARN_STAR_MS = 15 * 60_000L
}

fun fmtDur(ms: Long): String {
    val m = ms / 60_000
    return if (m < 60) "${m}m" else "${m / 60}j ${m % 60}m"
}

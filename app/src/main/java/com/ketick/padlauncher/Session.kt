package com.ketick.padlauncher

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Keadaan semasa (tidak disimpan): terkunci? mod mana? */
object Session {
    var locked by mutableStateOf(true)
    var modeId by mutableStateOf("ANDROID")
    /** Mod semasa (ikut id, supaya nama baru terus nampak). */
    val mode: Mode get() = Store.modeById(modeId) ?: Store.modes.first()
    val type: ModeType get() = mode.type
    /** Id mod yang sedang main animasi boot. */
    var bootFor by mutableStateOf<String?>(null)
    /** Mesej di skrin kunci (contoh: masa anak tamat). */
    var lockMsg by mutableStateOf<String?>(null)
    /** Naik bila butang Home ditekan: setiap mod tutup panel dalamannya. */
    var homeTick by mutableIntStateOf(0)
    /** Rehat mata sedang berjalan sehingga masa ini. */
    var eyeRestUntil by mutableLongStateOf(0L)
    /** Kuiz lulus: app hiburan dibuka sehingga masa ini. */
    var quizPassUntil by mutableLongStateOf(0L)

    /** Mod sebelum Magic Key bawa ke Game Space (hanya jika dibuka dengan PIN mod lain). */
    private var prevMode: String? = null

    // Jejak masa main game yang dilancar dari Game Space.
    private var playing: String? = null
    private var playStart = 0L

    /** Cuba buka kunci. Pulangkan mesej ralat, atau null jika berjaya. */
    fun unlock(m: Mode): String? {
        if (m.type == ModeType.CHILD) ChildGuard.blockReason()?.let { return it }
        prevMode = null
        enter(m.id)
        locked = false
        lockMsg = null
        return null
    }

    private fun enter(id: String) {
        modeId = id
        if (Store.bootAnim) bootFor = id
    }

    fun lock(msg: String? = null) {
        locked = true
        lockMsg = msg
        bootFor = null
        prevMode = null
    }

    /**
     * Magic Key: dari Android/AI terus ke Game Space tanpa PIN.
     * Dari Game Space balik ke mod asal. Mod Child tak boleh guna.
     */
    fun magicKey(ctx: Context) {
        when {
            locked -> Unit
            type == ModeType.CHILD -> Apps.toast(ctx, "MAGIC KEY DIKUNCI DALAM MOD CHILD")
            type == ModeType.GAME -> {
                val back = prevMode?.takeIf { Store.modeById(it) != null }
                if (back == null) lock() else {
                    prevMode = null
                    enter(back)
                }
            }
            else -> {
                val g = Store.firstOf(ModeType.GAME)
                if (g == null) {
                    Apps.toast(ctx, "TIADA MOD GAME SPACE")
                    return
                }
                prevMode = modeId
                enter(g.id)
            }
        }
        bringToFront(ctx)
    }

    fun startPlay(key: String) {
        flushPlay()
        playing = key
        playStart = System.currentTimeMillis()
        Usage.addLaunch(key)
    }

    /** Kira masa sejak game dilancar (had 6 jam supaya tak melampau). */
    fun flushPlay() {
        val k = playing ?: return
        val ms = (System.currentTimeMillis() - playStart).coerceIn(0, 6 * 3_600_000L)
        playing = null
        Usage.addPlay(k, ms)
    }

    /** Bawa launcher ke depan (perlu kebenaran "papar atas app lain"). */
    fun bringToFront(ctx: Context) {
        try {
            ctx.startActivity(
                Intent(ctx, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
            )
        } catch (_: Exception) {
        }
    }
}

package com.ketick.padlauncher

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.LruCache
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppEntry(val label: String, val pkg: String, val cls: String, val isGame: Boolean) {
    val key: String get() = "$pkg/$cls"
}

object Apps {

    @Suppress("DEPRECATION")
    fun load(ctx: Context): List<AppEntry> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            pm.queryIntentActivities(intent, 0)
        }
        return list.asSequence()
            .filter { it.activityInfo.packageName != ctx.packageName }
            .map {
                val ai = it.activityInfo.applicationInfo
                AppEntry(
                    label = it.loadLabel(pm).toString().trim(),
                    pkg = it.activityInfo.packageName,
                    cls = it.activityInfo.name,
                    isGame = ai.category == ApplicationInfo.CATEGORY_GAME ||
                        (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0,
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun pkgOf(key: String): String = key.substringBefore("/")

    fun launch(ctx: Context, key: String): Boolean {
        val parts = key.split("/", limit = 2)
        if (parts.size != 2) return false
        val i = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(parts[0], parts[1])
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            ctx.startActivity(i)
            true
        } catch (e: Exception) {
            toast(ctx, "GAGAL BUKA APP")
            false
        }
    }

    fun openUrl(ctx: Context, url: String) {
        val u = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        if (!start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(u)))) toast(ctx, "GAGAL BUKA LINK")
    }

    fun info(ctx: Context, key: String) = start(
        ctx,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${pkgOf(key)}")),
    )

    fun selfInfo(ctx: Context) = start(
        ctx,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
    )

    fun openHomeSettings(ctx: Context) {
        if (!start(ctx, Intent(Settings.ACTION_HOME_SETTINGS))) start(ctx, Intent(Settings.ACTION_SETTINGS))
    }

    fun openOverlaySettings(ctx: Context) {
        val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
        if (!start(ctx, i)) selfInfo(ctx)
    }

    fun openSystemSettings(ctx: Context) = start(ctx, Intent(Settings.ACTION_SETTINGS))

    /** Tarik turun panel notifikasi (API tersembunyi, guna reflection). */
    @SuppressLint("WrongConstant", "PrivateApi")
    fun expandNotifications(ctx: Context) {
        try {
            val sb = ctx.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager")
                .getMethod("expandNotificationsPanel")
                .invoke(sb)
        } catch (_: Throwable) {
        }
    }

    private fun start(ctx: Context, i: Intent): Boolean = try {
        ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: Exception) {
        false
    }

    fun toast(ctx: Context, msg: String) =
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
}

/** Carian laju: awalan > awalan perkataan > huruf awal > mengandungi > nama package. */
fun filterApps(apps: List<AppEntry>, query: String): List<AppEntry> {
    val s = query.trim().lowercase()
    if (s.isEmpty()) return apps
    return apps.mapNotNull { a ->
        val l = a.label.lowercase()
        val words = l.split(' ', '-', '_', '.').filter { it.isNotEmpty() }
        val initials = words.joinToString("") { it.take(1) }
        val score = when {
            l.startsWith(s) -> 0
            words.any { it.startsWith(s) } -> 1
            initials.startsWith(s) -> 2
            l.contains(s) -> 3
            a.pkg.lowercase().contains(s) -> 4
            else -> -1
        }
        if (score < 0) null else score to a
    }
        .sortedWith(compareBy<Pair<Int, AppEntry>>({ it.first }, { it.second.label.lowercase() }))
        .map { it.second }
}

/** Susun ikut senarai kunci tersimpan; buang yang sudah di-uninstall. */
fun pick(all: List<AppEntry>, keys: List<String>): List<AppEntry> {
    val m = all.associateBy { it.key }
    return keys.mapNotNull { m[it] }
}

object AppIcons {
    private val cache = LruCache<String, ImageBitmap>(260)

    fun cached(key: String, px: Int): ImageBitmap? = cache.get("$key@$px")

    fun load(ctx: Context, app: AppEntry, px: Int): ImageBitmap? {
        cache.get("${app.key}@$px")?.let { return it }
        return runCatching {
            val d = ctx.packageManager.getActivityIcon(ComponentName(app.pkg, app.cls))
            d.toBitmap(px, px).asImageBitmap()
        }.getOrNull()?.also { cache.put("${app.key}@$px", it) }
    }
}

@Composable
fun AppIcon(app: AppEntry, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bmp by produceState(AppIcons.cached(app.key, px), app.key, px) {
        if (value == null) value = withContext(Dispatchers.IO) { AppIcons.load(ctx, app, px) }
    }
    val b = bmp
    if (b == null) {
        Box(modifier.size(size))
    } else {
        Image(bitmap = b, contentDescription = null, modifier = modifier.size(size))
    }
}

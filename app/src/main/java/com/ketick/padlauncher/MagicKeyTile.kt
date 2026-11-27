package com.ketick.padlauncher

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Magic Key dalam Quick Settings: Android/AI <-> Game Space. */
class MagicKeyTile : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        Store.init(applicationContext)
        qsTile?.apply {
            state = if (!Session.locked && Session.type == ModeType.GAME) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "MAGIC KEY"
            updateTile()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        Session.magicKey(applicationContext)
        val i = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            val pi = PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(i)
        }
        onStartListening()
    }
}

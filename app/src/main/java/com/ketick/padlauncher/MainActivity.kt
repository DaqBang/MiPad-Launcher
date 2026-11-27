package com.ketick.padlauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val apps = mutableStateOf<List<AppEntry>>(emptyList())

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Usage.init(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, pkgReceiver, filter, ContextCompat.RECEIVER_EXPORTED)

        setContent {
            PadTheme { Root(apps.value) }
        }
    }

    override fun onResume() {
        super.onResume()
        // Balik dari game: kira masa main.
        Session.flushPlay()
        refresh()
    }

    override fun onDestroy() {
        unregisterReceiver(pkgReceiver)
        super.onDestroy()
    }

    /** Butang Home ditekan semasa launcher dibuka: tutup panel dalaman. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Session.homeTick++
    }

    private fun refresh() {
        lifecycleScope.launch {
            apps.value = withContext(Dispatchers.IO) { Apps.load(this@MainActivity) }
        }
    }
}

@Composable
private fun Root(all: List<AppEntry>) {
    // Launcher tak pernah "keluar" dengan butang back.
    BackHandler(enabled = true) { }

    Box(Modifier.fillMaxSize().background(P.Black)) {
        when {
            !Store.isSetup -> FirstSetup()
            Session.locked -> LockScreen()
            else -> when (Session.mode) {
                Mode.ANDROID -> AndroidMode(all)
                Mode.GAME -> GameSpace(all)
                Mode.CHILD -> ChildMode(all)
                Mode.AI -> AiMode(all)
            }
        }
        Session.bootFor?.let { m ->
            if (!Session.locked) BootAnim(m) { Session.bootFor = null }
        }
    }
}

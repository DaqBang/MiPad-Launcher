package com.ketick.padlauncher

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import androidx.core.content.ContextCompat

/**
 * Hidup sepanjang proses launcher:
 * - kunci bila skrin padam
 * - kira masa mod Child dan kunci bila tamat
 * - Magic Key auto bila controller disambung
 */
class PadApp : Application() {

    private val main = Handler(Looper.getMainLooper())
    private val tickMs = 3_000L

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_SCREEN_OFF) {
                Session.flushPlay()
                if (Store.lockOnScreenOff && !Session.locked) {
                    Session.lock()
                    Session.bringToFront(this@PadApp)
                }
            }
        }
    }

    private val childTick = object : Runnable {
        override fun run() {
            runCatching { ChildGuard.tick(this@PadApp, tickMs) }
            main.postDelayed(this, tickMs)
        }
    }

    private val inputListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(id: Int) {
            val d = InputDevice.getDevice(id) ?: return
            val pad = (d.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (d.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            if (!pad || !Store.magicController) return
            if (!Session.locked && Session.type != ModeType.GAME && Session.type != ModeType.CHILD) {
                Session.magicKey(this@PadApp)
            }
        }

        override fun onInputDeviceRemoved(id: Int) = Unit
        override fun onInputDeviceChanged(id: Int) = Unit
    }

    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        Usage.init(this)
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        main.postDelayed(childTick, tickMs)
        getSystemService(InputManager::class.java)?.registerInputDeviceListener(inputListener, main)
    }
}

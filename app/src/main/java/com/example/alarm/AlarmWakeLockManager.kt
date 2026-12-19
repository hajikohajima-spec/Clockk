package com.example.alarm

import android.content.Context
import android.os.PowerManager

/**
 * Coordinates CPU and screen wake locks when an alarm fires so the device
 * reliably wakes from sleep and turns on the display over the lock screen.
 */
object AlarmWakeLockManager {

    private const val LOCK_TAG = "Nocturne:AlarmWakeLock"
    private const val MAX_HOLD_MS = 60_000L

    @Volatile
    private var cpuLock: PowerManager.WakeLock? = null

    @Volatile
    private var screenLock: PowerManager.WakeLock? = null

    @Synchronized
    fun acquire(context: Context) {
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return

        if (cpuLock?.isHeld != true) {
            cpuLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$LOCK_TAG:CPU").apply {
                setReferenceCounted(false)
                acquire(MAX_HOLD_MS)
            }
        }

        if (screenLock?.isHeld != true) {
            @Suppress("DEPRECATION")
            screenLock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "$LOCK_TAG:Screen"
            ).apply {
                setReferenceCounted(false)
                acquire(30_000L)
            }
        }
    }

    @Synchronized
    fun releaseScreenLock() {
        runCatching {
            screenLock?.let { if (it.isHeld) it.release() }
        }
        screenLock = null
    }

    @Synchronized
    fun releaseAll() {
        runCatching {
            screenLock?.let { if (it.isHeld) it.release() }
        }
        screenLock = null
        runCatching {
            cpuLock?.let { if (it.isHeld) it.release() }
        }
        cpuLock = null
    }
}

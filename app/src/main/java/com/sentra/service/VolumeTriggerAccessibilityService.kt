package com.sentra.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class VolumeTriggerAccessibilityService : AccessibilityService() {

    private var volumeUpPressCount = 0
    private var lastPressTime = 0L
    private val TIME_WINDOW_MS = 2000L

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Not used for key events
    }

    override fun onInterrupt() {
        // Service interrupted
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                val currentTime = System.currentTimeMillis()
                
                if (currentTime - lastPressTime > TIME_WINDOW_MS) {
                    volumeUpPressCount = 1
                } else {
                    volumeUpPressCount++
                }
                
                lastPressTime = currentTime

                if (volumeUpPressCount >= 3) {
                    volumeUpPressCount = 0
                    triggerEmergencyProtocol()
                    return true // Consume the event if we trigger
                }
                // We return false normally to let the event propagate to adjusting volume
            }
        }
        return super.onKeyEvent(event)
    }

    private fun triggerEmergencyProtocol() {
        val intent = Intent(this, EmergencyProtocolService::class.java).apply {
            action = EmergencyProtocolService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}

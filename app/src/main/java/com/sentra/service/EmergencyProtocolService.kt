package com.sentra.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.media.AudioManager
import android.net.Uri
import android.os.IBinder
import android.os.Looper
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import com.sentra.R
import com.sentra.SentraApp
import com.sentra.data.Contact
import com.sentra.data.PreferencesManager
import com.sentra.data.SentraDatabase
import com.sentra.ui.MainActivity
import com.sentra.util.AudioRecorderManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

class EmergencyProtocolService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private lateinit var preferences: PreferencesManager
    private lateinit var db: SentraDatabase
    
    private var isStealthMode = true
    private var contactsList = listOf<Contact>()
    private var audioRecorder: AudioRecorderManager? = null

    override fun onCreate() {
        super.onCreate()
        preferences = PreferencesManager(this)
        db = SentraDatabase.getDatabase(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        audioRecorder = AudioRecorderManager(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_START) {
            _isServiceRunning.value = true
            startForegroundService()
            executeEmergencyProtocol()
        } else if (intent?.action == ACTION_STOP) {
            stopProtocol()
        }
        return START_STICKY
    }

    private fun startForegroundService() {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, EmergencyProtocolService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, SentraApp.EMERGENCY_CHANNEL_ID)
            .setContentTitle("Sentra: Emergency Active")
            .setContentText("Broadcasting location and recording audio...")
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .addAction(0, "STOP PROTOCOL", stopPendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW) // Ensure silence
            .setSilent(true)
            .build()

        startForeground(1, notification)
    }

    private fun executeEmergencyProtocol() {
        serviceScope.launch {
            // STEP 1: Load all data first before doing anything
            isStealthMode = preferences.isStealthMode.first()
            contactsList = db.contactDao().getAllContacts().first()

            if (contactsList.isEmpty()) {
                Log.e("Protocol", "No contacts — emergency triggered but no one to alert!")
                stopSelf()
                return@launch
            }

            Log.d("Protocol", "Loaded ${contactsList.size} contacts, starting emergency protocol")

            // STEP 2: Audio recording
            if (hasPermission(android.Manifest.permission.RECORD_AUDIO)) {
                withContext(Dispatchers.Main) { audioRecorder?.startRecording() }
            }

            // STEP 3: Stealth volume mute
            if (isStealthMode) {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audioManager.setStreamVolume(AudioManager.STREAM_RING, 0, 0)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            }

            // STEP 4: Send immediate SMS with last-known location (don't wait for GPS fix)
            sendImmediateSms()

            // STEP 5: Auto-call master contact
            initiateCall()

            // STEP 6: Start continuous location updates for repeated SMS
            requestContinuousLocation()
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendImmediateSms() {
        if (!hasPermission(android.Manifest.permission.SEND_SMS)) {
            Log.e("Protocol", "SEND_SMS permission not granted — cannot send SMS")
            return
        }
        if (!hasPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)) {
            // Send SMS without location as fallback
            sendSmsMessage("Emergency! I may be in danger. I could not share my location automatically.")
            return
        }
        // Try last known location for an instant SMS before GPS warms up
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    sendSmsToContacts(location)
                } else {
                    // No cached location — send alert without location
                    sendSmsMessage("Emergency! I may be in danger. Locating... will send location shortly.")
                }
            }
            .addOnFailureListener {
                sendSmsMessage("Emergency! I may be in danger. Location unavailable.")
            }
    }

    private fun initiateCall() {
        if (!hasPermission(android.Manifest.permission.CALL_PHONE)) return
        
        val masterContact = contactsList.find { it.isMasterContact } ?: contactsList.firstOrNull()
        masterContact?.let {
            val callIntent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:${it.phoneNumber}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                startActivity(callIntent)
            } catch (e: Exception) {
                Log.e("Protocol", "Failed to place call", e)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun requestContinuousLocation() {
        if (!hasPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)) return

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 30000)
            .setMinUpdateIntervalMillis(25000)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                val location = locationResult.lastLocation ?: return
                sendSmsToContacts(location)
            }
        }
        
        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    private fun sendSmsToContacts(location: Location) {
        if (!hasPermission(android.Manifest.permission.SEND_SMS)) return
        
        val smsManager: SmsManager = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

        val mapLink = "https://maps.google.com/?q=${location.latitude},${location.longitude}"
        val message = "Emergency! I may be in danger. My location: $mapLink"

        contactsList.forEach { contact ->
            try {
                smsManager.sendTextMessage(contact.phoneNumber, null, message, null, null)
            } catch (e: Exception) {
                Log.e("Protocol", "Failed to send SMS to ${contact.name}", e)
            }
        }
    }

    private fun sendSmsMessage(message: String) {
        if (!hasPermission(android.Manifest.permission.SEND_SMS)) return
        
        val smsManager: SmsManager = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

        contactsList.forEach { contact ->
            try {
                smsManager.sendTextMessage(contact.phoneNumber, null, message, null, null)
            } catch (e: Exception) {
                Log.e("Protocol", "Failed to send SMS to ${contact.name}", e)
            }
        }
    }

    private fun hasPermission(permission: String): Boolean {
        // Special check for background location on Android 10+
        if (permission == android.Manifest.permission.ACCESS_BACKGROUND_LOCATION && 
            android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
            return true
        }
        return ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun stopProtocol() {
        _isServiceRunning.value = false
        serviceScope.cancel()
        if (::locationCallback.isInitialized) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
        audioRecorder?.stopRecording()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        stopProtocol()
    }

    companion object {
        const val ACTION_START = "ACTION_START_EMERGENCY"
        const val ACTION_STOP = "ACTION_STOP_EMERGENCY"

        private val _isServiceRunning = kotlinx.coroutines.flow.MutableStateFlow(false)
        val isServiceRunning = _isServiceRunning.asStateFlow()
    }
}

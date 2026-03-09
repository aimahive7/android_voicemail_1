package com.example.smartvoicemailbox.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.telecom.TelecomManager
import androidx.core.app.NotificationCompat
import com.example.smartvoicemailbox.data.AppDatabase
import com.example.smartvoicemailbox.data.Voicemail
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

class VoicemailBackgroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var mediaRecorder: MediaRecorder? = null
    private var isRecording = false
    private var startTime: Long = 0
    private var outputFilePath: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val notification = NotificationCompat.Builder(this, "voicemail_channel")
            .setContentTitle("Voicemail Service")
            .setContentText("Monitoring incoming call...")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
        startForeground(1, notification)

        val phoneNumber = intent?.getStringExtra("PHONE_NUMBER") ?: "Unknown"

        // Wait 10 seconds before rejecting
        handler.postDelayed({
            handleUnansweredCall(phoneNumber)
        }, 10000)

        return START_NOT_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun handleUnansweredCall(phoneNumber: String) {
        val telecomManager = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
        // End the call to reject it
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            telecomManager.endCall()
        }

        // Simulate playing a greeting message to caller. 
        // Note: Android restricts injecting audio into the phone uplink.
        // After "playing" the greeting, we start recording.
        handler.postDelayed({
            startRecording(phoneNumber)
        }, 3000) // 3 seconds greeting simulation
    }

    private fun startRecording(phoneNumber: String) {
        val fileName = "VM_${System.currentTimeMillis()}.mp3"
        val dir = getExternalFilesDir(null)
        outputFilePath = File(dir, fileName).absolutePath

        mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        try {
            mediaRecorder?.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC) // VOICE_CALL is restricted, using MIC as fallback
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(outputFilePath)
                prepare()
                start()
            }
            isRecording = true
            startTime = System.currentTimeMillis()

            // Record for max 30 seconds
            handler.postDelayed({
                stopRecording(phoneNumber)
            }, 30000)
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
        }
    }

    private fun stopRecording(phoneNumber: String) {
        if (isRecording) {
            try {
                mediaRecorder?.stop()
                mediaRecorder?.release()
                mediaRecorder = null
            } catch (e: Exception) {
                e.printStackTrace()
            }
            isRecording = false
            
            val duration = ((System.currentTimeMillis() - startTime) / 1000).toInt()
            saveVoicemail(phoneNumber, duration)
        }
        stopSelf()
    }

    private fun saveVoicemail(phoneNumber: String, duration: Int) {
        val database = AppDatabase.getDatabase(this)
        val voicemail = Voicemail(
            callerNumber = phoneNumber,
            timestamp = System.currentTimeMillis(),
            duration = duration,
            filePath = outputFilePath
        )
        CoroutineScope(Dispatchers.IO).launch {
            database.voicemailDao().insert(voicemail)
            notifyNewVoicemail(phoneNumber)
        }
    }

    private fun notifyNewVoicemail(phoneNumber: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(this, "voicemail_channel")
            .setContentTitle("New Voicemail")
            .setContentText("You have a new voicemail from $phoneNumber")
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setAutoCancel(true)
            .build()
        notificationManager.notify(2, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "voicemail_channel",
                "Voicemail Service",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}

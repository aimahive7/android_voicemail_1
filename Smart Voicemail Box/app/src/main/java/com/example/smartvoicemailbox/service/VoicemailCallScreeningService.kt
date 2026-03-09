package com.example.smartvoicemailbox.service

import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log

class VoicemailCallScreeningService : CallScreeningService() {
    
    private val handler = Handler(Looper.getMainLooper())

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection == Call.Details.DIRECTION_INCOMING) {
            val phoneNumber = callDetails.handle?.schemeSpecificPart ?: "Unknown"
            
            // Allow the call initially
            val response = CallResponse.Builder()
                .setDisallowCall(false)
                .setRejectCall(false)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build()
            
            respondToCall(callDetails, response)
            
            // Start background service to monitor call state and handle voicemail after 10 seconds
            val intent = Intent(this, VoicemailBackgroundService::class.java).apply {
                putExtra("PHONE_NUMBER", phoneNumber)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
            
            // Note: In a real implementation, we would listen to call state changes.
            // If the call is not answered in 10 seconds, we reject it and record voicemail.
            // The actual rejection and recording happens in the background service.
        }
    }
}

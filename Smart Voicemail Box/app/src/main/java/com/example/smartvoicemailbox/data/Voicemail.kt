package com.example.smartvoicemailbox.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "voicemails")
data class Voicemail(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val callerNumber: String,
    val timestamp: Long,
    val duration: Int, // in seconds
    val filePath: String,
    val isRead: Boolean = false
)

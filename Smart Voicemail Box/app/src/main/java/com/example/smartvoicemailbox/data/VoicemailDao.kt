package com.example.smartvoicemailbox.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VoicemailDao {
    @Query("SELECT * FROM voicemails ORDER BY timestamp DESC")
    fun getAllVoicemails(): Flow<List<Voicemail>>

    @Insert
    suspend fun insert(voicemail: Voicemail)

    @Delete
    suspend fun delete(voicemail: Voicemail)
    
    @Query("UPDATE voicemails SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Int)
}

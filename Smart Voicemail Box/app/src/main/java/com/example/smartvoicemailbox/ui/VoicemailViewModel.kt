package com.example.smartvoicemailbox.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartvoicemailbox.data.AppDatabase
import com.example.smartvoicemailbox.data.Voicemail
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VoicemailViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).voicemailDao()

    val voicemails: StateFlow<List<Voicemail>> = dao.getAllVoicemails()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun deleteVoicemail(voicemail: Voicemail) {
        viewModelScope.launch {
            dao.delete(voicemail)
            val file = java.io.File(voicemail.filePath)
            if(file.exists()) { file.delete() }
        }
    }

    fun markAsRead(id: Int) {
        viewModelScope.launch {
            dao.markAsRead(id)
        }
    }
}

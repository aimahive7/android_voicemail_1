package com.example.smartvoicemailbox.ui

import android.content.Intent
import android.media.MediaPlayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smartvoicemailbox.data.Voicemail
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoicemailApp(viewModel: VoicemailViewModel = viewModel()) {
    val voicemails by viewModel.voicemails.collectAsState()
    val context = LocalContext.current
    var currentlyPlaying by remember { mutableStateOf<Voicemail?>(null) }
    val mediaPlayer = remember { MediaPlayer() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Smart Voicemail Box") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        if (voicemails.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No voicemails yet.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
                items(voicemails) { voicemail ->
                    VoicemailItem(
                        voicemail = voicemail,
                        isPlaying = currentlyPlaying == voicemail,
                        onPlay = {
                            if (currentlyPlaying == voicemail) {
                                mediaPlayer.stop()
                                mediaPlayer.reset()
                                currentlyPlaying = null
                            } else {
                                mediaPlayer.reset()
                                mediaPlayer.setDataSource(voicemail.filePath)
                                mediaPlayer.prepare()
                                mediaPlayer.start()
                                currentlyPlaying = voicemail
                                viewModel.markAsRead(voicemail.id)
                                
                                mediaPlayer.setOnCompletionListener {
                                    currentlyPlaying = null
                                }
                            }
                        },
                        onDelete = { viewModel.deleteVoicemail(voicemail) },
                        onShare = {
                            val file = File(voicemail.filePath)
                            if (file.exists()) {
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "com.example.smartvoicemailbox.provider",
                                    file
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "audio/*"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Voicemail"))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun VoicemailItem(
    voicemail: Voicemail,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (voicemail.isRead) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = voicemail.callerNumber, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            
            val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
            val dateString = dateFormat.format(Date(voicemail.timestamp))
            Text(text = "$dateString • ${voicemail.duration} sec", style = MaterialTheme.typography.bodyMedium)
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onPlay) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Stop" else "Play",
                        tint = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "Share")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

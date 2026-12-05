package com.criminalmusic.app

import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

private data class Song(val id: Long, val title: String, val artist: String, val uri: android.net.Uri)

class MainActivity : ComponentActivity() {
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        player = ExoPlayer.Builder(this).build()
        setContent { CriminalMusicScreen() }
    }

    @Composable
    private fun CriminalMusicScreen() {
        var songs by remember { mutableStateOf(emptyList<Song>()) }
        var selected by remember { mutableStateOf<Song?>(null) }
        var playing by remember { mutableStateOf(false) }
        var permissionGranted by remember { mutableStateOf(hasAudioPermission()) }

        fun loadSongs() {
            val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST)
            val found = mutableListOf<Song>()
            contentResolver.query(collection, projection, "${MediaStore.Audio.Media.IS_MUSIC} != 0", null, "${MediaStore.Audio.Media.TITLE} ASC")?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    found += Song(id, cursor.getString(titleCol) ?: "Faixa sem título", cursor.getString(artistCol) ?: "Artista desconhecido", ContentUris.withAppendedId(collection, id))
                }
            }
            songs = found
        }

        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            permissionGranted = granted
            if (granted) loadSongs()
        }

        LaunchedEffect(Unit) {
            if (hasAudioPermission()) loadSongs()
        }

        MaterialTheme(colorScheme = darkColorScheme(
            primary = Color(0xFFE50914), background = Color(0xFF090909),
            surface = Color(0xFF171717), onSurface = Color.White
        )) {
            Column(Modifier.fillMaxSize().background(Color(0xFF090909)).padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MusicNote, null, tint = Color(0xFFE50914), modifier = Modifier.size(34.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("CRIMINAL", color = Color.White, fontWeight = FontWeight.Black, style = MaterialTheme.typography.headlineSmall)
                        Text("MUSIC PLAYER", color = Color(0xFFE50914), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = { if (permissionGranted) loadSongs() else permissionLauncher.launch(audioPermission()) }) {
                        Icon(Icons.Default.Refresh, "Atualizar biblioteca", tint = Color.White)
                    }
                }
                Spacer(Modifier.height(24.dp))
                Text("SUA BIBLIOTECA", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("${songs.size} músicas encontradas", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                if (!permissionGranted) {
                    Button(onClick = { permissionLauncher.launch(audioPermission()) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914))) {
                        Text("LIBERAR ACESSO ÀS MÚSICAS")
                    }
                } else if (songs.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Nenhuma música encontrada no aparelho.", color = Color.LightGray)
                    }
                } else {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(songs, key = { it.id }) { song ->
                            Row(
                                Modifier.fillMaxWidth().background(Color(0xFF191919), RoundedCornerShape(12.dp))
                                    .clickable {
                                        selected = song
                                        player?.setMediaItem(MediaItem.fromUri(song.uri))
                                        player?.prepare()
                                        player?.play()
                                        playing = true
                                    }.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.MusicNote, null, tint = Color(0xFFE50914), modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                    Text(song.artist, color = Color.LightGray, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                }
                                if (selected?.id == song.id && playing) Icon(Icons.Default.PlayArrow, "Tocando", tint = Color(0xFFE50914))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().background(Color(0xFF202020), RoundedCornerShape(16.dp)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(selected?.title ?: "Nada tocando", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(selected?.artist ?: "Escolha uma música da biblioteca", color = Color.LightGray, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                    IconButton(onClick = {
                        if (player?.isPlaying == true) { player?.pause(); playing = false }
                        else if (selected != null) { player?.play(); playing = true }
                    }) {
                        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, "Reproduzir ou pausar", tint = Color(0xFFE50914), modifier = Modifier.size(36.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Gratuito • Sem anúncios • Black & Red", color = Color.Gray, style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }

    private fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, audioPermission()) == PackageManager.PERMISSION_GRANTED

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}

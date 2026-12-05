package com.criminalmusic.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF090909)
private val Panel = Color(0xFF171717)
private val Accent = Color(0xFFE50925)
private val Muted = Color(0xFF999999)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CriminalMusicApp() }
    }
}

@Composable
fun CriminalMusicApp() {
    var isPlaying by remember { mutableStateOf(false) }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF26070D), Background)))
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = Accent)
                        Text(
                            "CRIMINAL MUSIC",
                            modifier = Modifier.padding(start = 10.dp),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp
                        )
                    }
                    Spacer(Modifier.height(34.dp))
                    Text("SEU SOM. SUAS REGRAS.", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Text("Sua biblioteca musical, sem anúncios.", color = Muted, fontSize = 14.sp)
                    Spacer(Modifier.height(28.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .background(Panel, RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = Accent, modifier = Modifier.height(92.dp))
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("TOCANDO AGORA", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Nenhuma música selecionada", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("Escolha uma faixa da sua biblioteca para começar", color = Muted, fontSize = 13.sp)
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {}) { Icon(Icons.Default.SkipPrevious, contentDescription = "Anterior", tint = Color.White) }
                        IconButton(
                            onClick = { isPlaying = !isPlaying },
                            modifier = Modifier.background(Accent, CircleShape)
                        ) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Reproduzir",
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = {}) { Icon(Icons.Default.SkipNext, contentDescription = "Próxima", tint = Color.White) }
                    }
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Panel, RoundedCornerShape(18.dp))
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, tint = Accent)
                            Text(" Minha biblioteca", color = Color.White, fontWeight = FontWeight.Medium)
                        }
                        Icon(Icons.Default.FavoriteBorder, contentDescription = "Favoritos", tint = Muted)
                    }
                    Text(
                        "VERSÃO INICIAL • 1.0.0",
                        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                        color = Muted,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

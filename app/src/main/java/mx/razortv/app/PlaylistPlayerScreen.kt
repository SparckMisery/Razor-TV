package mx.razortv.app

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

private data class PlaylistEntry(val name: String, val url: String)

@Composable
internal fun PlaylistPlayerScreen() {
    val context = LocalContext.current
    var playlistUrl by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf(emptyList<PlaylistEntry>()) }
    var status by remember { mutableStateOf("Pega la dirección de una lista M3U/M3U8 autorizada para cargar sus canales.") }
    var loading by remember { mutableStateOf(false) }
    var currentTitle by remember { mutableStateOf("Sin reproducción") }

    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()
            setAudioAttributes(audioAttributes, true)
            setHandleAudioBecomingNoisy(true)
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF100309)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("REPRODUCTOR", color = Color.White, style = MaterialTheme.typography.titleLarge)
        Text("Audio optimizado con gestión de foco del sistema y pausa al desconectar audífonos.", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.bodySmall)
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            },
            update = { it.player = player },
            modifier = Modifier.fillMaxWidth().height(220.dp)
        )
        Text(currentTitle, color = Color.White, style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = playlistUrl,
            onValueChange = { playlistUrl = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("URL de lista M3U/M3U8") },
            placeholder = { Text("https://.../playlist.m3u") },
            singleLine = true
        )
        Button(
            enabled = playlistUrl.startsWith("https://") || playlistUrl.startsWith("http://"),
            onClick = {
                loading = true
                status = "Cargando lista…"
            }
        ) {
            Text(if (loading) "Cargando…" else "Cargar lista")
        }
        LaunchedEffect(loading, playlistUrl) {
            if (loading) {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        URL(playlistUrl).openConnection().apply {
                            connectTimeout = 12000
                            readTimeout = 15000
                            setRequestProperty("User-Agent", "RazorTV/0.7")
                        }.getInputStream().bufferedReader().use { reader ->
                            val parsed = mutableListOf<PlaylistEntry>()
                            var pendingName = "Canal"
                            reader.forEachLine { line ->
                                val value = line.trim()
                                when {
                                    value.startsWith("#EXTINF", true) -> {
                                        pendingName = value.substringAfterLast(",").trim().ifBlank { "Canal" }
                                    }
                                    value.isNotEmpty() && !value.startsWith("#") &&
                                        (value.startsWith("https://") || value.startsWith("http://")) -> {
                                        parsed.add(PlaylistEntry(pendingName, value))
                                    }
                                }
                            }
                            parsed
                        }
                    }
                }
                result.onSuccess {
                    entries = it
                    status = if (it.isEmpty()) "No se encontraron canales reproducibles en esa lista." else "Se cargaron ${it.size} entradas. Selecciona una para reproducir."
                }.onFailure {
                    status = "No se pudo cargar la lista: ${it.message ?: "error de red"}"
                }
                loading = false
            }
        }
        Text(status, color = Color(0xFFB9AAB0), style = MaterialTheme.typography.bodySmall)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(entries) { entry ->
                Surface(
                    color = Color(0xFF210711),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().clickable {
                        currentTitle = entry.name
                        player.setMediaItem(MediaItem.fromUri(Uri.parse(entry.url)))
                        player.prepare()
                        player.playWhenReady = true
                    }
                ) {
                    Text(entry.name, color = Color.White, modifier = Modifier.padding(13.dp))
                }
            }
        }
    }
}

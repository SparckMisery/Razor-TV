package mx.razortv.app

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

private data class PlaylistEntry(
    val name: String,
    val url: String,
    val source: String,
    val info: String = ""
)

private data class PlaylistSource(
    val name: String,
    val url: String,
    val officialLiveOnly: Boolean = false
)

@Composable
internal fun PlaylistPlayerScreen(section: String) {
    val context = LocalContext.current
    var entries by remember(section) { mutableStateOf(emptyList<PlaylistEntry>()) }
    var status by remember(section) { mutableStateOf("Conectando con los catálogos…") }
    var loading by remember(section) { mutableStateOf(true) }
    var currentTitle by remember { mutableStateOf("Selecciona un contenido") }

    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()
            setAudioAttributes(audioAttributes, true)
            setHandleAudioBecomingNoisy(true)
            repeatMode = Player.REPEAT_MODE_OFF
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    status = "No se pudo reproducir este canal: ${error.errorCodeName}. Prueba otro enlace."
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_BUFFERING) status = "Conectando con la señal…"
                    if (playbackState == Player.STATE_READY) status = "Reproduciendo: $currentTitle"
                }
            })
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }

    val sources = remember(section) {
        when (section) {
            "TV en vivo" -> listOf(
                PlaylistSource(
                    "Canales gratuitos de México · Nexonic",
                    "https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/countries/mx.m3u"
                ),
                PlaylistSource(
                    "Canales en español · Nexonic (solo tier oficial)",
                    "https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/languages/es.m3u",
                    officialLiveOnly = true
                )
            )
            "Películas" -> listOf(
                PlaylistSource(
                    "Películas de dominio público y licencias abiertas · Nexonic",
                    "https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/vod/movies.m3u"
                )
            )
            "Series" -> listOf(
                PlaylistSource(
                    "Series de dominio público y licencias abiertas · Nexonic",
                    "https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/vod/series.m3u"
                )
            )
            "Anime" -> (context.getSharedPreferences("razor_tv_settings", android.content.Context.MODE_PRIVATE)
                .getStringSet("custom_anime_playlists", emptySet()) ?: emptySet())
                .mapIndexed { index, url -> PlaylistSource("Tu lista de anime ${index + 1}", url) }
            else -> emptyList()
        }
    }

    LaunchedEffect(section) {
        loading = true
        status = "Conectando con ${sources.size} fuente(s)…"
        val result = withContext(Dispatchers.IO) {
            val loaded = mutableListOf<PlaylistEntry>()
            if (section == "TV en vivo") {
                loaded.add(PlaylistEntry(
                    "Canal Once · señal internacional",
                    "https://vivo.canaloncelive.tv/secureoncedos/oncedigital/playlist.m3u8",
                    "Canal Once · señal internacional oficial"
                ))
            }
            val errors = mutableListOf<String>()
            sources.forEach { source ->
                runCatching {
                    val parsed = URL(source.url).openConnection().apply {
                        connectTimeout = 15000
                        readTimeout = 20000
                        setRequestProperty("User-Agent", "RazorTV/0.8")
                    }.getInputStream().bufferedReader().use { reader ->
                        val found = mutableListOf<PlaylistEntry>()
                        var title = "Contenido"
                        var metadata = ""
                        var tier = ""
                        var pending = false
                        reader.forEachLine { raw ->
                            val line = raw.trim()
                            when {
                                line.startsWith("#EXTINF", true) -> {
                                    pending = true
                                    title = line.substringAfterLast(",").trim().ifBlank { "Contenido" }
                                    val attrs = line.substringBeforeLast(",")
                                    tier = Regex("x-tier=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                                        .find(attrs)?.groupValues?.getOrNull(1).orEmpty()
                                    val group = Regex("group-title=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                                        .find(attrs)?.groupValues?.getOrNull(1).orEmpty()
                                    val licence = Regex("x-licen[cs]e=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                                        .find(attrs)?.groupValues?.getOrNull(1).orEmpty()
                                    metadata = listOf(group, licence).filter { it.isNotBlank() }.joinToString(" · ")
                                }
                                pending && line.startsWith("http", true) -> {
                                    val isCommunity = tier.equals("community", true)
                                    if (!source.officialLiveOnly || !isCommunity) {
                                        found.add(PlaylistEntry(title, line, source.name, metadata))
                                    }
                                    pending = false
                                }
                                line.isNotBlank() && !line.startsWith("#") -> pending = false
                            }
                        }
                        found
                    }
                    loaded.addAll(parsed)
                }.onFailure {
                    errors.add("${source.name}: ${it.message ?: "error de conexión"}")
                }
            }
            loaded.distinctBy { it.url }.take(1000) to errors
        }
        entries = result.first
        val count = result.first.size
        status = when {
            count > 0 && result.second.isEmpty() -> "Listo: $count contenidos conectados automáticamente."
            count > 0 -> "Se cargaron $count contenidos. Una fuente no respondió."
            else -> "No se pudieron cargar contenidos. Revisa tu conexión e inténtalo más tarde."
        }
        loading = false
    }

    Column(
        Modifier.fillMaxWidth().wrapContentHeight().background(Color(0xFF100309)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            when (section) {
                "TV en vivo" -> "CANALES EN VIVO"
                "Películas" -> "PELÍCULAS GRATUITAS"
                "Anime" -> "ANIME · TUS LISTAS M3U"
                else -> "SERIES GRATUITAS"
            },
            color = Color.White,
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            "Fuentes integradas. Se cargan automáticamente al abrir esta sección.",
            color = Color(0xFFFF6B8A),
            style = MaterialTheme.typography.bodySmall
        )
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
        Text(status, color = Color(0xFFB9AAB0), style = MaterialTheme.typography.bodySmall)
        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFFF1744),
                trackColor = Color(0xFF3B1725)
            )
        }
        if (!loading && entries.isEmpty()) {
            Text(
                "Las fuentes están configuradas; el servidor no respondió o no publicó elementos disponibles en este momento.",
                color = Color(0xFFFFB4C1),
                style = MaterialTheme.typography.bodySmall
            )
        }
        entries.take(180).forEach { entry ->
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
                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(entry.name, color = Color.White)
                    Text(entry.source, color = Color(0xFFFF6B8A), style = MaterialTheme.typography.labelSmall)
                    if (entry.info.isNotBlank()) {
                        Text(entry.info, color = Color(0xFFB9AAB0), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

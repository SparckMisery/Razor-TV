package mx.razortv.app

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.PlaybackException
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

private data class PlaylistEntry(
    val name: String,
    val url: String,
    val groupTitle: String = "",
    val licence: String = "",
    val contentType: String = "",
    val year: String = ""
)

private data class PlaylistSource(
    val name: String,
    val url: String,
    val officialLiveOnly: Boolean = false,
    val expectedTier: String? = null
)

@Composable
internal fun PlaylistPlayerScreen(section: String) {
    val context = LocalContext.current
    var entries by remember(section) { mutableStateOf(emptyList<PlaylistEntry>()) }
    var status by remember(section) { mutableStateOf("Conectando con los catálogos…") }
    var loading by remember(section) { mutableStateOf(true) }
    var currentTitle by remember { mutableStateOf("Selecciona un contenido") }
    var expandedSeries by remember { mutableStateOf<Set<String>>(emptySet()) }

    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            // Preferir español latino/México tanto en audio como en subtítulos.
            trackSelectionParameters = trackSelectionParameters
                .buildUpon()
                .setPreferredAudioLanguages("es-419", "es-MX", "es")
                .setPreferredTextLanguages("es-419", "es-MX", "es")
                .setSelectUndeterminedTextLanguage(false)
                .build()
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build()
            setAudioAttributes(audioAttributes, true)
            setHandleAudioBecomingNoisy(true)
            repeatMode = Player.REPEAT_MODE_OFF
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    status = when (error.errorCode) {
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Se perdió la conexión. Comprueba tu internet e intenta de nuevo."
                        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
                        PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED -> "El formato de esta transmisión no es compatible o está dañado."
                        PlaybackException.ERROR_CODE_DRM_UNSUPPORTED_SCHEME,
                        PlaybackException.ERROR_CODE_DRM_CONTENT_ERROR -> "Esta transmisión requiere una protección que el reproductor no puede abrir."
                        else -> "No se pudo reproducir este canal (${error.errorCodeName}). Prueba otro contenido."
                    }
                }
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_BUFFERING) status = "Conectando con la señal…"
                    if (playbackState == Player.STATE_READY) status = ""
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
                    "https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/countries/mx.m3u",
                    officialLiveOnly = true
                ),
                PlaylistSource(
                    "Canales en español · Nexonic (solo tier oficial)",
                    "https://raw.githubusercontent.com/nexonic-technologies/nexonic-iptv/main/playlists/languages/es.m3u",
                    officialLiveOnly = true
                )
            )
            "Películas" -> emptyList()
            "Series" -> emptyList()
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
            if (section == "Favoritos") {
                val prefs = context.getSharedPreferences("razor_tv_settings", android.content.Context.MODE_PRIVATE)
                (prefs.getStringSet("favorite_stream_urls", emptySet()) ?: emptySet()).forEach { url ->
                    loaded.add(PlaylistEntry(prefs.getString("favorite_stream_name_${url}", "Canal favorito") ?: "Canal favorito", url))
                }
            }
            if (section == "TV en vivo") {
                loaded.add(PlaylistEntry(
                    "Canal Once",
                    "https://vivo.canaloncelive.tv/secureoncedos/oncedigital/playlist.m3u8"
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
                        var groupTitle = ""
                        var licence = ""
                        var contentType = ""
                        var tier = ""
                        var year = ""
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
                                    groupTitle = Regex("group-title=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                                        .find(attrs)?.groupValues?.getOrNull(1).orEmpty()
                                    licence = Regex("x-licen[cs]e=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                                        .find(attrs)?.groupValues?.getOrNull(1).orEmpty()
                                    contentType = Regex("x-type=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                                        .find(attrs)?.groupValues?.getOrNull(1).orEmpty()
                                    year = Regex("(?:tvg-year|x-year|year|date)=\"?(\\d{4})", RegexOption.IGNORE_CASE)
                                        .find(attrs)?.groupValues?.getOrNull(1).orEmpty()
                                }
                                pending && line.startsWith("http", true) -> {
                                    val isCommunity = tier.equals("community", true)
                                    val tierMatches = when (source.expectedTier) {
                                        "free-vod" -> tier.equals("free-vod", true) && licence.isNotBlank()
                                        else -> true
                                    }
                                    val typeMatches = when (section) {
                                        "Películas" -> contentType.equals("movie", true)
                                        "Series" -> contentType.equals("series", true)
                                        else -> true
                                    }
                                    if ((!source.officialLiveOnly || !isCommunity) && tierMatches && typeMatches) {
                                        found.add(PlaylistEntry(
                                            title, line, groupTitle.ifBlank { title }, licence, contentType, year
                                        ))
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
                    errors.add("error de conexión")
                }
            }
            loaded.distinctBy {
                if (section == "TV en vivo") it.name.trim().lowercase(java.util.Locale.ROOT) else it.url
            }.sortedBy { it.name.trim().lowercase(java.util.Locale.ROOT) }.take(5000) to errors
        }
        entries = result.first
        val count = entries.size
        status = when {
            count > 0 && result.second.isEmpty() -> ""
            count > 0 -> ""
            section == "Favoritos" && count == 0 -> "Todavía no has guardado canales favoritos."
            section == "Películas" -> "Se retiraron las listas anteriores porque ofrecían títulos poco relevantes y sin idioma confirmado. El catálogo volverá cuando encontremos una fuente autorizada para México."
            section == "Series" -> "Se retiró la lista anterior: no cumplía con el idioma ni la selección de series que buscas. No hay una fuente nueva autorizada verificada todavía."
            else -> "No se pudieron cargar contenidos. Revisa tu conexión e inténtalo más tarde."
        }
        loading = false
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF100309))) {
        Image(painter = painterResource(id = R.drawable.ic_razor_tv), contentDescription = null, modifier = Modifier.align(Alignment.Center).size(300.dp).alpha(0.055f))
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(when (section) { "TV en vivo" -> "CANALES EN VIVO"; "Películas" -> "PELÍCULAS · 2000+"; "Anime" -> "ANIME · TUS LISTAS M3U"; else -> "SERIES · CAPÍTULOS" }, color = Color.White, style = MaterialTheme.typography.titleLarge)
        AndroidView(factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = true; setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING) } }, update = { it.player = player }, modifier = Modifier.fillMaxWidth().height(if (section == "Anime") 150.dp else 180.dp))
        if (section != "Anime" && currentTitle != "Selecciona un contenido") Text(currentTitle, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        if (status.isNotBlank()) Text(status, color = Color(0xFFFFB4C1), style = MaterialTheme.typography.bodySmall, maxLines = 1)
        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Color(0xFFFF1744))
        if (!loading && entries.isEmpty()) Text(if (section == "Películas") "No se encontraron películas con licencia verificable en este momento." else if (section == "Series") "No se encontraron episodios con licencia verificable en este momento." else if (section == "Anime") "Todavía no hay una fuente de episodios de anime con reproducción directa y derechos verificables. No usamos YouTube ni enlaces externos." else "No hay contenidos disponibles. Agrega una lista M3U/M3U8 autorizada.", color = Color(0xFFFFB4C1))
        val seriesGroups = remember(entries) { entries.groupBy { it.groupTitle.ifBlank { it.name } }.toSortedMap() }
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            if (section == "Series") {
                items(seriesGroups.entries.toList(), key = { it.key }) { group ->
                    val isExpanded = expandedSeries.contains(group.key)
                    Surface(
                        color = Color(0xFF210711),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().clickable {
                            expandedSeries = if (isExpanded) expandedSeries - group.key else expandedSeries + group.key
                        }
                    ) {
                        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(group.key, color = Color.White)
                                    Text("${group.value.size} capítulos disponibles", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.labelSmall)
                                }
                                Text(if (isExpanded) "−" else "+", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.titleLarge)
                            }
                            if (isExpanded) {
                                group.value.forEach { episode ->
                                    TextButton(
                                        onClick = {
                                            currentTitle = episode.name
                                            player.setMediaItem(MediaItem.fromUri(Uri.parse(episode.url)))
                                            player.prepare()
                                            player.playWhenReady = true
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text(episode.name, color = Color.White) }
                                }
                            }
                        }
                    }
                }
            } else {
                items(entries.take(1000), key = { it.url }) { entry ->
                    val prefs = context.getSharedPreferences("razor_tv_settings", android.content.Context.MODE_PRIVATE)
                    val favoriteUrls = remember { mutableStateListOf<String>().apply {
                        addAll(prefs.getStringSet("favorite_stream_urls", emptySet()) ?: emptySet())
                    } }
                    val isFavorite = favoriteUrls.contains(entry.url)
                    Surface(color = Color(0xFF210711), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable {
                                currentTitle = entry.name
                                player.setMediaItem(MediaItem.fromUri(Uri.parse(entry.url)))
                                player.prepare()
                                player.playWhenReady = true
                            }, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(entry.name, color = Color.White)
                            }
                            IconButton(onClick = {
                                if (isFavorite) {
                                    favoriteUrls.remove(entry.url)
                                    prefs.edit().putStringSet("favorite_stream_urls", favoriteUrls.toSet())
                                        .remove("favorite_stream_name_${entry.url}").apply()
                                } else {
                                    favoriteUrls.add(entry.url)
                                    prefs.edit().putStringSet("favorite_stream_urls", favoriteUrls.toSet())
                                        .putString("favorite_stream_name_${entry.url}", entry.name).apply()
                                }
                            }) {
                                Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Favorito",
                                    tint = if (isFavorite) Color(0xFFFF1744) else Color(0xFFB9AAB0))
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

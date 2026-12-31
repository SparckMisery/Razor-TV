package mx.razortv.app

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

private data class OfficialAnimeVideo(
    val title: String,
    val detail: String,
    val videoId: String
)

private val officialAnimeVideos = listOf(
    OfficialAnimeVideo(
        "Saint Seiya: The Lost Canvas · Episodio 1",
        "Español latino · TMS Anime Latino (canal oficial)",
        "4pIw2LQkpdI"
    ),
    OfficialAnimeVideo(
        "Saint Seiya: The Lost Canvas · Episodio 2",
        "Español latino · TMS Anime Latino (canal oficial)",
        "6Vbl9PMI2sg"
    ),
    OfficialAnimeVideo(
        "KenIchi · Episodio 1",
        "Español latino · TMS Anime Latino (canal oficial)",
        "YC0ZguDO6gg"
    )
)

@Composable
internal fun AnimeHubScreen() {
    var tab by remember { mutableStateOf("Oficial") }
    var selected by remember { mutableStateOf(officialAnimeVideos.first()) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF100309)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("ANIME", color = Color.White, style = MaterialTheme.typography.headlineSmall)
        Text(
            "Episodios oficiales en español y tus propias listas, separados para que el catálogo no dependa de M3U.",
            color = Color(0xFFB9AAB0),
            style = MaterialTheme.typography.bodySmall
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Oficial", "Mis listas", "Reproductor").forEach { option ->
                FilterChip(
                    selected = tab == option,
                    onClick = { tab = option },
                    label = { Text(option) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF650018),
                        selectedLabelColor = Color.White,
                        labelColor = Color(0xFFB9AAB0)
                    )
                )
            }
        }
        when (tab) {
            "Oficial" -> {
                Text("TMS ANIME LATINO · REPRODUCTOR INTEGRADO", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.labelMedium)
                Text(selected.title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(selected.detail, color = Color(0xFFB9AAB0), style = MaterialTheme.typography.labelSmall)
                OfficialYouTubePlayer(selected.videoId, Modifier.fillMaxWidth().height(220.dp))
                Text("Contenido publicado por el canal verificado de TMS. El video se reproduce mediante el reproductor oficial incrustado; Razor TV no descarga ni retransmite el archivo.", color = Color(0xFFB9AAB0), style = MaterialTheme.typography.bodySmall)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(officialAnimeVideos) { video ->
                        Surface(
                            color = if (selected.videoId == video.videoId) Color(0xFF4A0B20) else Color(0xFF210711),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().clickable { selected = video }
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(video.title, color = Color.White)
                                Text(video.detail, color = Color(0xFFFF6B8A), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            "Mis listas" -> {
                Text("ADMINISTRAR LISTAS M3U", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.labelMedium)
                Text("Agrega o elimina tus listas aquí. No se mezclan con el catálogo oficial.", color = Color(0xFFB9AAB0), style = MaterialTheme.typography.bodySmall)
                AnimePlaylistManager()
            }
            else -> PlaylistPlayerScreen("Anime")
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OfficialYouTubePlayer(videoId: String, modifier: Modifier = Modifier) {
    key(videoId) {
        AndroidView(
            modifier = modifier,
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = true
                    webChromeClient = WebChromeClient()
                    webViewClient = WebViewClient()
                    setBackgroundColor(android.graphics.Color.BLACK)
                    val html = """
                        <!doctype html>
                        <html>
                        <head>
                          <meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1">
                          <style>
                            html, body { margin:0; padding:0; width:100%; height:100%; background:#000; overflow:hidden; }
                            iframe { position:absolute; inset:0; width:100%; height:100%; border:0; }
                          </style>
                        </head>
                        <body>
                          <iframe
                            src="https://www.youtube.com/embed/$videoId?playsinline=1&rel=0"
                            title="Reproductor oficial de TMS Anime Latino"
                            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
                            referrerpolicy="strict-origin-when-cross-origin"
                            allowfullscreen>
                          </iframe>
                        </body>
                        </html>
                    """.trimIndent()
                    loadDataWithBaseURL("https://www.youtube.com/", html, "text/html", "UTF-8", null)
                }
            },
            update = { }
        )
    }
}

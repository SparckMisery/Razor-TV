package mx.razortv.app

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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

private data class OfficialAnimeSeries(
    val title: String,
    val detail: String,
    val playlistId: String
)

private val officialAnimeCatalog = listOf(
    OfficialAnimeSeries(
        "We Rent Tsukumogami",
        "Episodios completos · Español latino",
        "PLhLIuhReJ4ce4iS1HdgG9-GL9w179lnzM"
    ),
    OfficialAnimeSeries(
        "La Rana Raponchi",
        "Episodios completos · Español latino",
        "PLhLIuhReJ4ceor-g8l7Hnk5YBjlPJgIVu"
    ),
    OfficialAnimeSeries(
        "Brave 10",
        "Episodios completos · Español latino",
        "PLhLIuhReJ4cdIcf5nP50LRagF8tO1dX8P"
    ),
    OfficialAnimeSeries(
        "Yowamushi Pedal Grande Road",
        "Episodios completos · Subtítulos en español",
        "PLhLIuhReJ4cdhlYwrTJqQZMUd49UQydFU"
    )
)

@Composable
internal fun AnimeHubScreen() {
    var tab by remember { mutableStateOf("Catálogo") }
    var selected by remember { mutableStateOf(officialAnimeCatalog.first()) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF100309)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("ANIME", color = Color.White, style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Anime en vivo", "Catálogo", "Mis listas", "Reproductor").forEach { option ->
                FilterChip(
                    selected = tab == option,
                    onClick = { tab = option },
                    label = { Text(option, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF650018),
                        selectedLabelColor = Color.White,
                        labelColor = Color(0xFFB9AAB0)
                    )
                )
            }
        }
        when (tab) {
            "Anime en vivo" -> {
                Column(
                    Modifier.fillMaxWidth().weight(1f).background(Color(0xFF210711), RoundedCornerShape(14.dp)).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ANIME EN VIVO", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Todavía no encontramos una señal continua de anime con autorización verificable para México. Preferimos dejar esta sección lista antes que mostrar canales inactivos o retransmisiones no autorizadas.",
                        color = Color(0xFFB9AAB0),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            "Catálogo" -> {
                Text("SERIES CON EPISODIOS", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.labelMedium)
                Text(selected.title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(selected.detail, color = Color(0xFFB9AAB0), style = MaterialTheme.typography.labelSmall)
                OfficialYouTubePlaylistPlayer(selected.playlistId, Modifier.fillMaxWidth().height(220.dp))
                Text(
                    "Los episodios se reproducen dentro de Razor TV.",
                    color = Color(0xFFB9AAB0),
                    style = MaterialTheme.typography.bodySmall
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(officialAnimeCatalog, key = { it.playlistId }) { series ->
                        Surface(
                            color = if (selected.playlistId == series.playlistId) Color(0xFF4A0B20) else Color(0xFF210711),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().clickable { selected = series }
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(series.title, color = Color.White)
                                Text(series.detail, color = Color(0xFFFF6B8A), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            "Mis listas" -> {
                Text("TUS LISTAS", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.labelMedium)
                AnimePlaylistManager()
            }
            else -> PlaylistPlayerScreen("Anime")
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun OfficialYouTubePlaylistPlayer(playlistId: String, modifier: Modifier = Modifier) {
    key(playlistId) {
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
                            src="https://www.youtube.com/embed/videoseries?list=$playlistId&playsinline=1&rel=0"
                            title="Lista oficial de episodios de anime"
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

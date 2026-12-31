package mx.razortv.app

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
internal fun AnimeHubScreen() {
    var tab by remember { mutableStateOf("Catálogo") }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF100309)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("ANIME", color = Color.White, style = MaterialTheme.typography.headlineSmall)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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
                    Modifier.fillMaxWidth().weight(1f)
                        .background(Color(0xFF210711), RoundedCornerShape(14.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("ANIME EN VIVO", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Todavía no encontramos una señal continua de anime con autorización verificable y reproducción directa para México. Esta sección queda preparada, sin canales de terceros ni retransmisiones dudosas.",
                        color = Color(0xFFB9AAB0),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            "Catálogo" -> {
                Text("EPISODIOS DE TUS LISTAS", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.labelMedium)
                Text(
                    "Aquí se cargan los capítulos de las listas M3U que agregues. La reproducción utiliza el reproductor integrado de Razor TV; no abrimos YouTube ni páginas externas.",
                    color = Color(0xFFB9AAB0),
                    style = MaterialTheme.typography.bodySmall
                )
                Box(Modifier.weight(1f)) {
                    PlaylistPlayerScreen("Anime")
                }
            }
            "Mis listas" -> {
                Text("TUS LISTAS DE ANIME", color = Color(0xFFFF6B8A), style = MaterialTheme.typography.labelMedium)
                AnimePlaylistManager()
            }
            else -> {
                Box(Modifier.weight(1f)) {
                    PlaylistPlayerScreen("Anime")
                }
            }
        }
    }
}

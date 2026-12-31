package mx.razortv.app

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF100309)
private val Surface = Color(0xFF210711)
private val Red = Color(0xFFFF1744)
private val Blue = Color(0xFFFF6B8A)
private val Muted = Color(0xFF9AA6B8)

private data class CatalogItem(
    val title: String,
    val kind: String,
    val description: String,
    val tag: String
)

private val sampleItems = emptyList<CatalogItem>()

private val sections = listOf("Inicio", "TV en vivo", "Películas", "Series", "Anime", "Deportes", "Favoritos")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RazorTvApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RazorTvApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("razor_tv_settings", Context.MODE_PRIVATE) }
    var selectedSection by remember { mutableStateOf("Inicio") }
    var query by remember { mutableStateOf("") }
    var selectedItem by remember { mutableStateOf<CatalogItem?>(null) }
    val favorites = remember {
        mutableStateListOf<String>().apply {
            addAll(prefs.getStringSet("favorite_titles", emptySet()) ?: emptySet())
        }
    }
    LaunchedEffect(favorites.toList()) {
        prefs.edit().putStringSet("favorite_titles", favorites.toSet()).apply()
    }

    val filtered = sampleItems.filter { item ->
        (selectedSection == "Inicio" || selectedSection == "Favoritos" ||
            item.kind == selectedSection) &&
            (selectedSection != "Favoritos" || favorites.contains(item.title)) &&
            (item.title.contains(query, true) || item.description.contains(query, true))
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Background, surface = Surface, primary = Red,
        secondary = Blue, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Background,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF1A0710)) {
                    val shown = listOf("Inicio", "TV en vivo", "Películas", "Series", "Anime", "Favoritos")
                    shown.forEach { name ->
                        NavigationBarItem(
                            selected = selectedSection == name,
                            onClick = { selectedSection = name; selectedItem = null },
                            icon = {
                                Icon(
                                    imageVector = when (name) {
                                        "TV en vivo" -> Icons.Default.LiveTv
                                        "Películas" -> Icons.Default.Movie
                                        "Anime" -> Icons.Default.SportsEsports
                                        "Favoritos" -> Icons.Default.Favorite
                                        else -> Icons.Default.Tv
                                    }, contentDescription = name
                                )
                            },
                            label = { Text(name, fontSize = 9.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Red, selectedTextColor = Red,
                                indicatorColor = Color(0xFF4A0B20),
                                unselectedIconColor = Muted, unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().background(Background)) {
                Image(
                    painter = painterResource(id = R.drawable.ic_razor_tv),
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.Center).size(320.dp).alpha(0.045f)
                )
                Column(
                    Modifier.fillMaxSize().padding(padding)
                ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(painter = painterResource(id = R.drawable.ic_razor_tv), contentDescription = "Logo Razor TV", modifier = Modifier.size(54.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("RAZOR", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                        Text("TV", color = Red, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
                    }
                    Text("v0.10", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                if (selectedItem == null) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        placeholder = { Text("Buscar películas, series o anime…", color = Muted) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = Blue) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Red, unfocusedBorderColor = Color(0xFF30394A),
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                        )
                    )

                    if (selectedSection == "Inicio") {
                        HeroBanner(onClick = { selectedSection = "Películas" })
                        Text("Explora Razor TV", modifier = Modifier.padding(start = 18.dp, top = 4.dp, bottom = 10.dp),
                            color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Películas", "Series", "Anime").forEach { cat ->
                                Surface(
                                    modifier = Modifier.weight(1f).clickable { selectedSection = cat },
                                    color = Surface, shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(Modifier.padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(if (cat == "Películas") Icons.Default.Movie else if (cat == "Series") Icons.Default.Tv else Icons.Default.SportsEsports,
                                            null, tint = if (cat == "Anime") Blue else Red)
                                        Spacer(Modifier.height(5.dp))
                                        Text(cat, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AnimePlaylistManager()
                    } else {
                        Text(selectedSection, modifier = Modifier.padding(start = 18.dp, top = 18.dp, bottom = 12.dp),
                            color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    }

                    if (selectedSection in listOf("TV en vivo", "Anime", "Películas", "Series", "Favoritos")) {
                        if (selectedSection == "Anime") OfficialTmsAnimeCard()
                        PlaylistPlayerScreen(selectedSection)
                    } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (selectedSection == "TV en vivo" || selectedSection == "Deportes") {
                            item {
                                Text("Las fuentes gratuitas y oficiales se cargan automáticamente. Los catálogos comunitarios sin autorización comprobada se excluyen.",
                                    color = Muted, fontSize = 13.sp, modifier = Modifier.padding(8.dp))
                            }
                        }
                        items(filtered) { item ->
                            CatalogCard(
                                item = item,
                                isFavorite = favorites.contains(item.title),
                                onOpen = { selectedItem = item },
                                onFavorite = {
                                    if (favorites.contains(item.title)) favorites.remove(item.title)
                                    else favorites.add(item.title)
                                }
                            )
                        }
                        if (filtered.isEmpty() && selectedSection != "TV en vivo" && selectedSection != "Deportes") {
                            item { Text("Todavía no hay títulos en esta sección.", color = Muted, modifier = Modifier.padding(12.dp)) }
                        }
                    }
                    }
                } else {
                    DetailScreen(
                        item = selectedItem!!,
                        isFavorite = favorites.contains(selectedItem!!.title),
                        onBack = { selectedItem = null },
                        onFavorite = {
                            val title = selectedItem!!.title
                            if (favorites.contains(title)) favorites.remove(title) else favorites.add(title)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroBanner(onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)
            .height(154.dp)
            .background(Brush.linearGradient(listOf(Color(0xFF650018), Color(0xFF320817), Color(0xFF1A0710))), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        Column(Modifier.align(Alignment.CenterStart)) {
            Text("TU ENTRETENIMIENTO", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(7.dp))
            Text("A TU MANERA.", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("Películas • Series • Anime", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PlayArrow, null, tint = Red, modifier = Modifier.size(18.dp))
                Text("Explorar catálogo", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CatalogCard(item: CatalogItem, isFavorite: Boolean, onOpen: () -> Unit, onFavorite: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(14.dp)).clickable(onClick = onOpen).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(58.dp).background(Brush.linearGradient(listOf(Color(0xFF6A0923), Color(0xFF350A1C))), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center) {
            Icon(if (item.kind == "Películas") Icons.Default.Movie else Icons.Default.Tv, null, tint = Blue, modifier = Modifier.size(27.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(item.kind.uppercase(), color = Red, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(item.description, color = Muted, fontSize = 10.sp, maxLines = 2)
        }
        IconButton(onClick = onFavorite) {
            Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (isFavorite) Red else Muted)
        }
    }
}

@Composable
private fun DetailScreen(item: CatalogItem, isFavorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("‹ Volver", color = Blue, modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(190.dp)
            .background(Brush.linearGradient(listOf(Color(0xFF351522), Color(0xFF102C43))), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(58.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(item.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
        Text(item.kind.uppercase(), color = Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(item.description, color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(18.dp))
        OutlinedButton(onClick = onFavorite, colors = ButtonDefaults.outlinedButtonColors(contentColor = Blue)) {
            Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null)
            Spacer(Modifier.width(8.dp))
            Text(if (isFavorite) "Quitar de favoritos" else "Agregar a favoritos")
        }
        Spacer(Modifier.height(12.dp))
        Text("El contenido y sus enlaces se añadirán únicamente después de verificar que sean públicos, funcionales y autorizados para México.",
            color = Muted, fontSize = 11.sp)
    }
}


@Composable
private fun AnimePlaylistManager() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("razor_tv_settings", Context.MODE_PRIVATE) }
    var playlistUrl by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var playlists by remember {
        mutableStateOf((prefs.getStringSet("custom_anime_playlists", emptySet()) ?: emptySet()).toList())
    }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            .background(Surface, RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Tus listas M3U de anime", color = Color.White, fontWeight = FontWeight.Bold)
        Text("Agrega una URL M3U/M3U8 que tengas autorización para usar. Aparecerá en la sección Anime.",
            color = Muted, fontSize = 11.sp)
        OutlinedTextField(
            value = playlistUrl,
            onValueChange = { playlistUrl = it.trim() },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("https://servidor/lista.m3u") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Red, unfocusedBorderColor = Color(0xFF59404A),
                focusedTextColor = Color.White, unfocusedTextColor = Color.White
            )
        )
        Button(
            onClick = {
                val url = playlistUrl.trim()
                if (!(url.startsWith("https://", true) || url.startsWith("http://", true))) {
                    message = "Introduce una URL que empiece por http:// o https://."
                } else if (playlists.contains(url)) {
                    message = "Esa lista ya está agregada."
                } else {
                    playlists = playlists + url
                    prefs.edit().putStringSet("custom_anime_playlists", playlists.toSet()).apply()
                    playlistUrl = ""
                    message = "Lista guardada. Abre Anime para cargar sus capítulos."
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Red)
        ) { Text("Agregar lista") }
        if (message.isNotBlank()) Text(message, color = Blue, fontSize = 11.sp)
        playlists.forEach { url ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(url, color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f), maxLines = 2)
                TextButton(onClick = {
                    playlists = playlists.filterNot { it == url }
                    prefs.edit().putStringSet("custom_anime_playlists", playlists.toSet()).apply()
                    message = "Lista eliminada. Ya no se cargará en Anime."
                }) { Text("Eliminar", color = Red) }
            }
            }
        }
    }
}


@Composable
private fun OfficialTmsAnimeCard() {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)
            .background(Surface, RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("TMS ANIME LATINO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(
            "Anime oficial con episodios y contenido en español latino. Se abre en YouTube; Razor TV no reproduce ni extrae el video.",
            color = Muted, fontSize = 12.sp
        )
        Button(
            onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/@TMSAnimeLatino"))
                context.startActivity(intent)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Red)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Abrir canal oficial de TMS")
        }
    }
}

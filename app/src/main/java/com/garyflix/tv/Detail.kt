package com.garyflix.tv

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

@Composable
fun DetailScreen(repo: Repo, media: Media, nav: Nav) {
    val context = LocalContext.current
    var detail by remember { mutableStateOf(Detail(media)) }
    var loading by remember { mutableStateOf(true) }
    var season by remember { mutableStateOf<Int?>(null) }
    var episode by remember { mutableStateOf<Episode?>(null) }
    var streams by remember { mutableStateOf<List<StreamOption>?>(null) }
    var streamsLoading by remember { mutableStateOf(false) }
    var torrentLoading by remember { mutableStateOf(false) }
    var torrentError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(media.id) {
        detail = repo.loadMeta(media)
        if (detail.episodes.isNotEmpty()) {
            season = detail.episodes.first().season
            episode = detail.episodes.first()
        } else {
            streamsLoading = true
            streams = repo.loadStreams(detail.media.type, detail.media.id, detail.media.directUrl)
            streamsLoading = false
        }
        loading = false
    }
    LaunchedEffect(episode?.id) {
        val selected = episode ?: return@LaunchedEffect
        streams = null
        streamsLoading = true
        streams = repo.loadStreams(detail.media.type, selected.id, null)
        streamsLoading = false
    }

    val m = detail.media
    val seasons = detail.episodes.map { it.season }.distinct().sorted()
    val episodes = detail.episodes.filter { it.season == season }

    Box(Modifier.fillMaxSize()) {
        if (m.background != null) AsyncImage(m.background, null, Modifier.fillMaxSize().alpha(0.18f), contentScale = ContentScale.Crop)
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Btn("← Volver") { nav.pop() }
                Text(m.name, fontSize = 23.sp, fontWeight = FontWeight.Black)
            }
            Row(Modifier.fillMaxWidth().height(132.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.width(90.dp)) {
                    if (m.poster != null) AsyncImage(m.poster, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                Column(Modifier.weight(1f)) {
                    if (m.year != null) Text(m.year, color = C.mute)
                    if (m.description != null) Text(m.description, color = C.dim, fontSize = 13.sp, maxLines = 4)
                    val inLibrary = repo.inLibrary(m.id)
                    Box(Modifier.padding(top = 6.dp)) {
                        Btn(if (inLibrary) "✓ En biblioteca" else "★ Añadir a biblioteca", primary = !inLibrary) { repo.toggleLibrary(m) }
                    }
                }
            }
            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator(color = C.red) }
            } else if (detail.episodes.isNotEmpty()) {
                Text("TEMPORADAS", color = C.mute, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(seasons) { s ->
                        val selected = s == season
                        Tv({ season = s; episode = detail.episodes.firstOrNull { it.season == s } }, shape = RoundedCornerShape(8.dp)) {
                            Text("Temporada " + s, modifier = Modifier.background(if (selected) C.red else Color(0xFF172033)).padding(horizontal = 14.dp, vertical = 9.dp), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(0.46f)) {
                        Text("CAPÍTULOS", color = C.mute, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(bottom = 5.dp))
                        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(episodes, key = { it.id }) { e ->
                                val selected = episode?.id == e.id
                                Tv({ episode = e }, Modifier.fillMaxWidth(), RoundedCornerShape(8.dp)) {
                                    Text("E" + e.number + " · " + e.title, modifier = Modifier.fillMaxWidth().background(if (selected) Color(0xCC123A83) else Color(0xFF111827)).padding(11.dp), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, maxLines = 2)
                                }
                            }
                        }
                    }
                    Column(Modifier.weight(0.54f)) {
                        Text("ENLACES DE REPRODUCCIÓN", color = C.mute, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(bottom = 5.dp))
                        StreamChoices(streams, streamsLoading, torrentLoading, torrentError) { source ->
                            val key = episode?.id ?: m.id
                            val title = m.name + (episode?.let { " · T" + it.season + "E" + it.number } ?: "")
                            when {
                                source.isTorrent -> if (!torrentLoading) {
                                    torrentLoading = true
                                    TorrentEngine.start(context, source) { url, err ->
                                        Handler(Looper.getMainLooper()).post {
                                            torrentLoading = false
                                            if (url != null) nav.push(Route.Play(m, key, title, url)) else torrentError = err ?: "No se pudo iniciar el torrent"
                                        }
                                    }
                                }
                                source.url != null -> nav.push(Route.Play(m, key, title, source.url))
                                source.externalUrl != null -> openSourceLink(context, source.externalUrl)
                            }
                        }
                    }
                }
            } else {
                Column(Modifier.weight(1f)) {
                    Text("ENLACES DE REPRODUCCIÓN", color = C.mute, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    StreamChoices(streams, streamsLoading, torrentLoading, torrentError) { source ->
                        when {
                            source.isTorrent -> if (!torrentLoading) {
                                torrentLoading = true
                                TorrentEngine.start(context, source) { url, err ->
                                    Handler(Looper.getMainLooper()).post {
                                        torrentLoading = false
                                        if (url != null) nav.push(Route.Play(m, m.id, m.name, url)) else torrentError = err ?: "No se pudo iniciar el torrent"
                                    }
                                }
                            }
                            source.url != null -> nav.push(Route.Play(m, m.id, m.name, source.url))
                            source.externalUrl != null -> openSourceLink(context, source.externalUrl)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamChoices(
    streams: List<StreamOption>?,
    loading: Boolean,
    torrentLoading: Boolean,
    error: String?,
    onSelect: (StreamOption) -> Unit,
) {
    if (loading || streams == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator(color = C.red) }
    } else if (streams.isEmpty()) {
        Text("No hay fuentes disponibles.", color = C.mute)
    } else {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(streams) { source ->
                val playable = source.url != null || source.isTorrent || source.externalUrl != null
                Tv({ if (playable) onSelect(source) }, Modifier.fillMaxWidth(), RoundedCornerShape(8.dp)) {
                    Column(Modifier.fillMaxWidth().background(if (playable) Color(0xFF111827) else Color(0x33111111)).border(1.dp, if (playable) C.line else Color.Transparent, RoundedCornerShape(8.dp)).padding(10.dp)) {
                        Text(
                            (if (source.externalUrl != null) "↗  " else if (playable) "▶  " else "") + source.title,
                            fontWeight = FontWeight.SemiBold,
                            color = if (playable) Color.White else C.mute,
                            maxLines = 2,
                        )
                        if (source.externalUrl != null) Text("Abrir enlace externo", color = C.dim, fontSize = 11.sp)
                        else if (!playable) Text(source.note ?: "No se ha proporcionado una URL reproducible.", color = C.mute, fontSize = 11.sp)
                        else if (source.isTorrent && torrentLoading) Text("Preparando torrent…", color = C.dim, fontSize = 11.sp)
                    }
                }
            }
            if (error != null) item { Text("Error: " + error, color = C.mute) }
        }
    }
}

private fun openSourceLink(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(context, "No hay ninguna aplicación para abrir este enlace.", Toast.LENGTH_LONG).show()
    }
}

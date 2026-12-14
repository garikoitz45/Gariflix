package com.garyflix.tv

import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
    var selectedStream by remember { mutableStateOf<StreamOption?>(null) }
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
            val loadedStreams = repo.loadStreams(detail.media.type, detail.media.id, detail.media.directUrl)
            streams = loadedStreams
            selectedStream = loadedStreams.firstOrNull { it.isPlayable() }
            streamsLoading = false
        }
        loading = false
    }
    LaunchedEffect(episode?.id) {
        val selected = episode ?: return@LaunchedEffect
        streams = null
        selectedStream = null
        streamsLoading = true
        val loadedStreams = repo.loadStreams(detail.media.type, selected.id, null)
        streams = loadedStreams
        selectedStream = loadedStreams.firstOrNull { it.isPlayable() }
        streamsLoading = false
    }

    val m = detail.media
    val seasons = detail.episodes.map { it.season }.distinct().sorted()
    val episodes = detail.episodes.filter { it.season == season }

    fun playSource(source: StreamOption) {
        val key = episode?.id ?: m.id
        val title = m.name + (episode?.let { " · T" + it.season + "E" + it.number } ?: "")
        when {
            source.isTorrent -> if (!torrentLoading) {
                torrentLoading = true
                torrentError = null
                TorrentEngine.start(context, source) { url, err ->
                    Handler(Looper.getMainLooper()).post {
                        torrentLoading = false
                        if (url != null) nav.push(Route.Play(m, key, title, url))
                        else torrentError = err ?: "No se pudo iniciar el torrent"
                    }
                }
            }
            source.url != null -> nav.push(Route.Play(m, key, title, source.url))
            source.externalUrl != null -> openSourceLink(context, source.externalUrl)
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (m.background != null) AsyncImage(m.background, null, Modifier.fillMaxSize().alpha(0.18f), contentScale = ContentScale.Crop)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val narrowLayout = maxWidth < 600.dp
            val compactLayout = maxHeight < 500.dp
            Column(
                Modifier.fillMaxSize()
                    .then(if (compactLayout) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(if (compactLayout) 8.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (compactLayout) 4.dp else 8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Btn("← Volver") { nav.pop() }
                    Text(m.name, fontSize = if (compactLayout) 18.sp else 23.sp, fontWeight = FontWeight.Black, maxLines = 1)
                }
                if (!compactLayout) {
                    Row(
                        Modifier.fillMaxWidth().height(132.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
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
                }
                if (loading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator(color = C.red) }
                } else if (compactLayout) {
                    if (detail.episodes.isNotEmpty()) {
                        Text("TEMPORADAS", color = C.mute, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(seasons) { s ->
                                val selected = s == season
                                Tv(
                                    { season = s; episode = detail.episodes.firstOrNull { it.season == s } },
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        "Temporada $s",
                                        modifier = Modifier.background(if (selected) C.red else Color(0xFF172033))
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(episodes, key = { it.id }) { e ->
                                val selected = episode?.id == e.id
                                Tv(
                                    { episode = e },
                                    shape = RoundedCornerShape(8.dp),
                                ) {
                                    Text(
                                        "E${e.number} · ${e.title}",
                                        modifier = Modifier.background(if (selected) Color(0xCC123A83) else Color(0xFF111827))
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    Column(Modifier.fillMaxWidth()) {
                        Text("ENLACES DE REPRODUCCIÓN", color = C.mute, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        StreamChoices(
                            streams,
                            selectedStream,
                            streamsLoading,
                            torrentLoading,
                            torrentError,
                            modifier = Modifier,
                            scrollable = false,
                            onSelect = { selectedStream = it },
                        )
                        PlaySourceButton(selectedStream != null && !torrentLoading, torrentLoading) {
                            selectedStream?.let(::playSource)
                        }
                    }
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
                    if (narrowLayout) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(0.45f)) {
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
                            Column(Modifier.weight(0.55f)) {
                                Text("ENLACES DE REPRODUCCIÓN", color = C.mute, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(bottom = 5.dp))
                                StreamChoices(streams, selectedStream, streamsLoading, torrentLoading, torrentError, onSelect = { selectedStream = it })
                                PlaySourceButton(selectedStream != null && !torrentLoading, torrentLoading) {
                                    selectedStream?.let(::playSource)
                                }
                            }
                        }
                    } else {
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
                                StreamChoices(streams, selectedStream, streamsLoading, torrentLoading, torrentError, onSelect = { selectedStream = it })
                                PlaySourceButton(selectedStream != null && !torrentLoading, torrentLoading) {
                                    selectedStream?.let(::playSource)
                                }
                            }
                        }
                    }
                } else {
                    Column(Modifier.weight(1f)) {
                        Text("ENLACES DE REPRODUCCIÓN", color = C.mute, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        StreamChoices(streams, selectedStream, streamsLoading, torrentLoading, torrentError, onSelect = { selectedStream = it })
                        PlaySourceButton(selectedStream != null && !torrentLoading, torrentLoading) {
                            selectedStream?.let(::playSource)
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ColumnScope.StreamChoices(
    streams: List<StreamOption>?,
    selectedStream: StreamOption?,
    loading: Boolean,
    torrentLoading: Boolean,
    error: String?,
    modifier: Modifier = Modifier.weight(1f),
    scrollable: Boolean = true,
    onSelect: (StreamOption) -> Unit,
) {
    if (loading || streams == null) {
        Box(modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator(color = C.red) }
    } else if (streams.isEmpty()) {
        Box(modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.CenterStart) {
            Text("No hay fuentes disponibles.", color = C.mute)
        }
    } else if (scrollable) {
        LazyColumn(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(streams) { source ->
                StreamChoiceItem(source, source == selectedStream, torrentLoading, onSelect)
            }
            if (error != null) item { Text("Error: " + error, color = C.mute) }
        }
    } else {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            streams.forEach { source ->
                StreamChoiceItem(source, source == selectedStream, torrentLoading, onSelect)
            }
            if (error != null) Text("Error: " + error, color = C.mute)
        }
    }
}

@Composable
private fun StreamChoiceItem(
    source: StreamOption,
    selected: Boolean,
    torrentLoading: Boolean,
    onSelect: (StreamOption) -> Unit,
) {
    val playable = source.isPlayable()
    Tv({ if (playable) onSelect(source) }, Modifier.fillMaxWidth(), RoundedCornerShape(8.dp)) {
        Column(Modifier.fillMaxWidth().background(if (selected) Color(0xCC123A83) else if (playable) Color(0xFF111827) else Color(0x33111111)).border(1.dp, if (selected) C.red else if (playable) C.line else Color.Transparent, RoundedCornerShape(8.dp)).padding(10.dp)) {
            Text(
                (if (source.externalUrl != null) "↗  " else if (playable) "▶  " else "") + source.title,
                fontWeight = FontWeight.SemiBold,
                color = if (playable) Color.White else C.mute,
                maxLines = 2,
            )
            if (source.externalUrl != null) Text("Abrir enlace externo", color = C.dim, fontSize = 11.sp)
            else if (!playable) Text(source.note ?: "No se ha proporcionado una URL reproducible.", color = C.mute, fontSize = 11.sp)
            else if (selected) Text(if (source.isTorrent && torrentLoading) "Preparando torrent…" else "Seleccionada", color = C.dim, fontSize = 11.sp)
        }
    }
}

@Composable
private fun PlaySourceButton(enabled: Boolean, loading: Boolean, onClick: () -> Unit) {
    val background = if (enabled) C.red else Color(0xFF343A46)
    Tv(
        onClick = { if (enabled) onClick() },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxWidth().background(background).padding(horizontal = 18.dp, vertical = 13.dp),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            Text(
                if (loading) "Preparando reproducción…" else "▶  Reproducir",
                fontWeight = FontWeight.Bold,
                color = if (enabled) Color.White else C.dim,
            )
        }
    }
}

private fun StreamOption.isPlayable(): Boolean =
    url != null || isTorrent || externalUrl != null

private fun openSourceLink(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(context, "No hay ninguna aplicación para abrir este enlace.", Toast.LENGTH_LONG).show()
    }
}

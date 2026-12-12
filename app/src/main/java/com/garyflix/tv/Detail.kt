package com.garyflix.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import android.os.Handler
import android.os.Looper
import coil.compose.AsyncImage

@Composable
fun DetailScreen(repo: Repo, media: Media, nav: Nav) {
    val context = LocalContext.current
    var torrentLoading by remember { mutableStateOf(false) }
    var torrentError by remember { mutableStateOf<String?>(null) }
    var detail by remember { mutableStateOf(Detail(media)) }
    var loading by remember { mutableStateOf(true) }
    var episode by remember { mutableStateOf<Episode?>(null) }
    var streams by remember { mutableStateOf<List<StreamOption>?>(null) }

    LaunchedEffect(media.id) {
        detail = repo.loadMeta(media)
        if (detail.episodes.isEmpty()) {
            streams = repo.loadStreams(detail.media.type, detail.media.id, detail.media.directUrl)
        }
        loading = false
    }
    LaunchedEffect(episode) {
        val e = episode ?: return@LaunchedEffect
        streams = null
        streams = repo.loadStreams(detail.media.type, e.id, null)
    }

    val m = detail.media
    Box(Modifier.fillMaxSize()) {
        if (m.background != null) {
            AsyncImage(m.background, null, Modifier.fillMaxSize().alpha(0.22f), contentScale = ContentScale.Crop)
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Btn("← Volver") { nav.pop() } }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Box(Modifier.width(130.dp)) { PosterCard(m, Modifier.fillMaxWidth()) {} }
                    Column(Modifier.weight(1f)) {
                        Text(m.name, fontSize = 26.sp, fontWeight = FontWeight.Black)
                        if (m.year != null) Text(m.year, color = C.mute, modifier = Modifier.padding(top = 4.dp))
                        if (m.description != null) Text(m.description, color = C.dim, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp))
                    }
                }
            }
            item {
                val inLib = repo.inLibrary(m.id)
                Btn(if (inLib) "✓ En biblioteca" else "★ Añadir a biblioteca", primary = !inLib) { repo.toggleLibrary(m) }
            }
            if (detail.episodes.isNotEmpty()) {
                item { Text("Episodios", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
                items(detail.episodes.size) { i ->
                    val e = detail.episodes[i]
                    val sel = episode?.id == e.id
                    Tv({ episode = e }, Modifier.fillMaxWidth(), RoundedCornerShape(10.dp)) {
                        Text(
                            "T${e.season} · E${e.number}  ${e.title}", fontSize = 14.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.fillMaxWidth().background(if (sel) Color(0x33E31B23) else Color(0x0DFFFFFF)).padding(14.dp),
                        )
                    }
                }
            }
            if (detail.episodes.isEmpty() || episode != null) {
                item { Text("Reproducir", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp)) }
                val list = streams
                if (list == null) {
                    if (loading || episode != null) item { CircularProgressIndicator(color = C.red) }
                } else if (list.isEmpty()) {
                    item {
                        Text(
                            "No hay fuentes disponibles. Instala un complemento con streams en la pestaña Complementos.",
                            color = C.mute,
                        )
                    }
                } else {
                    items(list.size) { i ->
                        val s = list[i]
                        val url = s.url
                        if (url != null || s.isTorrent) {
                            Tv(
                                {
                                    if (torrentLoading) return@Tv
                                    val key = episode?.id ?: m.id
                                    val title = if (episode != null) "${m.name} · T${episode!!.season}E${episode!!.number}" else m.name

                                    if (s.isTorrent) {
                                        torrentLoading = true
                                        torrentError = null
                                        TorrentEngine.start(context, s) { torrentUrl, error ->
                                            Handler(Looper.getMainLooper()).post {
                                                torrentLoading = false
                                                if (torrentUrl != null) {
                                                    nav.push(Route.Play(m, key, title, torrentUrl))
                                                } else {
                                                    torrentError = error ?: "No se pudo iniciar el torrent"
                                                }
                                            }
                                        }
                                    } else {
                                        nav.push(Route.Play(m, key, title, url!!))
                                    }
                                },
                                Modifier.fillMaxWidth(), RoundedCornerShape(10.dp),
                            ) {
                                Text(
                                    if (torrentLoading && s.isTorrent) "◌ Preparando torrent…" else "▶  ${s.title}",
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.fillMaxWidth().background(C.red).padding(14.dp),
                                )
                            }
                        } else {
                            Column(Modifier.fillMaxWidth().background(Color(0x0DFFFFFF)).padding(14.dp)) {
                                Text(s.title, color = C.dim)
                                Text(s.note ?: "", color = C.mute, fontSize = 12.sp)
                            }
                        }
                    }
                    if (torrentLoading) {
                        item { Text("Conectando con el torrent y obteniendo metadatos…", color = C.mute) }
                    }
                    torrentError?.let { message ->
                        item { Text("Error torrent: $message", color = C.mute) }
                    }
                }
            }
        }
    }
}

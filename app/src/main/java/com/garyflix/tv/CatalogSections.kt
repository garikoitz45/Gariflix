package com.garyflix.tv

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun CatalogSectionScreen(repo: Repo, nav: Nav, section: String) {
    val title = when (section) {
        "movie" -> "Películas"
        "series" -> "Series"
        "anime" -> "Anime"
        else -> "TV"
    }

    var media by remember { mutableStateOf<List<Media>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    val addonKey = repo.addons.joinToString("|") { it.manifestUrl }

    LaunchedEffect(section, addonKey) {
        loading = true
        media = emptyList()

        val addons = repo.addons.toList()
        val catalogs = addons.flatMap { repo.catalogsOf(it) }.filter { catalog ->
            when (section) {
                "anime" ->
                    catalog.type in listOf("movie", "series") &&
                    (catalog.name + " " + catalog.addon.name)
                        .contains("anime", ignoreCase = true)
                else -> catalog.type.equals(section, ignoreCase = true)
            }
        }

        val found = mutableListOf<Media>()
        for (catalog in catalogs) {
            found.addAll(repo.loadCatalog(catalog))
        }

        media = found.distinctBy { it.id }
        loading = false
    }

    LazyColumn(
        Modifier.fillMaxSize().background(C.bg),
        contentPadding = PaddingValues(18.dp)
    ) {
        item {
            Column(Modifier.padding(bottom = 16.dp)) {
                Text(title, fontSize = 29.sp, fontWeight = FontWeight.Black)
                Text(
                    "Contenido de tus fuentes instaladas",
                    color = C.dim,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        }

        items(media) { item ->
            Row(
                Modifier.fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .background(C.card, RoundedCornerShape(10.dp))
                    .border(1.dp, C.line, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                if (!item.poster.isNullOrBlank()) {
                    AsyncImage(
                        model = item.poster,
                        contentDescription = item.name,
                        modifier = Modifier.width(88.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        Modifier.width(88.dp)
                            .aspectRatio(2f / 3f)
                            .background(C.card, RoundedCornerShape(8.dp)),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        Text(item.name.take(1).uppercase(), color = C.red, fontSize = 28.sp)
                    }
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(item.name, fontWeight = FontWeight.Bold)
                    Text(item.type, color = C.dim, fontSize = 12.sp)
                }
                Btn("Abrir", primary = true) {
                    nav.push(Route.Detail(item))
                }
            }
        }

        item {
            if (loading) {
                CircularProgressIndicator(
                    color = C.red,
                    modifier = Modifier.padding(20.dp)
                )
            } else if (media.isEmpty()) {
                Text(
                    if (section == "anime")
                        "No hay catálogos de anime identificados en tus fuentes."
                    else
                        "No hay contenido disponible en esta sección.",
                    color = C.mute,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
fun SearchSectionScreen(repo: Repo, nav: Nav) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Media>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun search() {
        val q = query.trim()
        if (q.isEmpty()) return

        scope.launch {
            loading = true
            searched = true
            results = repo.search(q)
            loading = false
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().background(C.bg),
        contentPadding = PaddingValues(18.dp)
    ) {
        item {
            Text("Buscar", fontSize = 29.sp, fontWeight = FontWeight.Black)

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                singleLine = true,
                label = { Text("Películas, series y contenido") },
                colors = fieldColors(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { search() })
            )

            Row(Modifier.padding(vertical = 10.dp)) {
                Btn("Buscar", primary = true) { search() }
            }

            if (loading) {
                CircularProgressIndicator(color = C.red)
            } else if (searched && results.isEmpty()) {
                Text("No se encontraron resultados.", color = C.mute)
            }
        }

        items(results) { item ->
            Row(
                Modifier.fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .background(C.card, RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(item.name, fontWeight = FontWeight.Bold)
                    Text(item.type, color = C.dim, fontSize = 12.sp)
                }
                Btn("Abrir", primary = true) {
                    nav.push(Route.Detail(item))
                }
            }
        }
    }
}

@Composable
fun WebSectionScreen() {
    val context = LocalContext.current
    var address by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().background(C.bg).padding(18.dp)
    ) {
        Text("Web", fontSize = 29.sp, fontWeight = FontWeight.Black)

        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            singleLine = true,
            label = { Text("Dirección web") },
            colors = fieldColors(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = {
                openWebAddress(context, address) { error = it }
            })
        )

        Row(Modifier.padding(vertical = 10.dp)) {
            Btn("Abrir página", primary = true) {
                openWebAddress(context, address) { error = it }
            }
        }

        if (error.isNotEmpty()) {
            Text(error, color = Color(0xFFFF7777))
        }

        Text(
            "La página se abrirá en el navegador del dispositivo.",
            color = C.dim,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

private fun openWebAddress(
    context: android.content.Context,
    raw: String,
    onError: (String) -> Unit
) {
    val value = raw.trim()
    if (!value.startsWith("https://") && !value.startsWith("http://")) {
        onError("Introduce una dirección que comience por https:// o http://")
        return
    }

    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(value))
        )
        onError("")
    } catch (_: Exception) {
        onError("No se ha podido abrir la página.")
    }
}

@Composable
fun ProfileSectionScreen(repo: Repo, nav: Nav) {
    val scope = rememberCoroutineScope()
    val user = repo.user

    Column(
        Modifier.fillMaxSize().background(C.bg).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Perfil", fontSize = 29.sp, fontWeight = FontWeight.Black)

        if (user == null) {
            Text("No has iniciado sesión.", color = C.dim)
            Btn("Iniciar sesión", primary = true) {
                nav.push(Route.Login)
            }
        } else {
            Text(user.displayName, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text(user.email, color = C.dim)
            Text(
                if (repo.syncing) "Sincronizando…" else "Cuenta conectada",
                color = C.mute
            )
            Btn("Sincronizar ahora", primary = true) {
                scope.launch { repo.sync() }
            }
            Btn("Cerrar sesión") {
                repo.logout()
            }
        }
    }
}

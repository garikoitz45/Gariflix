package com.garyflix.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(repo: Repo, nav: Nav) {
    val rows = remember { mutableStateListOf<Pair<String, List<Media>>>() }
    var loading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Media>?>(null) }
    var searching by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val addonKey = repo.addons.map { it.manifestUrl }

    LaunchedEffect(addonKey) {
        rows.clear()
        loading = true
        val addons = repo.addons.toList()
        val cats = addons.map { async { repo.catalogsOf(it) } }.awaitAll().flatten().filter { !it.needsExtra }.take(10)
        coroutineScope {
            cats.forEach { c ->
                launch {
                    val items = repo.loadCatalog(c)
                    if (items.isNotEmpty()) rows.add("${c.name} · ${c.addon.name}" to items)
                }
            }
        }
        loading = false
    }

    fun doSearch() {
        val q = query.trim()
        if (q.isEmpty()) { results = null; return }
        scope.launch {
            searching = true
            results = repo.search(q)
            searching = false
        }
    }

    val open: (Media) -> Unit = { nav.push(Route.Detail(it)) }
    val rowList = rows.toList()

    LazyColumn(Modifier.fillMaxWidth()) {
        item { Hero(nav) }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; if (it.isBlank()) results = null },
                singleLine = true,
                label = { Text("Buscar en tus complementos") },
                colors = fieldColors(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { doSearch() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
        val res = results
        if (res != null) {
            item {
                if (searching) CircularProgressIndicator(Modifier.padding(14.dp), color = C.red)
                else if (res.isEmpty()) Text("Sin resultados.", color = C.mute, modifier = Modifier.padding(14.dp))
                else MediaRow("Resultados", res, onOpen = open)
            }
        } else {
            // "Continuar viendo" / "Seguir viendo" eliminado
            item { MediaRow("Demo / contenido de ejemplo", Demo.items, onOpen = open) }
            if (repo.library.isNotEmpty()) item {
                MediaRow("Mi biblioteca", repo.library.toList(), onOpen = open)
            }
            items(rowList.size) { i ->
                MediaRow(rowList[i].first, rowList[i].second, onOpen = open)
            }
            item {
                if (loading) CircularProgressIndicator(Modifier.padding(14.dp), color = C.red)
                else if (repo.addons.isEmpty()) Text(
                    "Instala complementos en Addons para ver catálogos de películas y series.",
                    color = C.mute,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun Hero(nav: Nav) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 200.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF070707), Color(0xFF2A0A0C), Color(0x66E31B23)),
                ),
            ),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 18.dp)) {
            Text(
                "GARYFLIX",
                color = Color(0xFFEF4444),
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
            )
            Text(
                "Todo tu entretenimiento.",
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 32.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
            Text(
                "Catálogos, biblioteca, addons y reproducción en una sola interfaz.",
                color = C.dim,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("▶ Reproducir demo", primary = true) { nav.push(Route.Detail(Demo.items[0])) }
                Btn("🧩 Addons") { nav.tab = 2 }
            }
        }
    }
}

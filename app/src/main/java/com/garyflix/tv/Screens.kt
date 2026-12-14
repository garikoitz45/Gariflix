package com.garyflix.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(repo: Repo, nav: Nav) {
    var confirmRemove by remember { mutableStateOf<Media?>(null) }
    Column(Modifier.fillMaxSize()) {
        Text(
            "Biblioteca",
            fontSize = 26.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        )
        if (repo.library.isEmpty()) {
            Text(
                "Tu biblioteca está vacía. Abre cualquier título y pulsa «Añadir a biblioteca».",
                color = C.mute,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
        } else {
            Text(
                "Mantén pulsado un título para eliminarlo de la biblioteca.",
                color = C.mute,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(130.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(repo.library.toList(), key = { it.id }) { m ->
                    LibraryCard(
                        media = m,
                        onOpen = { nav.push(Route.Detail(m)) },
                        onRemove = { confirmRemove = m },
                    )
                }
            }
        }
        // Diálogo simple de confirmación
        confirmRemove?.let { m ->
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xCC000000))
                    .padding(24.dp),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(C.card, RoundedCornerShape(16.dp))
                        .border(1.dp, C.line, RoundedCornerShape(16.dp))
                        .padding(20.dp),
                ) {
                    Text("¿Eliminar de la biblioteca?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(m.name, color = C.dim, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Btn("Cancelar") { confirmRemove = null }
                        Btn("Eliminar", primary = true) {
                            repo.toggleLibrary(m)
                            confirmRemove = null
                        }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun LibraryCard(media: Media, onOpen: () -> Unit, onRemove: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .onFocusChanged { focused = it.isFocused }
            .then(if (focused) Modifier.border(3.dp, C.red, shape) else Modifier)
            .clip(shape)
            .background(Color(0x0AFFFFFF))
            .border(1.dp, C.line, shape)
            .combinedClickable(onClick = onOpen, onLongClick = onRemove),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).background(Color(0x0DFFFFFF))) {
            if (media.poster != null) {
                AsyncImage(media.poster, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Text(
                    media.name.take(1).uppercase(),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    color = C.red,
                    modifier = Modifier.align(androidx.compose.ui.Alignment.Center),
                )
            }
            if (focused) {
                Box(
                    Modifier
                        .align(androidx.compose.ui.Alignment.TopEnd)
                        .padding(6.dp)
                        .background(Color(0xCC000000), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text("Mantén para ✕", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            media.name,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}


@Composable
fun AddonsScreen(repo: Repo, nav: Nav) {
    var url by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        sec {
            Text("Complementos", fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text(
                "Instala addons compatibles pegando la URL de su manifest.json. Garyflix no distribuye contenido ni fuentes no autorizadas." +
                    if (repo.user != null) " Tus complementos se sincronizan con tu cuenta." else " Inicia sesión para sincronizarlos entre dispositivos.",
                color = C.mute, modifier = Modifier.padding(top = 8.dp),
            )
        }
        sec {
            OutlinedTextField(
                value = url, onValueChange = { url = it }, singleLine = true,
                label = { Text("https://servidor.example/manifest.json") },
                colors = fieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Btn(if (busy) "Instalando…" else "Instalar", primary = true) {
                    if (busy) return@Btn
                    scope.launch {
                        busy = true
                        val err = repo.installAddon(url)
                        msg = err ?: "Complemento instalado"
                        if (err == null) url = ""
                        busy = false
                    }
                }
            }
            if (msg.isNotEmpty()) Text(msg, color = Color(0xFFFCA5A5), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        }
        val list = repo.addons.toList()
        if (list.isEmpty()) item { Text("Aún no hay complementos instalados.", color = C.mute) }
        items(list.size) { i ->
            val a = list[i]
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x08FFFFFF)).border(1.dp, C.line, RoundedCornerShape(12.dp)).padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (a.logo != null) AsyncImage(a.logo, null, Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                    Column {
                        Text(a.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("v${a.version}", color = C.mute, fontSize = 12.sp)
                    }
                }
                if (a.description != null) Text(a.description, color = C.dim, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                Box(Modifier.padding(top = 12.dp)) { Btn("Desinstalar") { repo.removeAddon(a) } }
            }
        }

    }
}

@Composable
fun SettingsScreen(repo: Repo, nav: Nav) {
    var page by remember { mutableStateOf("Ajustes") }
    var server by remember { mutableStateOf(repo.apiBaseState) }
    var saved by remember { mutableStateOf(false) }
    var audio by remember { mutableStateOf(repo.getSetting("audio_language", "es-ES")) }
    var engine by remember { mutableStateOf(repo.getSetting("player_engine", "exo")) }
    var vmpPackage by remember { mutableStateOf(repo.getSetting("vmp_package", "")) }
    var aceHost by remember { mutableStateOf(repo.getSetting("acestream_host", "127.0.0.1")) }
    var acePort by remember { mutableStateOf(repo.getSetting("acestream_port", "6878")) }
    val scope = rememberCoroutineScope()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        sec {
            Text(page, fontSize = 26.sp, fontWeight = FontWeight.Black)
            if (page != "Ajustes") {
                Btn("← Ajustes") { page = "Ajustes" }
            }
        }

        if (page == "Ajustes") {
            val categories = listOf(
                "Apariencia", "Reproducción", "Audio y subtítulos",
                "Contenido", "Complementos", "Cuenta y servidor", "Avanzado"
            )
            categories.forEach { category ->
                sec {
                    Btn(category, primary = true) { page = category }
                }
            }
        } else when (page) {
            "Apariencia" -> {
                sec {
                    Text("Tema", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Tema negro con azul eléctrico. Identidad visual actual de GARIFLIX.", color = C.dim)
                }
                sec {
                    Text("Interfaz", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Diseño adaptado a Android TV y navegación con mando.", color = C.dim)
                }
            }
            "Reproducción" -> {
                sec {
                    Text("Reproductor predeterminado", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Selecciona el motor que GARIFLIX utilizará al reproducir.", color = C.dim)

                    val playerOptions: List<Pair<String, String>> = listOf(
                        Pair("exo", "ExoPlayer (integrado)"),
                        Pair("vlc", "VLC"),
                        Pair("mpv", "mpv-android"),
                        Pair("vmp", "VMP Player"),
                        Pair("ace", "Ace Stream")
                    )
                    playerOptions.forEach { (id, label) ->
                        Btn(
                            (if (engine == id) "✓  " else "") + label,
                            primary = engine == id
                        ) {
                            engine = id
                            repo.saveSetting("player_engine", id)
                        }
                    }
                    Text(
                        "La selección se guarda automáticamente. Los reproductores externos deben estar instalados.",
                        color = C.mute,
                        fontSize = 12.sp
                    )
                }

                sec {
                    Text("VMP Player", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Identificador del paquete Android de VMP Player.", color = C.dim)
                    OutlinedTextField(
                        value = vmpPackage,
                        onValueChange = { value: String -> vmpPackage = value },
                        singleLine = true,
                        label = { Text("Nombre del paquete") },
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Btn("Guardar paquete") {
                        vmpPackage = vmpPackage.trim()
                        repo.saveSetting("vmp_package", vmpPackage)
                    }
                }

                sec {
                    Text("Configuración Ace Stream", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Dirección del motor Ace Stream.", color = C.dim)
                    OutlinedTextField(
                        value = aceHost,
                        onValueChange = { value: String -> aceHost = value },
                        singleLine = true,
                        label = { Text("Host del motor") },
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = acePort,
                        onValueChange = { value: String -> acePort = value },
                        singleLine = true,
                        label = { Text("Puerto") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Btn("Guardar configuración") {
                        val port = acePort.toIntOrNull()
                        if (port != null && port in 1..65535 && aceHost.isNotBlank()) {
                            aceHost = aceHost.trim()
                            repo.saveSetting("acestream_host", aceHost)
                            repo.saveSetting("acestream_port", port.toString())
                        }
                    }
                    Text(
                        "Estos datos se guardan para configurar el motor. Guardarlos no significa que exista una conexión activa.",
                        color = C.mute,
                        fontSize = 12.sp
                    )
                }

                sec {
                    Text("Torrents", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "La reproducción torrent local continúa utilizando el motor integrado disponible en GARIFLIX.",
                        color = C.dim
                    )
                }
            }
            "Audio y subtítulos" -> {
                sec {
                    Text("Idioma de audio preferido", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (audio == "es-ES") "Castellano primero" else "Español latino primero",
                        color = C.red,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Btn("Cambiar preferencia") {
                        audio = if (audio == "es-ES") "es-419" else "es-ES"
                        repo.saveSetting("audio_language", audio)
                    }
                    Text("Se mantiene el audio original si no hay una pista en español. En anime también se permite inglés como alternativa.", color = C.dim)
                }
                sec {
                    Text("Subtítulos", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("La configuración avanzada de subtítulos estará disponible en una actualización posterior.", color = C.dim)
                }
            }
            "Contenido" -> {
                sec {
                    Text("Catálogo", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Se muestra contenido procedente de tus complementos. El contenido de demostración se ha retirado de las pantallas principales.", color = C.dim)
                }
                sec {
                    Text("Biblioteca", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Tus elementos guardados y el progreso de reproducción se conservan.", color = C.dim)
                }
            }
            "Complementos" -> {
                sec {
                    Text("Fuentes instaladas", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("${repo.addons.size} complementos instalados.", color = C.dim)
                    Btn("Gestionar fuentes", primary = true) { nav.tab = 7 }
                }
            }
            "Cuenta y servidor" -> {
                sec {
                    Text("Cuenta", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    val u = repo.user
                    if (u != null) {
                        Text("${u.displayName} · ${u.email}", color = C.dim)
                        Text(
                            if (repo.syncing) "Sincronizando…" else repo.lastSync.ifBlank { "Biblioteca, progreso y complementos sincronizados" },
                            color = C.mute,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Btn("Sincronizar ahora", primary = true) { scope.launch { repo.sync() } }
                            Btn("Cerrar sesión") { repo.logout() }
                        }
                    } else {
                        Text("Inicia sesión para sincronizar tus datos entre dispositivos.", color = C.dim)
                        Btn("Iniciar sesión", primary = true) { nav.push(Route.Login) }
                    }
                }
                sec {
                    Text("Servidor de sincronización", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = server,
                        onValueChange = { server = it; saved = false },
                        singleLine = true,
                        label = { Text("Dirección del servidor") },
                        colors = fieldColors(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                    Btn("Guardar") { repo.setApiBase(server); saved = true }
                    if (saved) Text("Guardado", color = C.mute, fontSize = 13.sp)
                }
            }
            "Avanzado" -> {
                sec {
                    Text("Información", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("GARIFLIX ${BuildConfig.VERSION_NAME}", color = C.dim)
                    Text("Las funciones que todavía no están integradas se identifican como pendientes.", color = C.mute)
                }
            }
        }
    }
}

@Composable
fun LoginScreen(repo: Repo, onClose: () -> Unit) {
    var register by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var server by remember { mutableStateOf(repo.apiBaseState) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(24.dp)) {
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFF111111)).border(1.dp, C.line, RoundedCornerShape(16.dp)).padding(24.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (register) "Crear cuenta" else "Entrar", fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Tv(onClose, shape = RoundedCornerShape(8.dp)) { Text("✕", fontSize = 20.sp, modifier = Modifier.padding(8.dp)) }
                }
                Text(
                    "Con tu cuenta se sincronizan biblioteca, progreso y complementos entre tus dispositivos.",
                    color = C.mute, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
                )
                OutlinedTextField(
                    value = server, onValueChange = { server = it }, singleLine = true, label = { Text("Servidor (URL de la API)") },
                    colors = fieldColors(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                )
                if (register) OutlinedTextField(
                    value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Nombre") },
                    colors = fieldColors(), modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                )
                OutlinedTextField(
                    value = email, onValueChange = { email = it }, singleLine = true, label = { Text("Email") },
                    colors = fieldColors(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                )
                OutlinedTextField(
                    value = pass, onValueChange = { pass = it }, singleLine = true, label = { Text("Contraseña") },
                    colors = fieldColors(), visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                )
                if (error.isNotEmpty()) Text(error, color = Color(0xFFFCA5A5), fontSize = 13.sp, modifier = Modifier.padding(bottom = 10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Btn(if (busy) "Un momento…" else if (register) "Registrarme" else "Entrar", primary = true) {
                        if (busy) return@Btn
                        repo.setApiBase(server)
                        scope.launch {
                            busy = true
                            error = ""
                            val err = repo.auth(register, email, pass, name)
                            busy = false
                            if (err == null) onClose() else error = err
                        }
                    }
                    Btn(if (register) "Ya tengo cuenta" else "Crear cuenta") { register = !register; error = "" }
                }
                Box(Modifier.padding(top = 12.dp)) { Btn("Continuar sin cuenta", onClick = onClose) }
            }
        }
    }
}
